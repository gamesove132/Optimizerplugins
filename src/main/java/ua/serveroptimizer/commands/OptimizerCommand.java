package ua.serveroptimizer.commands;

import org.bukkit.Bukkit;
import org.bukkit.command.*;
import ua.serveroptimizer.ServerOptimizer;
import ua.serveroptimizer.managers.ChunkManager;
import ua.serveroptimizer.managers.EntityManager;
import ua.serveroptimizer.managers.MemoryManager;

import java.util.List;

public class OptimizerCommand implements CommandExecutor, TabCompleter {

    private final ServerOptimizer plugin;

    public OptimizerCommand(ServerOptimizer plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("optimizer.admin")) {
            sender.sendMessage(color("&cНемає прав."));
            return true;
        }

        if (args.length == 0) { sendHelp(sender); return true; }

        switch (args[0].toLowerCase()) {
            case "stats"    -> handleStats(sender);
            case "gc"       -> handleGC(sender);
            case "chunks"   -> handleChunks(sender);
            case "entities" -> handleEntities(sender);
            case "reload"   -> handleReload(sender);
            default         -> sendHelp(sender);
        }
        return true;
    }

    private void handleStats(CommandSender sender) {
        MemoryManager mem = plugin.getMemoryManager();
        ChunkManager  chk = plugin.getChunkManager();

        double[] tps = Bukkit.getServer().getTPS();

        sender.sendMessage(color("&6╔═══════ &eServerOptimizer Stats &6═══════╗"));
        sender.sendMessage(color("&6║ &eTPS: &f" + fmt(tps[0]) + " &7(1хв) &f" + fmt(tps[1]) + " &7(5хв) &f" + fmt(tps[2]) + " &7(15хв)"));
        sender.sendMessage(color("&6║ &eRAM: &f" + mem.getUsedRamMB() + " MB &7/ &f" + mem.getMaxRamMB()
                + " MB &7(" + mem.getUsedPercent() + "%)"));
        sender.sendMessage(color("&6║ &eВільна RAM: &f" + mem.getFreeRamMB() + " MB"));
        sender.sendMessage(color("&6║ &eЗавантажено чанків: &f" + chk.getLoadedChunkCount()));
        sender.sendMessage(color("&6║ &eМобів у стеках: &f" + plugin.getEntityManager().getMobStacks().size()));

        // Потоки JVM
        int threads = Thread.activeCount();
        sender.sendMessage(color("&6║ &eАктивних потоків JVM: &f" + threads));
        sender.sendMessage(color("&6╚══════════════════════════════════╝"));
    }

    private void handleGC(CommandSender sender) {
        long before = plugin.getMemoryManager().getUsedRamMB();
        plugin.getMemoryManager().forceGC();
        long after = plugin.getMemoryManager().getUsedRamMB();
        sender.sendMessage(color("&a[Optimizer] GC виконано. RAM: &e" + before + " MB → " + after
                + " MB &a(звільнено &e" + (before - after) + " MB&a)"));
    }

    private void handleChunks(CommandSender sender) {
        sender.sendMessage(color("&e[Optimizer] Вивантаження порожніх чанків..."));
        int count = plugin.getChunkManager().unloadEmptyChunks();
        sender.sendMessage(color("&a[Optimizer] Вивантажено: &e" + count + " чанків"));
    }

    private void handleEntities(CommandSender sender) {
        sender.sendMessage(color("&e[Optimizer] Очищення зайвих entities..."));
        int removed = plugin.getEntityManager().cleanAllWorlds();
        int stacked = plugin.getEntityManager().stackMobs();
        int items   = plugin.getEntityManager().cleanOldItems();
        sender.sendMessage(color("&a[Optimizer] Видалено: &e" + removed + " &aентітей | Стеків: &e"
                + stacked + " &a| Предметів: &e" + items));
    }

    private void handleReload(CommandSender sender) {
        plugin.reload();
        sender.sendMessage(color("&a[Optimizer] Перезавантажено."));
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(color("&6=== ServerOptimizer ==="));
        sender.sendMessage(color("&e/optimizer stats &7— RAM, TPS, чанки"));
        sender.sendMessage(color("&e/optimizer gc &7— запустити збирач сміття"));
        sender.sendMessage(color("&e/optimizer chunks &7— вивантажити порожні чанки"));
        sender.sendMessage(color("&e/optimizer entities &7— очистити зайві entities"));
        sender.sendMessage(color("&e/optimizer reload &7— перезавантажити конфіг"));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("optimizer.admin")) return List.of();
        if (args.length == 1) {
            return List.of("stats", "gc", "chunks", "entities", "reload").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase())).toList();
        }
        return List.of();
    }

    private String fmt(double tps) {
        String s = String.format("%.1f", Math.min(20.0, tps));
        double v = Math.min(20.0, tps);
        if (v >= 18) return "§a" + s;
        if (v >= 15) return "§e" + s;
        return "§c" + s;
    }

    private String color(String s) { return s.replace("&", "§"); }
}
