package com.sk89q.worldguard.bukkit.listener;

import com.sk89q.worldedit.math.BlockVector3;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;

final class HopperLimits implements Listener {
    private final RegionLimits limits;

    HopperLimits(RegionLimits limits) {
        this.limits = limits;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Block block = event.getBlockPlaced();
        if (block.getType() != Material.HOPPER || !event.canBuild()) return;
        WorldQuotas quotas = limits.get(block.getWorld());
        if (quotas != null && !quotas.place(point(block))) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onResult(BlockPlaceEvent event) {
        if (event.isCancelled() || !event.canBuild()) remove(event.getBlockPlaced());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        remove(event.getBlock());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onExplosion(BlockExplodeEvent event) {
        event.blockList().forEach(this::remove);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onExplosion(EntityExplodeEvent event) {
        event.blockList().forEach(this::remove);
    }

    private void remove(Block block) {
        if (block.getType() != Material.HOPPER) return;
        WorldQuotas quotas = limits.get(block.getWorld());
        if (quotas != null) quotas.hopper(point(block), false);
    }

    private BlockVector3 point(Block block) {
        return BlockVector3.at(block.getX(), block.getY(), block.getZ());
    }
}
