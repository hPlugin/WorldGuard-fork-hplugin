package com.sk89q.worldguard.bukkit.listener;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import org.bukkit.entity.Entity;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;

final class EntityLimits implements Listener {
    private final RegionLimits limits;

    EntityLimits(RegionLimits limits) {
        this.limits = limits;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSpawn(EntitySpawnEvent event) {
        check(event.getEntity(), event);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(EntityPlaceEvent event) {
        check(event.getEntity(), event);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHanging(HangingPlaceEvent event) {
        check(event.getEntity(), event);
    }

    private void check(Entity entity, Cancellable event) {
        WorldQuotas quotas = limits.get(entity.getWorld());
        if (quotas != null && !quotas.add(entity, true)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void spawnResult(EntitySpawnEvent event) {
        if (event.isCancelled()) remove(event.getEntity());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void placeResult(EntityPlaceEvent event) {
        if (event.isCancelled()) remove(event.getEntity());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void hangingResult(HangingPlaceEvent event) {
        if (event.isCancelled()) remove(event.getEntity());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onAdd(EntityAddToWorldEvent event) {
        Entity entity = event.getEntity();
        WorldQuotas quotas = limits.get(entity.getWorld());
        if (quotas != null) quotas.add(entity, false);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRemove(EntityRemoveFromWorldEvent event) {
        remove(event.getEntity());
    }

    private void remove(Entity entity) {
        WorldQuotas quotas = limits.get(entity.getWorld());
        if (quotas != null && !quotas.entities.isEmpty()) quotas.remove(entity.getUniqueId());
    }
}
