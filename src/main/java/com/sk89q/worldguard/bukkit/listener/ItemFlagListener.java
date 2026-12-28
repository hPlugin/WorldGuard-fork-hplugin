package com.sk89q.worldguard.bukkit.listener;

import com.sk89q.worldguard.bukkit.util.Materials;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag.State;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.WindCharge;
import org.bukkit.event.Event.Result;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

final class ItemFlagListener implements Listener {
    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        Block clicked = event.getClickedBlock();
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && clicked != null
                && clicked.getType() == Material.ENDER_CHEST
                && RegionRules.denied(clicked.getLocation(), player, Flags.ENDER_CHEST)) {
            event.setUseInteractedBlock(Result.DENY);
        }
        if (event.useItemInHand() == Result.DENY || event.getAction() == Action.PHYSICAL) return;
        Material item = event.getMaterial();
        if (item == Material.WIND_CHARGE && event.getAction().isRightClick()
                && RegionRules.denied(player.getLocation(), player, Flags.WIND_CHARGE)) {
            event.setUseItemInHand(Result.DENY);
        } else if (item.name().endsWith("_SPEAR") && RegionRules.denied(player.getLocation(), player, Flags.SPEAR)) {
            event.setUseItemInHand(Result.DENY);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        if (event.getInventory().getType() == InventoryType.ENDER_CHEST
                && event.getPlayer() instanceof Player player
                && RegionRules.denied(player.getLocation(), player, Flags.ENDER_CHEST)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        var manager = RegionRules.manager(player.getWorld());
        if (manager == null || !manager.hasState(Flags.SPEAR, State.DENY)) return;
        ItemStack weapon = player.getInventory().getItemInMainHand();
        if (!weapon.getType().name().endsWith("_SPEAR")) return;
        if (RegionRules.denied(player.getLocation(), player, Flags.SPEAR)
                || RegionRules.denied(event.getEntity().getLocation(), player, Flags.SPEAR)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLaunch(ProjectileLaunchEvent event) {
        if (!(event.getEntity() instanceof WindCharge charge)) return;
        Player shooter = charge.getShooter() instanceof Player player ? player : null;
        Location source = shooter == null ? charge.getLocation() : shooter.getLocation();
        if (RegionRules.denied(source, shooter, Flags.WIND_CHARGE)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onResurrect(EntityResurrectEvent event) {
        if (event.getHand() != null && event.getEntity() instanceof Player player
                && RegionRules.denied(player.getLocation(), player, Flags.TOTEM)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCapture(PlayerBucketEntityEvent event) {
        if (deniedBucket(event.getPlayer(), event.getEntity().getLocation())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onRelease(PlayerBucketEmptyEvent event) {
        if (Materials.getBucketEntity(event.getBucket()) != null
                && deniedBucket(event.getPlayer(), event.getBlock().getLocation())) event.setCancelled(true);
    }

    private boolean deniedBucket(Player player, Location target) {
        return RegionRules.denied(target, player, Flags.BUCKET_ENTITIES)
                || RegionRules.denied(player.getLocation(), player, Flags.BUCKET_ENTITIES);
    }
}
