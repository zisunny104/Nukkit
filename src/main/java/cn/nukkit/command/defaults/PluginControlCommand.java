package cn.nukkit.command.defaults;

import cn.nukkit.Player;
import cn.nukkit.Server;
import cn.nukkit.command.CommandSender;
import cn.nukkit.command.data.CommandDataVersions;
import cn.nukkit.command.data.CommandEnum;
import cn.nukkit.command.data.CommandParamType;
import cn.nukkit.command.data.CommandParameter;
import cn.nukkit.plugin.PluginReloader;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * /plugin reload|load|unload|status: swap a single plugin without restarting the server.
 * Uses the permission of /reload, there is no separate node.
 */
public class PluginControlCommand extends VanillaCommand {

    private static final List<String> ACTIONS = Arrays.asList("reload", "load", "unload", "status");

    public PluginControlCommand(String name) {
        super(name, "單獨重載、載入、卸載一個插件", "/plugin <reload|unload|status> <插件> [cascade]｜/plugin load <jar檔名>");
        this.setPermission("nukkit.command.reload");
        this.refreshParameters(Server.getInstance());
    }

    /**
     * The plugin and jar names change at runtime, so the enums are rebuilt every time the data is sent.
     */
    public void refreshParameters(Server server) {
        List<String> names = new ArrayList<>();
        List<String> jars = new ArrayList<>();
        if (server != null) {
            names.addAll(server.getPluginManager().getPlugins().keySet());
            File[] files = new File(server.getPluginPath()).listFiles((dir, n) -> n.toLowerCase(Locale.ROOT).endsWith(".jar"));
            if (files != null) {
                for (File file : files) {
                    jars.add(file.getName());
                }
            }
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        jars.sort(String.CASE_INSENSITIVE_ORDER);

        CommandEnum pluginNames = new CommandEnum("PluginNames", names);
        CommandEnum cascade = new CommandEnum("PluginCascade", "cascade");
        this.commandParameters.clear();
        for (String action : new String[]{"reload", "unload"}) {
            this.commandParameters.put(action, new CommandParameter[]{
                    CommandParameter.newEnum(action, new CommandEnum("PluginAction" + action, action)),
                    CommandParameter.newEnum("plugin", pluginNames),
                    CommandParameter.newEnum("cascade", true, cascade)
            });
        }
        this.commandParameters.put("status", new CommandParameter[]{
                CommandParameter.newEnum("status", new CommandEnum("PluginActionstatus", "status")),
                CommandParameter.newEnum("plugin", pluginNames)
        });
        this.commandParameters.put("load", new CommandParameter[]{
                CommandParameter.newEnum("load", new CommandEnum("PluginActionload", "load")),
                jars.isEmpty()
                        ? CommandParameter.newType("jar", CommandParamType.STRING)
                        : CommandParameter.newEnum("jar", new CommandEnum("PluginJars", jars))
        });
    }

    @Override
    public CommandDataVersions generateCustomCommandData(Player player) {
        this.refreshParameters(player.getServer());
        return super.generateCustomCommandData(player);
    }

    @Override
    public boolean execute(CommandSender sender, String commandLabel, String[] args) {
        if (!this.testPermission(sender)) {
            return true;
        }
        if (args.length < 2 || !ACTIONS.contains(args[0].toLowerCase(Locale.ROOT))) {
            sender.sendMessage("§e用法：" + this.getUsage());
            return true;
        }

        Server server = sender.getServer();
        PluginReloader reloader = new PluginReloader(server, server.getPluginManager());
        String action = args[0].toLowerCase(Locale.ROOT);
        boolean cascade = args.length > 2 && args[2].equalsIgnoreCase("cascade");
        if (args.length > 2 && !cascade) {
            sender.sendMessage("§e用法：" + this.getUsage());
            return true;
        }

        switch (action) {
            case "reload":
                reloader.reload(args[1], cascade, sender::sendMessage);
                break;
            case "unload":
                reloader.unload(args[1], cascade, sender::sendMessage);
                break;
            case "load":
                reloader.load(args[1], sender::sendMessage);
                break;
            default:
                reloader.status(args[1], sender::sendMessage);
                break;
        }
        return true;
    }
}
