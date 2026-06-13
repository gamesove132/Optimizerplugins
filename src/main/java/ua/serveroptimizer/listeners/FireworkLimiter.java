package ua.serveroptimizer.listeners;

import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Firework;
import org.bukkit.event.*;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import ua.serveroptimizer.ServerOptimizer;

public class FireworkLimiter implements Listener {

    private final ServerOptimizer plugin;

    public FireworkLimiter(ServerOptimizer plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onFireworkLaunch(ProjectileLaunchEvent event) {
        if (!plugin.getConfig().getBoolean("particle_limiter.enabled", true)) return;
        if (!(event.getEntity() instanceof Firework)) return;

        int maxFireworks = plugin.getConfig().getInt("particle_limiter.max_fireworks", 10);

        long count = event.getEntity().getWorld().getEntities().stream()
                .filter(e -> e instanceof Firework)
                .count();

        if (count >= maxFireworks) {
            event.setCancelled(true);
        }
    }
}
