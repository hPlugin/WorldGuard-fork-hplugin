package com.sk89q.worldguard.bukkit.listener;

import io.papermc.paper.event.entity.EntityMoveEvent;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityTeleportEvent;
import org.bukkit.event.vehicle.VehicleMoveEvent;

final class EntityMovementLimits implements Listener {
    private final RegionLimits limits;

    EntityMovementLimits(RegionLimits limits) {
        this.limits = limits;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(EntityMoveEvent event) {
        if (event.hasChangedBlock()) move(event.getEntity(), event.getTo());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onVehicle(VehicleMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if (from.getBlockX() != to.getBlockX() || from.getBlockY() != to.getBlockY()
                || from.getBlockZ() != to.getBlockZ()) move(event.getVehicle(), to);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(EntityTeleportEvent event) {
        if (event.getTo() != null && event.getFrom().getWorld() == event.getTo().getWorld()) {
            move(event.getEntity(), event.getTo());
        }
    }

    private void move(Entity entity, Location to) {
        WorldQuotas quotas = limits.get(to.getWorld());
        if (quotas == null || !quotas.localEntities || !WorldQuotas.counted(entity)) return;
        quotas.add(entity.getUniqueId(), entity instanceof Mob, RegionRules.point(to), false);
    }
}
