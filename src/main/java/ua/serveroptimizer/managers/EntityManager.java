package ua.serveroptimizer.managers;

import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.entity.*;
import ua.serveroptimizer.ServerOptimizer;

import java.util.*;

public class EntityManager {

    private final ServerOptimizer plugin;

    // Стеки мобів: EntityUUID → кількість об'єднаних
    private final Map<UUID, Integer> mobStacks = new HashMap<>();

    public EntityManager(ServerOptimizer plugin) {
        this.plugin = plugin;
    }

    // ─── Ліміт мобів на чанк ───────────────────────────────────────────────

    public int cleanChunkEntities(Chunk chunk) {
        if (!plugin.getConfig().getBoolean("entity_limiter.enabled", true)) return 0;

        int maxMobs        = plugin.getConfig().getInt("entity_limiter.max_mobs_per_chunk", 30);
        int maxItems       = plugin.getConfig().getInt("entity_limiter.max_items_per_chunk", 40);
        int maxProjectiles = plugin.getConfig().getInt("entity_limiter.max_projectiles_per_chunk", 20);

        List<LivingEntity> mobs       = new ArrayList<>();
        List<Item>         items      = new ArrayList<>();
        List<Projectile>   projectiles = new ArrayList<>();

        for (Entity e : chunk.getEntities()) {
            if (e instanceof Player) continue;
            if (e instanceof Item item)           items.add(item);
            else if (e instanceof Projectile p)   projectiles.add(p);
            else if (e instanceof LivingEntity le) mobs.add(le);
        }

        int removed = 0;
        removed += removeExcess(mobs, maxMobs);
        removed += removeExcess(items, maxItems);
        removed += removeExcess(projectiles, maxProjectiles);
        return removed;
    }

    public int cleanAllWorlds() {
        int total = 0;
        for (World world : plugin.getServer().getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                total += cleanChunkEntities(chunk);
            }
        }
        if (total > 0)
            plugin.getLogger().info("[Optimizer] Entity limiter: видалено " + total + " зайвих entities");
        return total;
    }

    private <T extends Entity> int removeExcess(List<T> list, int max) {
        if (list.size() <= max) return 0;
        // Сортуємо: спочатку видаляємо "нейтральних" — щоб не вбивати тих що в бою
        list.sort((a, b) -> {
            boolean aPassive = isPassive(a);
            boolean bPassive = isPassive(b);
            return Boolean.compare(bPassive, aPassive); // пасивні видаляються першими
        });
        int toRemove = list.size() - max;
        for (int i = 0; i < toRemove; i++) {
            list.get(i).remove();
        }
        return toRemove;
    }

    private boolean isPassive(Entity e) {
        return e instanceof Animals || e instanceof WaterMob;
    }

    // ─── Стекування мобів ────────────────────────────────────────────────────

    public int stackMobs() {
        if (!plugin.getConfig().getBoolean("mob_stacking.enabled", true)) return 0;

        double radius   = plugin.getConfig().getDouble("mob_stacking.radius", 5);
        int    maxStack = plugin.getConfig().getInt("mob_stacking.max_stack_size", 50);
        int    stacked  = 0;

        for (World world : plugin.getServer().getWorlds()) {
            for (LivingEntity entity : world.getEntitiesByClass(LivingEntity.class)) {
                if (entity instanceof Player) continue;
                if (entity.isDead()) continue;

                int currentStack = mobStacks.getOrDefault(entity.getUniqueId(), 1);
                if (currentStack >= maxStack) continue;

                // Шукаємо однакових мобів поруч
                List<Entity> nearby = entity.getNearbyEntities(radius, radius, radius);
                for (Entity other : nearby) {
                    if (other.getType() != entity.getType()) continue;
                    if (other.isDead()) continue;
                    if (other instanceof Player) continue;

                    int otherStack = mobStacks.getOrDefault(other.getUniqueId(), 1);
                    int newStack = currentStack + otherStack;
                    if (newStack > maxStack) continue;

                    // Об'єднуємо: видаляємо other, збільшуємо стек entity
                    mobStacks.remove(other.getUniqueId());
                    other.remove();
                    mobStacks.put(entity.getUniqueId(), newStack);
                    currentStack = newStack;

                    // Оновлюємо назву
                    if (newStack > 1) {
                        entity.setCustomName("§6x" + newStack + " §f" + formatName(entity.getType().name()));
                        entity.setCustomNameVisible(true);
                    }
                    stacked++;
                    if (currentStack >= maxStack) break;
                }
            }
        }
        return stacked;
    }

    private String formatName(String typeName) {
        return typeName.replace("_", " ").substring(0, 1).toUpperCase()
                + typeName.replace("_", " ").substring(1).toLowerCase();
    }

    // ─── Очищення предметів на землі ─────────────────────────────────────────

    public int cleanOldItems() {
        if (!plugin.getConfig().getBoolean("item_cleaner.enabled", true)) return 0;

        long maxAgeMs = plugin.getConfig().getLong("item_cleaner.max_age_seconds", 300) * 1000L;
        int removed = 0;
        long now = System.currentTimeMillis();

        for (World world : plugin.getServer().getWorlds()) {
            for (Entity e : world.getEntities()) {
                if (!(e instanceof Item item)) continue;
                // Item.getTicksLived() — тіки живий (20 тіків = 1 сек)
                if (item.getTicksLived() * 50L >= maxAgeMs) {
                    item.remove();
                    removed++;
                }
            }
        }
        if (removed > 0)
            plugin.getLogger().info("[Optimizer] Item cleaner: видалено " + removed + " предметів");
        return removed;
    }

    public Map<UUID, Integer> getMobStacks() { return mobStacks; }

    public void cleanup() { mobStacks.clear(); }
}
