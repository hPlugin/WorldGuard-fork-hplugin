package com.sk89q.worldguard.bukkit.listener;

import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.flags.StateFlag.State;
import com.sk89q.worldguard.protection.managers.RegionManager;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

final class RegionRules {
    static RegionManager manager(World world) {
        return AbstractListener.getWorldConfig(world).useRegions ? AbstractListener.getRegionManager(world) : null;
    }

    static boolean denied(Location location, Player player, StateFlag flag) {
        RegionManager manager = manager(location.getWorld());
        if (manager == null || !manager.hasState(flag, State.DENY)) return false;
        LocalPlayer subject = player == null ? null : WorldGuardPlugin.inst().wrapPlayer(player);
        if (subject != null && WorldGuard.getInstance().getPlatform().getSessionManager()
                .hasBypass(subject, subject.getWorld())) return false;
        return manager.getApplicableRegions(point(location)).queryState(subject, flag) == State.DENY;
    }

    static BlockVector3 point(Location location) {
        return BlockVector3.at(location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }
}
