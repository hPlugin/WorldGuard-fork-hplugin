package com.sk89q.worldguard.bukkit.listener;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.BukkitRegionContainer;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.bukkit.util.Entities;
import com.sk89q.worldguard.internal.platform.WorldGuardPlatform;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.session.MoveType;
import com.sk89q.worldguard.session.Session;
import org.bukkit.Location;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerMoveEvent;

import java.util.Set;
import java.util.Map;
import java.util.WeakHashMap;

@SuppressWarnings("deprecation")
public class PlayerMoveListener extends MovementEvents {

    private final ThreadLocal<MovementInterestCache> movementInterestCache =
            ThreadLocal.withInitial(MovementInterestCache::new);

    public static void registerMovementFlag(Flag<?> flag) {
        MovementFlags.registerMovementFlag(flag);
    }

    public static void setMovementFlags(Object owner, Set<? extends Flag<?>> flags) {
        MovementFlags.setMovementFlags(owner, flags);
    }

    public PlayerMoveListener(WorldGuardPlugin plugin) {
        super(plugin);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null || from.getWorld().equals(to.getWorld()) && from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ()) {
            return;
        }

        final Player player = event.getPlayer();
        WorldGuardPlugin plugin = getPlugin();
        WorldGuardPlatform platform = WorldGuard.getInstance().getPlatform();
        BukkitRegionContainer container = (BukkitRegionContainer) platform.getRegionContainer();
        RegionManager regionManager = container.get(player.getWorld());
        if (!requiresMovementQuery(player, regionManager, platform)) {
            plugin.requestTerritoryUpdate(player);
            return;
        }
        LocalPlayer localPlayer = plugin.wrapPlayer(player);

        Session session = platform.getSessionManager().get(localPlayer);
        MoveType moveType = MoveType.MOVE;
        if (player.isGliding()) {
            moveType = MoveType.GLIDE;
        } else if (player.isSwimming()) {
            moveType = MoveType.SWIM;
        } else if (player.getVehicle() instanceof AbstractHorse) {
            moveType = MoveType.RIDE;
        }
        com.sk89q.worldedit.util.Location weLocation = session.testMoveTo(localPlayer, container.adapt(to), moveType);

        if (weLocation != null) {
            plugin.requestTerritoryUpdate(player);
            MovementRollback.redirect(plugin, event, BukkitAdapter.adapt(weLocation));
        } else {
            ApplicableRegionSet regions = session.getLastApplicableRegionSet();
            plugin.cacheTerritoryRegions(player, to, regionManager, regions);
            enforceFlightFlags(player, localPlayer, regions);
        }
    }

    private static void enforceFlightFlags(Player player, LocalPlayer localPlayer, ApplicableRegionSet regions) {
        if (regions == null) return;
        boolean flight = hasFlight(player);
        boolean gliding = player.isGliding();
        if (!flight && !gliding || Entities.isNPC(player)) {
            return;
        }
        boolean denyFly = flight && !regions.testState(localPlayer, Flags.FLY);
        boolean denyElytra = gliding && !regions.testState(localPlayer, Flags.ELYTRA);
        if ((!denyFly && !denyElytra) || WorldGuard.getInstance().getPlatform().getSessionManager()
                .hasBypass(localPlayer, localPlayer.getWorld())) {
            return;
        }
        if (denyFly) {
            disableFlight(player);
        }
        if (denyElytra) {
            player.setGliding(false);
        }
    }

    private boolean requiresMovementQuery(Player player, RegionManager manager, WorldGuardPlatform platform) {
        if (manager == null) {
            return false;
        }
        MovementInterest interest = movementInterestCache.get().get(manager);
        if (platform.getSessionManager().customHandlersRegistered()
                || interest.boundary) {
            return true;
        }
        return interest.flyDeny && hasFlight(player)
                || interest.elytraDeny && player.isGliding();
    }

    private static final class MovementInterestCache {

        private final Map<RegionManager, InterestEntry> worlds = new WeakHashMap<>();
        private RegionManager manager;
        private long flagRevision = -1;
        private long queryRevision = -1;
        private long movementFlagsRevision = -1;
        private MovementInterest interest;

        private MovementInterest get(RegionManager currentManager) {
            long currentFlagRevision = ProtectedRegion.flagRevision();
            long currentQueryRevision = currentManager.getQueryRevision();
            long currentMovementFlagsRevision = MovementFlags.MOVEMENT_FLAGS_REVISION.get();
            if (manager == currentManager && flagRevision == currentFlagRevision
                    && queryRevision == currentQueryRevision && movementFlagsRevision == currentMovementFlagsRevision) {
                return interest;
            }
            InterestEntry current = worlds.get(currentManager);
            if (current == null || current.flagRevision != currentFlagRevision
                    || current.queryRevision != currentQueryRevision
                    || current.movementFlagsRevision != currentMovementFlagsRevision) {
                current = new InterestEntry(currentFlagRevision, currentQueryRevision, currentMovementFlagsRevision,
                        new MovementInterest(
                        currentManager.hasAnyFlag(MovementFlags.movementFlags),
                        currentManager.hasState(Flags.FLY, StateFlag.State.DENY),
                        currentManager.hasState(Flags.ELYTRA, StateFlag.State.DENY)));
                worlds.put(currentManager, current);
            }
            manager = currentManager;
            flagRevision = current.flagRevision;
            queryRevision = current.queryRevision;
            movementFlagsRevision = current.movementFlagsRevision;
            interest = current.interest;
            return interest;
        }
    }

    private record InterestEntry(long flagRevision, long queryRevision, long movementFlagsRevision,
                                 MovementInterest interest) {
    }

    private record MovementInterest(boolean boundary, boolean flyDeny, boolean elytraDeny) {
    }
}
