package com.sk89q.worldguard.bukkit.listener;

import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.util.Vector;

final class MovementRollback {
    static void redirect(WorldGuardPlugin plugin, PlayerMoveEvent event, Location override) {
        Player player = event.getPlayer();
        Location to = event.getTo();
        override.setX(override.getBlockX() + 0.5);
        override.setY(override.getBlockY());
        override.setZ(override.getBlockZ() + 0.5);
        override.setPitch(to.getPitch());
        override.setYaw(to.getYaw());

        event.setTo(override.clone());

        Entity vehicle = player.getVehicle();
        if (vehicle == null) return;
        Entity current = vehicle;
        while (current != null) {
            Entity parent = current.getVehicle();
            current.eject();
            current.setVelocity(new Vector());
            Location target = override.clone();
            if (!(current instanceof LivingEntity)) target.add(0, 1, 0);
            current.teleportAsync(target);
            current = parent;
        }

        Location dismount = override.clone().add(0, 1, 0);
        player.teleportAsync(dismount.clone());
        Runnable task = () -> player.teleportAsync(dismount);
        if (plugin.isFolia()) {
            player.getScheduler().runDelayed(plugin, ignored -> task.run(), null, 1);
        } else {
            Bukkit.getScheduler().runTaskLater(plugin, task, 1);
        }
    }
}
