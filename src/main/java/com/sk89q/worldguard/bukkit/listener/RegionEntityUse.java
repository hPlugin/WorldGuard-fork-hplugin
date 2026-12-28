package com.sk89q.worldguard.bukkit.listener;

import static com.sk89q.worldguard.bukkit.listener.AbstractListener.getWorldConfig;
import static com.sk89q.worldguard.bukkit.listener.AbstractListener.isRegionSupportEnabled;
import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.isWhitelisted;
import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.queryState;
import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.tellErrorMessage;
import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.testBuild;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.event.entity.UseEntityEvent;
import com.sk89q.worldguard.bukkit.util.Entities;
import com.sk89q.worldguard.protection.association.RegionAssociable;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag.State;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.Event.Result;
import org.bukkit.event.entity.PlayerLeashEntityEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;

import javax.annotation.Nullable;

final class RegionEntityUse {
    static void onUseEntity(RegionProtectionListener listener, UseEntityEvent event) {
        if (event.getResult() == Result.ALLOW) return;
        if (!isRegionSupportEnabled(event.getWorld())) return;
        if (isWhitelisted(event.getCause(), event.getWorld(), false)) return;

        Location target = event.getTarget();
        RegionAssociable associable = listener.createRegionAssociable(event.getCause());
        RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
        String deniedAction = deniedUseAction(event, target, associable, query);
        if (deniedAction != null) {
            tellErrorMessage(event, event.getCause(), target, deniedAction);
            event.setCancelled(true);
        }
    }

    @Nullable
    private static String deniedUseAction(
            UseEntityEvent event, Location target, RegionAssociable associable, RegionQuery query) {
        Entity entity = event.getEntity();
        if (Entities.isHostile(entity) || Entities.isAmbient(entity)
                || Entities.isNPC(entity) || entity instanceof Player) {
            boolean allowed = !event.hasRelevantFlags()
                    || queryState(query, BukkitAdapter.adapt(target), associable, event) != State.DENY;
            return allowed ? null : "@wg:protectionActionUse@";
        }
        if (Entities.isConsideredBuildingIfUsed(entity)

                || event.getOriginalEvent() instanceof InventoryOpenEvent) {
            return deniedBuildingUseAction(event, target, associable, query);
        }
        if (Entities.isRiddenOnUse(entity)) {
            if (!(event.getOriginalEvent() instanceof PlayerLeashEntityEvent)) return null;
            boolean allowed = testBuild(query, BukkitAdapter.adapt(target), associable, event);
            return allowed ? null : "@wg:protectionActionUse@";
        }
        boolean allowed = testBuild(
                query, BukkitAdapter.adapt(target), associable, event, Flags.INTERACT);
        return allowed ? null : "@wg:protectionActionUse@";
    }

    @Nullable
    private static String deniedBuildingUseAction(
            UseEntityEvent event, Location target, RegionAssociable associable, RegionQuery query) {
        Entity entity = event.getEntity();
        EntityType type = entity.getType();
        if ((type == EntityType.ITEM_FRAME || type == EntityType.GLOW_ITEM_FRAME)
                && event.getCause().getFirstPlayer() != null
                && ((ItemFrame) entity).getItem().getType() != Material.AIR) {
            boolean allowed = testBuild(query, BukkitAdapter.adapt(target), associable,
                    event, Flags.ITEM_FRAME_ROTATE);
            return allowed ? null : "@wg:protectionActionChange@";
        }
        if (type == EntityType.HOPPER_MINECART
                && getWorldConfig(event.getWorld()).allowHopperMinecartAccess
                && (event.getOriginalEvent() instanceof PlayerInteractEntityEvent
                        || event.getOriginalEvent() instanceof InventoryOpenEvent)) {
            boolean allowed = testBuild(query, BukkitAdapter.adapt(target), associable,
                    event, Flags.HOPPER_MINECART_ACCESS);
            return allowed ? null : "@wg:protectionActionOpen@";
        }
        if (event.getOriginalEvent() instanceof InventoryOpenEvent
                || event.getOriginalEvent() instanceof InventoryMoveItemEvent) {
            boolean allowed = testBuild(query, BukkitAdapter.adapt(target), associable,
                    event, Flags.CHEST_ACCESS);
            return allowed ? null : "@wg:protectionActionOpen@";
        }
        boolean allowed = testBuild(query, BukkitAdapter.adapt(target), associable, event);
        return allowed ? null : "@wg:protectionActionChange@";
    }
}
