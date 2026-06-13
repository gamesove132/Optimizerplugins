package ua.serveroptimizer.managers;

import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.entity.Player;
import ua.serveroptimizer.ServerOptimizer;

import java.util.HashMap;
import java.util.Map;

public class ChunkManager {

    private final ServerOptimizer plugin;
    // "world:x:z" → timestamp коли стали порожніми
    private final Map<String, Long> emptyChunkTimestamps = new HashMap<>();

    public ChunkManager(ServerOptimizer plugin) {
        this.plugin = plugin;
    }

    public int unloadEmptyChunks() {
        if (!plugin.getConfig().getBoolean("chunk_unloader.enabled", true)) return 0;

        long maxEmptyMs = plugin.getConfig().getLong("chunk_unloader.unload_after_seconds", 120) * 1000L;
        long now = System.currentTimeMillis();
        int unloaded = 0;

        for (World world : plugin.getServer().getWorlds()) {
            // Не вивантажуємо спавн-чанки
            Chunk spawnChunk = world.getSpawnLocation().getChunk();

            for (Chunk chunk : world.getLoadedChunks()) {
                // Пропускаємо спавн-зону (радіус 3 чанки від спавну)
                if (Math.abs(chunk.getX() - spawnChunk.getX()) <= 3
                        && Math.abs(chunk.getZ() - spawnChunk.getZ()) <= 3) continue;

                boolean hasPlayer = false;
                for (Player p : world.getPlayers()) {
                    Chunk pc = p.getLocation().getChunk();
                    // Залишаємо чанки в радіусі 4 від гравця
                    if (Math.abs(pc.getX() - chunk.getX()) <= 4
                            && Math.abs(pc.getZ() - chunk.getZ()) <= 4) {
                        hasPlayer = true;
                        break;
                    }
                }

                String key = world.getName() + ":" + chunk.getX() + ":" + chunk.getZ();

                if (hasPlayer) {
                    emptyChunkTimestamps.remove(key);
                } else {
                    long since = emptyChunkTimestamps.getOrDefault(key, now);
                    emptyChunkTimestamps.putIfAbsent(key, now);

                    if ((now - since) >= maxEmptyMs) {
                        world.unloadChunk(chunk.getX(), chunk.getZ(), true);
                        emptyChunkTimestamps.remove(key);
                        unloaded++;
                    }
                }
            }
        }

        if (unloaded > 0)
            plugin.getLogger().info("[Optimizer] Chunk unloader: вивантажено " + unloaded + " чанків");
        return unloaded;
    }

    public int getLoadedChunkCount() {
        return plugin.getServer().getWorlds().stream()
                .mapToInt(w -> w.getLoadedChunks().length)
                .sum();
    }

    public void cleanup() {
        emptyChunkTimestamps.clear();
    }
}
