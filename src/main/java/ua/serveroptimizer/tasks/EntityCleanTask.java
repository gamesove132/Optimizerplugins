package ua.serveroptimizer.tasks;

import org.bukkit.scheduler.BukkitRunnable;
import ua.serveroptimizer.ServerOptimizer;
import ua.serveroptimizer.managers.ChunkManager;
import ua.serveroptimizer.managers.EntityManager;

public class EntityCleanTask extends BukkitRunnable {

    private final ServerOptimizer plugin;
    private final EntityManager entityManager;
    private final ChunkManager chunkManager;

    private int tickCounter = 0;

    // Інтервали в тіках (береться з конфіга при кожному запуску)
    private final int entityCheckTicks;
    private final int stackCheckTicks;
    private final int itemCleanTicks;
    private final int chunkUnloadTicks;
    private final int itemWarnTicks;

    public EntityCleanTask(ServerOptimizer plugin) {
        this.plugin = plugin;
        this.entityManager = plugin.getEntityManager();
        this.chunkManager  = plugin.getChunkManager();

        // Перетворюємо секунди → тіки (20 тіків = 1 сек), мінімум 20
        entityCheckTicks  = Math.max(20, plugin.getConfig().getInt("entity_limiter.check_interval_seconds", 15) * 20);
        stackCheckTicks   = Math.max(20, plugin.getConfig().getInt("mob_stacking.check_interval_seconds", 20) * 20);
        itemCleanTicks    = Math.max(20, plugin.getConfig().getInt("item_cleaner.check_interval_seconds", 60) * 20);
        chunkUnloadTicks  = Math.max(20, plugin.getConfig().getInt("chunk_unloader.check_interval_seconds", 30) * 20);
        itemWarnTicks     = itemCleanTicks - Math.max(20,
                plugin.getConfig().getInt("item_cleaner.warn_before_seconds", 30) * 20);
    }

    @Override
    public void run() {
        tickCounter++;

        // Попередження про очищення предметів
        if (itemWarnTicks > 0 && tickCounter % itemWarnTicks == 0) {
            int warnSec = plugin.getConfig().getInt("item_cleaner.warn_before_seconds", 30);
            plugin.getServer().broadcastMessage(
                    "§e[Optimizer] §fПредмети на землі будуть видалені через §c" + warnSec + "§f сек!");
        }

        // Ліміт ентітей
        if (tickCounter % entityCheckTicks == 0) {
            entityManager.cleanAllWorlds();
        }

        // Стекування мобів
        if (tickCounter % stackCheckTicks == 0) {
            entityManager.stackMobs();
        }

        // Очищення старих предметів
        if (tickCounter % itemCleanTicks == 0) {
            entityManager.cleanOldItems();
        }

        // Вивантаження чанків
        if (tickCounter % chunkUnloadTicks == 0) {
            chunkManager.unloadEmptyChunks();
        }

        // Скидаємо лічильник раз на 10 хвилин щоб не переповнювався
        if (tickCounter >= 12000) tickCounter = 0;
    }
}
