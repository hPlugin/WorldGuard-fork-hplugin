package com.sk89q.worldguard.bukkit.listener;

import static com.sk89q.worldguard.bukkit.listener.AbstractListener.getPlugin;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.bukkit.cause.Cause;
import com.sk89q.worldguard.bukkit.event.DelegateEvent;
import com.sk89q.worldguard.protection.association.RegionAssociable;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag.State;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;

@SuppressWarnings("deprecation")
final class RegionProtectionChecks {
    static void tellErrorMessage(DelegateEvent event, Cause cause, Location location, String what) {
        if (event.isSilent() || cause.isIndirect()) {
            return;
        }

        Object rootCause = cause.getRootCause();

        if (rootCause instanceof Player player) {
            RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
            LocalPlayer localPlayer = getPlugin().wrapPlayer(player);
            String message = query.queryValue(BukkitAdapter.adapt(location), localPlayer, Flags.DENY_MESSAGE);
            RegionProtectionListener.formatAndSendDenyMessage(what, localPlayer, message);
        }
    }

    static boolean isWhitelisted(Cause cause, World world, boolean pvp) {
        Object rootCause = cause.getRootCause();

        if (rootCause instanceof Player player) {
            LocalPlayer localPlayer = WorldGuardPlugin.inst().wrapPlayer(player);
            return !pvp && WorldGuard.getInstance().getPlatform().getSessionManager().hasBypass(localPlayer, localPlayer.getWorld());
        } else {
            return false;
        }
    }

    static boolean testBuild(
            RegionQuery query,
            com.sk89q.worldedit.util.Location target,
            RegionAssociable associable,
            DelegateEvent event) {
        return !event.hasRelevantFlags()
                ? query.testBuild(target, associable)
                : query.testBuild(target, associable, combine(event));
    }

    static boolean testBuild(
            RegionQuery query,
            com.sk89q.worldedit.util.Location target,
            RegionAssociable associable,
            DelegateEvent event,
            StateFlag flag) {
        return !event.hasRelevantFlags()
                ? query.testBuild(target, associable, flag)
                : query.testBuild(target, associable, combine(event, flag));
    }

    static boolean testBuild(
            RegionQuery query,
            com.sk89q.worldedit.util.Location target,
            RegionAssociable associable,
            DelegateEvent event,
            StateFlag first,
            StateFlag second) {
        return !event.hasRelevantFlags()
                ? query.testBuild(target, associable, first, second)
                : query.testBuild(target, associable, combine(event, first, second));
    }

    @Nullable
    static State queryState(
            RegionQuery query,
            com.sk89q.worldedit.util.Location target,
            RegionAssociable associable,
            DelegateEvent event) {
        return !event.hasRelevantFlags()
                ? null : query.queryState(target, associable, combine(event));
    }

    @Nullable
    static State queryState(
            RegionQuery query,
            com.sk89q.worldedit.util.Location target,
            RegionAssociable associable,
            DelegateEvent event,
            StateFlag flag) {
        return !event.hasRelevantFlags()
                ? query.queryState(target, associable, flag)
                : query.queryState(target, associable, combine(event, flag));
    }

    static StateFlag[] combine(DelegateEvent event, StateFlag... flag) {
        List<StateFlag> extra = event.getRelevantFlags();
        StateFlag[] flags = Arrays.copyOf(flag, flag.length + extra.size());
        for (int i = 0; i < extra.size(); i++) {
            flags[flag.length + i] = extra.get(i);
        }
        return flags;
    }
}
