package com.sk89q.worldguard.bukkit.listener;

import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag.State;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

final class DeathFlagListener implements Listener {
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        var manager = RegionRules.manager(player.getWorld());
        if (manager == null || !manager.hasState(Flags.KEEP_INVENTORY, State.ALLOW)
                && !manager.hasState(Flags.KEEP_EXPERIENCE, State.ALLOW)) return;
        var subject = WorldGuardPlugin.inst().wrapPlayer(player);
        var regions = manager.getApplicableRegions(RegionRules.point(player.getLocation()));
        if (regions.queryState(subject, Flags.KEEP_INVENTORY) == State.ALLOW && !event.getKeepInventory()) {
            event.getDrops().clear();
            event.getItemsToKeep().clear();
            event.setKeepInventory(true);
        }
        if (regions.queryState(subject, Flags.KEEP_EXPERIENCE) == State.ALLOW) {
            event.setKeepLevel(true);
            event.setDroppedExp(0);
        }
    }
}
