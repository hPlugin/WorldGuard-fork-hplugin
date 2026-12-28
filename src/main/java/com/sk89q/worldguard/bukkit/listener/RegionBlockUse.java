package com.sk89q.worldguard.bukkit.listener;

import static com.sk89q.worldguard.bukkit.listener.AbstractListener.isRegionSupportEnabled;
import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.isWhitelisted;
import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.tellErrorMessage;
import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.testBuild;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.event.block.UseBlockEvent;
import com.sk89q.worldguard.bukkit.util.Materials;
import com.sk89q.worldguard.protection.association.RegionAssociable;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.event.Event.Result;
import org.bukkit.event.Event;
import org.bukkit.event.player.PlayerTakeLecternBookEvent;

final class RegionBlockUse {
    static void onUseBlock(RegionProtectionListener listener, final UseBlockEvent event) {
        if (event.getResult() == Result.ALLOW) return;
        if (!isRegionSupportEnabled(event.getWorld())) return;
        if (isWhitelisted(event.getCause(), event.getWorld(), false)) return;

        final RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
        final RegionAssociable associable = listener.createRegionAssociable(event.getCause());

        event.filter((Location target) -> {
            if (target == null) return true;
            boolean canUse;
            String what;
            final Material type = target.getBlock().getType();

            if (Materials.isConsideredBuildingIfUsed(type)) {
                canUse = testBuild(query, BukkitAdapter.adapt(target), associable, event);
                what = "@wg:protectionActionUse@";

            } else if (Materials.isInventoryBlock(type)) {
                canUse = testBuild(query, BukkitAdapter.adapt(target), associable, event, Flags.CHEST_ACCESS);
                what = "@wg:protectionActionOpen@";

            } else if (handleAsInventoryUsage(event.getOriginalEvent())) {
                canUse = testBuild(query, BukkitAdapter.adapt(target), associable, event, Flags.CHEST_ACCESS);
                what = "@wg:protectionActionTake@";

            } else if (Materials.isAnvil(type)) {
                canUse = testBuild(query, BukkitAdapter.adapt(target), associable, event, Flags.USE_ANVIL);
                what = "@wg:protectionActionUse@";

            } else if (Materials.isBed(type)) {
                canUse = testBuild(query, BukkitAdapter.adapt(target), associable, event, Flags.INTERACT, Flags.SLEEP);
                what = "@wg:protectionActionSleep@";

            } else if (type == Material.RESPAWN_ANCHOR) {
                canUse = testBuild(query, BukkitAdapter.adapt(target), associable, event,
                        Flags.INTERACT, Flags.RESPAWN_ANCHORS);
                what = "@wg:protectionActionUseAnchors@";

            } else if (type == Material.TNT) {
                canUse = testBuild(query, BukkitAdapter.adapt(target), associable, event, Flags.INTERACT, Flags.TNT);
                what = "@wg:protectionActionUseExplosives@";

            } else if (Materials.isUseFlagApplicable(type)) {
                canUse = testBuild(query, BukkitAdapter.adapt(target), associable, event, Flags.INTERACT, Flags.USE);
                what = "@wg:protectionActionUse@";

            } else {
                canUse = testBuild(query, BukkitAdapter.adapt(target), associable, event, Flags.INTERACT);
                what = "@wg:protectionActionUse@";
            }

            if (!canUse) {
                tellErrorMessage(event, event.getCause(), target, what);
                return false;
            }

            return true;
        });
    }

    private static boolean handleAsInventoryUsage(Event event) {
        return event instanceof PlayerTakeLecternBookEvent;
    }
}
