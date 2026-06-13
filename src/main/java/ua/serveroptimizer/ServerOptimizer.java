package ua.serveroptimizer;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import ua.serveroptimizer.commands.OptimizerCommand;
import ua.serveroptimizer.listeners.FireworkLimiter;
import ua.serveroptimizer.managers.ChunkManager;
import ua.serveroptimizer.managers.EntityManager;
import ua.serveroptimizer.managers.MemoryManager;
import ua.serveroptimizer.tasks.EntityCleanTask;
import ua.serveroptimizer.tasks.LagMonitorTask;

public class ServerOptimizer extends JavaPlugin {

    private MemoryManager memoryManager;
    private EntityManager entityManager;
    private ChunkManager  chunkManager;

    private EntityCleanTask cleanTask;
    private LagMonitorTask  monitorTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        memoryManager = new MemoryManager(this);
        entityManager = new EntityManager(this);
        chunkManager  = new ChunkManager(this);

        // Слухачі
        Bukkit.getPluginManager().registerEvents(new FireworkLimiter(this), this);

        // Команди
        OptimizerCommand cmd = new OptimizerCommand(this);
        getCommand("optimizer").setExecutor(cmd);
        getCommand("optimizer").setTabCompleter(cmd);

        // Таски
        startTasks();

        getLogger().info("ServerOptimizer увімкнено! RAM: " + memoryManager.getFormattedStats());
    }

    @Override
    public void onDisable() {
        if (cleanTask != null)   cleanTask.cancel();
        if (monitorTask != null) monitorTask.cancel();
        entityManager.cleanup();
        chunkManager.cleanup();
        getLogger().info("ServerOptimizer вимкнено.");
    }

    public void reload() {
        reloadConfig();
        if (cleanTask != null)   cleanTask.cancel();
        if (monitorTask != null) monitorTask.cancel();
        entityManager.cleanup();
        chunkManager.cleanup();
        startTasks();
    }

    private void startTasks() {
        // Моніторинг TPS/RAM
        if (getConfig().getBoolean("monitor.enabled", true)) {
            long interval = getConfig().getLong("monitor.interval_seconds", 10) * 20L;
            monitorTask = new LagMonitorTask(this);
            monitorTask.runTaskTimer(this, interval, interval);
        }

        // Очищення entities/чанків — таск тікає кожну секунду, сам визначає коли що робити
        cleanTask = new EntityCleanTask(this);
        cleanTask.runTaskTimer(this, 20L, 20L);
    }

    public MemoryManager getMemoryManager() { return memoryManager; }
    public EntityManager getEntityManager() { return entityManager; }
    public ChunkManager  getChunkManager()  { return chunkManager; }
}
