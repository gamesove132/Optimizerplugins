package ua.serveroptimizer.managers;

import ua.serveroptimizer.ServerOptimizer;

public class MemoryManager {

    private final ServerOptimizer plugin;
    private long lastGcTime = 0;

    public MemoryManager(ServerOptimizer plugin) {
        this.plugin = plugin;
    }

    public long getUsedRamMB() {
        Runtime rt = Runtime.getRuntime();
        return (rt.totalMemory() - rt.freeMemory()) / 1024 / 1024;
    }

    public long getTotalRamMB() {
        return Runtime.getRuntime().totalMemory() / 1024 / 1024;
    }

    public long getFreeRamMB() {
        Runtime rt = Runtime.getRuntime();
        return rt.freeMemory() / 1024 / 1024;
    }

    public long getMaxRamMB() {
        return Runtime.getRuntime().maxMemory() / 1024 / 1024;
    }

    public int getUsedPercent() {
        long max = getMaxRamMB();
        if (max == 0) return 0;
        return (int) (getUsedRamMB() * 100 / max);
    }

    /** Запускає GC якщо потрібно. Повертає true якщо запустило. */
    public boolean tryGC() {
        if (!plugin.getConfig().getBoolean("auto_gc.enabled", true)) return false;

        long freeMb = getFreeRamMB();
        long triggerMb = plugin.getConfig().getLong("auto_gc.trigger_free_ram_mb", 256);
        long cooldown = plugin.getConfig().getLong("auto_gc.cooldown_seconds", 60) * 1000L;
        long now = System.currentTimeMillis();

        if (freeMb < triggerMb && (now - lastGcTime) > cooldown) {
            System.gc();
            lastGcTime = now;
            plugin.getLogger().info("[Optimizer] GC запущено. Вільно до: " + getFreeRamMB() + " MB");
            return true;
        }
        return false;
    }

    /** Форсований GC за командою */
    public void forceGC() {
        long before = getUsedRamMB();
        System.gc();
        lastGcTime = System.currentTimeMillis();
        long after = getUsedRamMB();
        plugin.getLogger().info("[Optimizer] Force GC: " + before + " MB → " + after + " MB (звільнено " + (before - after) + " MB)");
    }

    public String getFormattedStats() {
        return String.format("RAM: %d/%d MB (%d%%) | Вільно: %d MB",
                getUsedRamMB(), getMaxRamMB(), getUsedPercent(), getFreeRamMB());
    }
}
