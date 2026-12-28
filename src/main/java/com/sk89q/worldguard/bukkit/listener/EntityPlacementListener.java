package com.sk89q.worldguard.bukkit.listener;

import com.sk89q.worldguard.bukkit.cause.Cause;
import com.sk89q.worldguard.bukkit.event.entity.DestroyEntityEvent;
import com.sk89q.worldguard.bukkit.event.entity.SpawnEntityEvent;
import com.sk89q.worldguard.bukkit.util.Events;
import com.sk89q.worldguard.bukkit.util.Materials;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Hanging;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketEntityEvent;
import org.bukkit.plugin.Plugin;

final class EntityPlacementListener implements Listener {
    void register(Plugin plugin) {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        PaperEntityBreak.register(plugin, this);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(EntityPlaceEvent event) {
        if (event.getEntity() instanceof Hanging || event.getPlayer() == null) return;
        Cause cause = Cause.create(event.getPlayer());
        Events.fireToCancel(event, new SpawnEntityEvent(event, cause, event.getEntity()));
    }

    @EventHandler(ignoreCancelled = true)
    public void onCapture(PlayerBucketEntityEvent event) {
        Cause cause = Cause.create(event.getPlayer());
        Events.fireToCancel(event, new DestroyEntityEvent(event, cause, event.getEntity()));
    }

    @EventHandler(ignoreCancelled = true)
    public void onRelease(PlayerBucketEmptyEvent event) {
        EntityType type = Materials.getBucketEntity(event.getBucket());
        if (type == null) return;
        Cause cause = Cause.create(event.getPlayer());
        Events.fireToCancel(event, new SpawnEntityEvent(event, cause, event.getBlock().getLocation(), type));
    }
}
