package ua.serveroptimizer.tasks;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import ua.serveroptimizer.ServerOptimizer;
import ua.serveroptimizer.managers.MemoryManager;

public class LagMonitorTask extends BukkitRunnable {

    private final ServerOptimizer plugin;
    private final MemoryManager memoryManager;

    // Антиспам — не надсилати те саме повідомлення частіше ніж раз на хвилину
    private long lastTpsWarn = 0;
    private long lastRamWarn = 0;

    public LagMonitorTask(ServerOptimizer plugin) {
        this.plugin = plugin;
        this.memoryManager = plugin.getMemoryManager();
    }

    @Override
    public void run() {
        double tps = getTPS();
        int ramPercent = memoryManager.getUsedPercent();
        long now = System.currentTimeMillis();

        double tpsThreshold = plugin.getConfig().getDouble("monitor.tps_warn_threshold", 17.0);
        int ramThreshold    = plugin.getConfig().getInt("monitor.ram_warn_percent", 85);

        // TPS попередження
        if (tps < tpsThreshold && (now - lastTpsWarn) > 60_000L) {
            lastTpsWarn = now;
            String msg = color("&c[Optimizer] &eLag виявлено! TPS: &c" + String.format("%.1f", tps)
                    + " &e(норма: 20.0)");
            alertAdmins(msg);
            plugin.getLogger().warning("[Optimizer] Low TPS: " + String.format("%.1f", tps));
        }

        // RAM попередження
        if (ramPercent >= ramThreshold && (now - lastRamWarn) > 60_000L) {
            lastRamWarn = now;
            String msg = color("&c[Optimizer] &eВисоке використання RAM: &c" + ramPercent + "% "
                    + "&7(" + memoryManager.getUsedRamMB() + "/" + memoryManager.getMaxRamMB() + " MB)");
            alertAdmins(msg);
            plugin.getLogger().warning("[Optimizer] High RAM: " + ramPercent + "%");
        }

        // Авто-GC якщо потрібно
        memoryManager.tryGC();
    }

    private double getTPS() {
        // Paper надає реальний TPS
        double[] tpsArr = Bukkit.getServer().getTPS();
        return Math.min(20.0, tpsArr[0]); // остання хвилина
    }

    private void alertAdmins(String msg) {
        if (!plugin.getConfig().getBoolean("monitor.notify_admins", true)) return;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.hasPermission("optimizer.admin")) {
                p.sendMessage(msg);
            }
        }
    }

    private String color(String s) { return s.replace("&", "§"); }
}
