package com.sk89q.worldguard.bukkit.listener;

import static com.sk89q.worldguard.bukkit.listener.AbstractListener.getWorldConfig;
import static com.sk89q.worldguard.bukkit.listener.AbstractListener.isRegionSupportEnabled;
import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.combine;
import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.isWhitelisted;
import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.tellErrorMessage;
import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.testBuild;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.cause.Cause;
import com.sk89q.worldguard.bukkit.event.block.BreakBlockEvent;
import com.sk89q.worldguard.bukkit.event.block.PlaceBlockEvent;
import com.sk89q.worldguard.bukkit.util.Materials;
import com.sk89q.worldguard.protection.association.RegionAssociable;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag.State;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Event.Result;
import org.bukkit.event.entity.EntityChangeBlockEvent;

import java.util.ArrayList;
import java.util.List;

final class RegionBlockChanges {
    static void onPlaceBlock(RegionProtectionListener listener, final PlaceBlockEvent event) {
        if (event.getResult() == Result.ALLOW) return;
        if (!isRegionSupportEnabled(event.getWorld())) return;
        if (isWhitelisted(event.getCause(), event.getWorld(), false)) return;
        if (isPistonCause(event.getCause())) return;

        final Material type = event.getEffectiveMaterial();
        final RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
        final RegionAssociable associable = listener.createRegionAssociable(event.getCause());

        if (event.getCause().getRootCause() instanceof Block
                && Materials.isLiquid(type)
                && !getWorldConfig(event.getWorld()).checkLiquidFlow) {
            return;
        }

        event.filter((Location target) -> {
            if (target == null) return true;
            boolean canPlace;
            String what;

            if (Materials.isFire(type)) {
                Block block = event.getCause().getFirstBlock();
                boolean fire = block != null && Materials.isFire(block.getType());
                boolean lava = block != null && Materials.isLava(block.getType());
                List<StateFlag> flags = new ArrayList<>();
                flags.add(Flags.BLOCK_PLACE);
                flags.add(Flags.LIGHTER);
                if (fire) flags.add(Flags.FIRE_SPREAD);
                if (lava) flags.add(Flags.LAVA_FIRE);
                canPlace = query.testBuild(BukkitAdapter.adapt(target), associable,
                        combine(event, flags.toArray(StateFlag[]::new)));
                what = "@wg:protectionActionPlaceFire@";

            } else if (type == Material.FROSTED_ICE) {
                event.setSilent(true);
                canPlace = testBuild(query, BukkitAdapter.adapt(target), associable, event,
                        Flags.BLOCK_PLACE, Flags.FROSTED_ICE_FORM);
                what = "@wg:protectionActionUseFrostwalker@";

            } else {
                canPlace = testBuild(query, BukkitAdapter.adapt(target), associable, event, Flags.BLOCK_PLACE);
                what = "@wg:protectionActionPlaceBlock@";
            }

            if (!canPlace) {
                tellErrorMessage(event, event.getCause(), target, what);
                return false;
            }

            return true;
        });
    }

    static void onBreakBlock(RegionProtectionListener listener, final BreakBlockEvent event) {
        if (event.getResult() == Result.ALLOW) return;
        if (!isRegionSupportEnabled(event.getWorld())) return;
        if (isWhitelisted(event.getCause(), event.getWorld(), false)) return;
        if (isPistonCause(event.getCause())) return;

        final RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();

        if (!event.isCancelled()) {
            final RegionAssociable associable = listener.createRegionAssociable(event.getCause());

            if (isProjectileTntIgnition(event)) {
                event.filter(target -> target == null || canIgniteTntWithProjectile(listener, event, target, associable, query));
                return;
            }

            event.filter((Location target) -> {
                if (target == null) return true;
                boolean canBreak;
                String what;

                if (event.getCause().find(EntityType.TNT, EntityType.TNT_MINECART) != null) {
                    canBreak = testBuild(query, BukkitAdapter.adapt(target), associable, event,
                            Flags.BLOCK_BREAK, Flags.TNT);
                    what = "@wg:protectionActionUseDynamite@";

                } else {
                    canBreak = testBuild(query, BukkitAdapter.adapt(target), associable, event, Flags.BLOCK_BREAK);
                    what = "@wg:protectionActionBreakBlock@";
                }

                if (!canBreak) {
                    tellErrorMessage(event, event.getCause(), target, what);
                    return false;
                }

                return true;
            });
        }
    }

    private static boolean isProjectileTntIgnition(BreakBlockEvent event) {
        return event.getOriginalEvent() instanceof EntityChangeBlockEvent change
                && change.getBlock().getType() == Material.TNT
                && change.getTo() == Material.AIR
                && change.getEntity() instanceof Projectile projectile
                && projectile.getFireTicks() > 0;
    }

    private static boolean canIgniteTntWithProjectile(
            RegionProtectionListener listener, BreakBlockEvent event, Location target,
            RegionAssociable associable, RegionQuery query) {
        return !listener.blocksMechanic(getWorldConfig(target.getWorld()).blockProjectileTntIgnition, target, associable)
                && query.queryState(BukkitAdapter.adapt(target), associable,
                        combine(event, Flags.TNT, Flags.INTERACT)) != State.DENY;
    }

    private static boolean isPistonCause(Cause cause) {
        Block block = cause.getFirstBlock();
        return block != null && Materials.isPistonBlock(block.getType());
    }
}
