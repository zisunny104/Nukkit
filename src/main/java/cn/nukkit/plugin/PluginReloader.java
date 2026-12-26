package cn.nukkit.plugin;

import cn.nukkit.Player;
import cn.nukkit.Server;
import cn.nukkit.command.Command;
import cn.nukkit.command.defaults.PluginControlCommand;

import java.io.File;
import java.util.*;
import java.util.function.Consumer;

/**
 * Loads, unloads and reloads single plugins while the server keeps running.
 * <p>
 * Nothing is touched until the replacement jars were found and their descriptors were read, so a missing or
 * broken jar leaves the running plugin as it is. Static state and threads of a plugin cannot be cleaned up
 * from here, see the limitations in the plugin command help.
 */
public class PluginReloader {

    private final Server server;
    private final PluginManager manager;

    public PluginReloader(Server server, PluginManager manager) {
        this.server = server;
        this.manager = manager;
    }

    /**
     * Plugins that depend (hard or soft) on the given one, directly or through another plugin, in load order.
     */
    public static List<String> dependentsOf(Map<String, Plugin> plugins, String name) {
        Set<String> found = new LinkedHashSet<>();
        found.add(name);
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Plugin plugin : plugins.values()) {
                PluginDescription description = plugin.getDescription();
                String other = description.getName();
                if (found.contains(other)) {
                    continue;
                }
                if (intersects(found, description.getDepend()) || intersects(found, description.getSoftDepend())) {
                    found.add(other);
                    changed = true;
                }
            }
        }
        found.remove(name);
        List<String> ordered = new ArrayList<>();
        for (String other : plugins.keySet()) {
            if (found.contains(other)) {
                ordered.add(other);
            }
        }
        return ordered;
    }

    private static boolean intersects(Set<String> names, List<String> list) {
        if (list != null) {
            for (String entry : list) {
                if (names.contains(entry)) {
                    return true;
                }
            }
        }
        return false;
    }

    public Plugin find(String name) {
        Plugin plugin = this.manager.getPlugin(name);
        if (plugin == null) {
            for (Map.Entry<String, Plugin> entry : this.manager.getPlugins().entrySet()) {
                if (entry.getKey().equalsIgnoreCase(name)) {
                    return entry.getValue();
                }
            }
        }
        return plugin;
    }

    private File pluginDirectory() {
        return new File(this.server.getPluginPath());
    }

    private PluginLoader javaLoader() {
        for (PluginLoader loader : this.manager.fileAssociations.values()) {
            return loader;
        }
        return null;
    }

    private static File fileOf(Plugin plugin) {
        return plugin instanceof PluginBase ? ((PluginBase) plugin).getFile() : null;
    }

    /**
     * The jar to load for a plugin: the newest jar in the plugin folder that declares the same name
     * (so a replaced jar with another file name or version is found), else the file it was loaded from.
     */
    public File locate(Plugin plugin, Consumer<String> out) {
        String name = plugin.getDescription().getName();
        File current = fileOf(plugin);
        List<File> candidates = new ArrayList<>();
        File[] files = this.pluginDirectory().listFiles((dir, n) -> n.toLowerCase(Locale.ROOT).endsWith(".jar"));
        if (files != null) {
            for (File file : files) {
                PluginDescription description = this.describe(file);
                if (description != null && name.equals(description.getName())) {
                    candidates.add(file);
                }
            }
        }
        if (candidates.isEmpty()) {
            return current != null && current.isFile() ? current : null;
        }
        candidates.sort(Comparator.comparingLong(File::lastModified).reversed());
        if (candidates.size() > 1) {
            out.accept("§e有多個 jar 都是 " + name + "，使用最新的 " + candidates.get(0).getName());
        }
        return candidates.get(0);
    }

    private PluginDescription describe(File file) {
        PluginLoader loader = this.javaLoader();
        if (loader == null || file == null || !file.isFile()) {
            return null;
        }
        try {
            return loader.getPluginDescription(file);
        } catch (Throwable e) {
            return null;
        }
    }

    private String missingDependency(PluginDescription description) {
        for (String dependency : description.getDepend()) {
            if (this.manager.getPlugin(dependency) == null) {
                return dependency;
            }
        }
        return null;
    }

    public boolean reload(String name, boolean cascade, Consumer<String> out) {
        Plugin plugin = this.find(name);
        if (plugin == null) {
            out.accept("§c找不到插件 " + name);
            return false;
        }
        String pluginName = plugin.getDescription().getName();
        List<String> dependents = dependentsOf(this.manager.getPlugins(), pluginName);
        if (!dependents.isEmpty() && !cascade) {
            out.accept("§c" + pluginName + " 被這些插件依賴：" + String.join("、", dependents));
            out.accept("§e要一起重載請加上 cascade：/plugin reload " + pluginName + " cascade");
            return false;
        }

        // Check everything first, nothing is changed when something is missing
        List<String> all = new ArrayList<>();
        all.add(pluginName);
        all.addAll(dependents);
        Map<String, File> files = new LinkedHashMap<>();
        Map<String, PluginDescription> descriptions = new LinkedHashMap<>();
        for (String each : all) {
            File file = this.locate(this.manager.getPlugin(each), out);
            PluginDescription description = this.describe(file);
            if (description == null || !each.equals(description.getName())) {
                out.accept("§c找不到可用的 " + each + " jar（遺失或損壞），沒有做任何變更");
                return false;
            }
            files.put(each, file);
            descriptions.put(each, description);
        }
        for (String dependency : descriptions.get(pluginName).getDepend()) {
            if (this.manager.getPlugin(dependency) == null || all.contains(dependency)) {
                out.accept("§c新的 jar 需要 " + dependency + "，但它沒有載入，沒有做任何變更");
                return false;
            }
        }

        File oldFile = fileOf(plugin);
        List<String> reverse = new ArrayList<>(all);
        Collections.reverse(reverse);
        for (String each : reverse) {
            this.manager.unloadPlugin(this.manager.getPlugin(each));
        }

        List<Plugin> loaded = new ArrayList<>();
        List<String> failed = new ArrayList<>();
        boolean rolledBack = false;
        for (String each : all) {
            String lacks = this.missingDependency(descriptions.get(each));
            Plugin result = null;
            if (lacks != null) {
                out.accept("§c" + each + " 缺少必要依賴 " + lacks + "，未載入");
            } else {
                result = this.loadFile(files.get(each));
                if (result == null && each.equals(pluginName) && oldFile != null && oldFile.isFile() && !oldFile.equals(files.get(each))) {
                    out.accept("§e新 jar 載入失敗，改回載入舊的 " + oldFile.getName());
                    result = this.loadFile(oldFile);
                    rolledBack = result != null;
                }
            }
            if (result == null) {
                failed.add(each);
            } else {
                loaded.add(result);
                // dependents need the plugin to be enabled before they load, as at startup
                this.manager.enablePlugin(result);
                if (!result.isEnabled()) {
                    failed.add(each);
                }
            }
        }
        this.refreshCommandData();
        if (!failed.isEmpty()) {
            out.accept("§c這些插件沒有成功啟用：" + String.join("、", failed) + "（詳情見主控台，修好 jar 後可用 /plugin load）");
            return false;
        }
        if (rolledBack) {
            out.accept("§c新 jar 沒有載入成功，" + pluginName + " 已改回舊的 jar");
            return false;
        }
        Plugin fresh = this.manager.getPlugin(pluginName);
        out.accept("§a已重載 " + (fresh == null ? pluginName : fresh.getDescription().getFullName())
                + (dependents.isEmpty() ? "" : "，連同 " + String.join("、", dependents)));
        return true;
    }

    public boolean unload(String name, boolean cascade, Consumer<String> out) {
        Plugin plugin = this.find(name);
        if (plugin == null) {
            out.accept("§c找不到插件 " + name);
            return false;
        }
        String pluginName = plugin.getDescription().getName();
        List<String> dependents = dependentsOf(this.manager.getPlugins(), pluginName);
        if (!dependents.isEmpty() && !cascade) {
            out.accept("§c" + pluginName + " 被這些插件依賴：" + String.join("、", dependents));
            out.accept("§e要一起卸載請加上 cascade：/plugin unload " + pluginName + " cascade");
            return false;
        }
        // dependents first, the plugin itself last
        List<String> order = new ArrayList<>(dependents);
        Collections.reverse(order);
        order.add(pluginName);
        for (String each : order) {
            this.manager.unloadPlugin(this.manager.getPlugin(each));
        }
        this.refreshCommandData();
        out.accept("§a已卸載 " + String.join("、", order));
        return true;
    }

    public boolean load(String fileName, Consumer<String> out) {
        if (fileName.contains("/") || fileName.contains("\\") || fileName.contains("..")) {
            out.accept("§c只能載入插件資料夾裡的 jar 檔名");
            return false;
        }
        File file = new File(this.pluginDirectory(), fileName);
        PluginDescription description = this.describe(file);
        if (description == null) {
            out.accept("§c找不到可用的插件 jar：" + fileName);
            return false;
        }
        if (this.manager.getPlugin(description.getName()) != null) {
            out.accept("§c" + description.getName() + " 已經載入，請用 /plugin reload " + description.getName());
            return false;
        }
        String missing = this.missingDependency(description);
        if (missing != null) {
            out.accept("§c缺少必要依賴 " + missing);
            return false;
        }
        Plugin plugin = this.loadFile(file);
        if (plugin == null) {
            out.accept("§c載入失敗，詳情見主控台");
            return false;
        }
        this.manager.enablePlugin(plugin);
        this.refreshCommandData();
        if (!plugin.isEnabled()) {
            out.accept("§c" + description.getName() + " 啟用失敗，詳情見主控台");
            return false;
        }
        out.accept("§a已載入 " + plugin.getDescription().getFullName());
        return true;
    }

    public void status(String name, Consumer<String> out) {
        Plugin plugin = this.find(name);
        if (plugin == null) {
            out.accept("§c找不到插件 " + name);
            return;
        }
        PluginDescription d = plugin.getDescription();
        out.accept("§e" + d.getFullName() + (plugin.isEnabled() ? " §a啟用中" : " §c已停用"));
        File current = fileOf(plugin);
        out.accept("§7檔案：" + (current == null ? "?" : current.getName() + (current.isFile() ? "" : "（已不存在）")));
        out.accept("§7依賴：" + (d.getDepend().isEmpty() ? "無" : String.join("、", d.getDepend()))
                + "　軟依賴：" + (d.getSoftDepend().isEmpty() ? "無" : String.join("、", d.getSoftDepend())));
        List<String> dependents = dependentsOf(this.manager.getPlugins(), d.getName());
        out.accept("§7被依賴：" + (dependents.isEmpty() ? "無" : String.join("、", dependents)));
        File latest = this.locate(plugin, s -> {
        });
        if (latest != null && !latest.equals(current)) {
            out.accept("§e資料夾裡有不同的 jar：" + latest.getName() + "，reload 會改用它");
        }
    }

    private Plugin loadFile(File file) {
        try {
            return this.manager.loadPlugin(file);
        } catch (Throwable e) {
            this.server.getLogger().logException(new RuntimeException(e));
            return null;
        }
    }

    /**
     * Plugin names and jar names are part of the tab completion, so send them again.
     */
    public void refreshCommandData() {
        Command command = this.server.getCommandMap().getCommand("plugin");
        if (command instanceof PluginControlCommand) {
            ((PluginControlCommand) command).refreshParameters(this.server);
        }
        for (Player player : this.server.getOnlinePlayers().values()) {
            player.sendCommandData();
        }
    }
}
