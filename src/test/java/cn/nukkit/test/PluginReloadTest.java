package cn.nukkit.test;

import cn.nukkit.Server;
import cn.nukkit.command.SimpleCommandMap;
import cn.nukkit.plugin.*;
import cn.nukkit.scheduler.ServerScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import java.io.File;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class PluginReloadTest {

    @TempDir
    Path dir;

    Server server;
    PluginManager manager;
    PluginReloader reloader;
    List<String> out = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = mock(Server.class, withSettings().defaultAnswer(RETURNS_DEEP_STUBS).stubOnly());
        when(server.getPluginPath()).thenReturn(dir.toString());
        when(server.getScheduler()).thenReturn(mock(ServerScheduler.class, withSettings().stubOnly()));
        when(server.getLanguage().translateString(anyString())).thenAnswer(i -> i.getArgument(0));
        when(server.getLanguage().translateString(anyString(), any(String[].class))).thenAnswer(i -> i.getArgument(0));
        when(server.isPrimaryThread()).thenReturn(true);
        SimpleCommandMap map = mock(SimpleCommandMap.class);
        when(map.getCommands()).thenReturn(new HashMap<>());
        when(server.getCommandMap()).thenReturn(map);
        manager = new PluginManager(server, map);
        manager.registerInterface(JavaPluginLoader.class);
        // Mockito keeps the arguments of every call, which would hold the plugins and hide a real leak
        when(server.getPluginManager()).thenReturn(manager);
        when(server.getServiceManager()).thenReturn(mock(cn.nukkit.plugin.service.ServiceManager.class, withSettings().stubOnly()));
        reloader = new PluginReloader(server, manager);
    }

    @AfterEach
    void tearDown() {
        // Windows keeps loaded jars locked, so the temp folder can only be removed once they are released
        for (Plugin plugin : new ArrayList<>(manager.getPlugins().values())) {
            manager.unloadPlugin(plugin);
        }
    }

    /** Loaded jars cannot be deleted on Windows, a real server runs on Linux. */
    private void deleteOrSkip(File file) {
        try {
            Files.delete(file.toPath());
        } catch (IOException e) {
            Assumptions.abort("cannot delete a loaded jar on this OS");
        }
    }

    private File jar(String fileName, String name, String version, String extraYml, boolean broken) throws IOException {
        String cls = "pkg." + name + "Main";
        String source = "package pkg; public class " + name + "Main extends cn.nukkit.plugin.PluginBase {"
                + " public static int counter = 0; public static final String VERSION = \"" + version + "\";"
                + " public void onEnable() { counter++; } }";
        Path src = Files.createTempDirectory(dir, "src");
        Path java = src.resolve("pkg/" + name + "Main.java");
        Files.createDirectories(java.getParent());
        Files.write(java, source.getBytes(StandardCharsets.UTF_8));
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        int rc = compiler.run(null, null, null, "-cp", System.getProperty("java.class.path"), "-d", src.toString(), java.toString());
        assertEquals(0, rc);
        File jar = dir.resolve(fileName).toFile();
        try (JarOutputStream jos = new JarOutputStream(Files.newOutputStream(jar.toPath()))) {
            jos.putNextEntry(new JarEntry("plugin.yml"));
            String yml = "name: " + name + "\nmain: " + (broken ? "pkg.Missing" : cls) + "\nversion: \"" + version + "\"\napi: [\"1.0.0\"]\n" + extraYml;
            jos.write(yml.getBytes(StandardCharsets.UTF_8));
            jos.closeEntry();
            jos.putNextEntry(new JarEntry("pkg/" + name + "Main.class"));
            jos.write(Files.readAllBytes(src.resolve("pkg/" + name + "Main.class")));
            jos.closeEntry();
        }
        return jar;
    }

    private Plugin load(File jar) {
        Plugin plugin = manager.loadPlugin(jar);
        assertNotNull(plugin);
        manager.enablePlugin(plugin);
        assertTrue(plugin.isEnabled());
        return plugin;
    }

    private static Object field(Plugin plugin, String name) throws Exception {
        return plugin.getClass().getField(name).get(null);
    }

    @Test
    void reloadPicksUpReplacedJarWithAnotherNameAndFreesTheOldLoader() throws Exception {
        File v1 = jar("Alpha-1.jar", "Alpha", "1.0", "", false);
        WeakReference<ClassLoader> ref = new WeakReference<>(load(v1).getClass().getClassLoader());

        File v2 = jar("Alpha-2.jar", "Alpha", "2.0", "", false);
        assertTrue(v2.setLastModified(v1.lastModified() + 10_000));
        assertTrue(reloader.reload("alpha", false, out::add), out.toString());

        Plugin fresh = manager.getPlugin("Alpha");
        assertTrue(fresh.isEnabled());
        assertEquals("2.0", field(fresh, "VERSION"));
        assertEquals(1, field(fresh, "counter"), "static state starts fresh");
        assertEquals("Alpha-2.jar", ((PluginBase) fresh).getFile().getName());
        for (int i = 0; i < 100 && ref.get() != null; i++) {
            System.gc();
            Thread.sleep(50);
        }
        assertNull(ref.get(), "the old class loader must be collectable");
        assertTrue(v2.isFile());
    }

    @Test
    void missingJarChangesNothing() throws Exception {
        File v1 = jar("Beta.jar", "Beta", "1.0", "", false);
        Plugin old = load(v1);
        deleteOrSkip(v1);
        assertFalse(reloader.reload("Beta", false, out::add));
        assertSame(old, manager.getPlugin("Beta"));
        assertTrue(old.isEnabled());
    }

    @Test
    void brokenReplacementKeepsTheRunningPlugin() throws Exception {
        File v1 = jar("Gamma.jar", "Gamma", "1.0", "", false);
        Plugin old = load(v1);
        // a corrupt jar is skipped, the intact one is used again
        Files.write(dir.resolve("Gamma-new.jar"), new byte[]{1, 2, 3});
        assertTrue(reloader.reload("Gamma", false, out::add), out.toString());
        assertNotSame(old, manager.getPlugin("Gamma"));
        assertTrue(manager.getPlugin("Gamma").isEnabled());
    }

    @Test
    void mainClassMissingAfterUnloadReportsAndDoesNotCrash() throws Exception {
        File v1 = jar("Delta.jar", "Delta", "1.0", "", false);
        load(v1);
        File bad = jar("Delta-bad.jar", "Delta", "2.0", "", true);
        assertTrue(bad.setLastModified(v1.lastModified() + 10_000));
        assertFalse(reloader.reload("Delta", false, out::add));
        // the broken jar failed, the old one was loaded again and the server is fine
        Plugin back = manager.getPlugin("Delta");
        assertNotNull(back);
        assertTrue(back.isEnabled());
        assertEquals("1.0", field(back, "VERSION"));
    }

    @Test
    void dependentsBlockReloadUnlessCascade() throws Exception {
        File base = jar("Base.jar", "Base", "1.0", "", false);
        File user = jar("User.jar", "User", "1.0", "depend: [Base]\n", false);
        load(base);
        load(user);
        assertEquals(Collections.singletonList("User"), PluginReloader.dependentsOf(manager.getPlugins(), "Base"));

        assertFalse(reloader.reload("Base", false, out::add));
        assertNotNull(manager.getPlugin("User"));
        assertTrue(manager.getPlugin("User").isEnabled());

        out.clear();
        assertTrue(reloader.reload("Base", true, out::add), out.toString());
        assertTrue(manager.getPlugin("Base").isEnabled());
        assertTrue(manager.getPlugin("User").isEnabled());
        assertEquals(Arrays.asList("Base", "User"), new ArrayList<>(manager.getPlugins().keySet()));
    }

    @Test
    void unloadAndLoadRoundTrip() throws Exception {
        File jar = jar("Eps.jar", "Eps", "1.0", "", false);
        load(jar);
        assertTrue(reloader.unload("Eps", false, out::add));
        assertNull(manager.getPlugin("Eps"));
        assertTrue(reloader.load("Eps.jar", out::add), out.toString());
        assertTrue(manager.getPlugin("Eps").isEnabled());
        assertFalse(reloader.load("../Eps.jar", out::add));
    }
}
