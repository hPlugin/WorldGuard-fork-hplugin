package com.sk89q.worldguard.bukkit.listener;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.BukkitRegionContainer;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.bukkit.session.BukkitSessionManager;
import com.sk89q.worldguard.bukkit.util.Entities;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import com.sk89q.worldguard.session.MoveType;
import com.sk89q.worldguard.session.Session;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;

@SuppressWarnings("deprecation")
public abstract class MovementEvents extends AbstractListener {
    protected MovementEvents(WorldGuardPlugin plugin) {
        super(plugin);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        LocalPlayer player = getPlugin().wrapPlayer(event.getPlayer());

        Session session = WorldGuard.getInstance().getPlatform().getSessionManager().get(player);
        session.testMoveTo(player, BukkitAdapter.adapt(event.getRespawnLocation()), MoveType.RESPAWN, true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerToggleFlight(PlayerToggleFlightEvent event) {
        if (event.isFlying() && !isFlightAllowed(event.getPlayer(), event.getPlayer().getLocation(), Flags.FLY)) {
            event.setCancelled(true);
            disableFlight(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityToggleGlide(EntityToggleGlideEvent event) {
        if (event.isGliding() && event.getEntity() instanceof Player player
                && !isFlightAllowed(player, player.getLocation(), Flags.ELYTRA)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerTeleportFlight(PlayerTeleportEvent event) {
        if (event.getTo() != null) {
            enforceFlightFlags(event.getPlayer(), event.getTo());
        }
    }

    @EventHandler
    public void onVehicleEnter(VehicleEnterEvent event) {
        Entity entity = event.getEntered();
        if (entity instanceof Player bukkitPlayer) {
            LocalPlayer player = getPlugin().wrapPlayer(bukkitPlayer);
            Session session = WorldGuard.getInstance().getPlatform().getSessionManager().get(player);
            if (null != session.testMoveTo(player, BukkitAdapter.adapt(event.getVehicle().getLocation()), MoveType.EMBARK, true)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        final Player player = event.getPlayer();
        getPlugin().clearClaimExpansionPreference(player.getUniqueId());
        LocalPlayer localPlayer = getPlugin().wrapPlayer(player);

        Session session = WorldGuard.getInstance().getPlatform().getSessionManager().get(localPlayer);
        com.sk89q.worldedit.util.Location loc = session.testMoveTo(localPlayer,
            BukkitAdapter.adapt(event.getPlayer().getLocation()), MoveType.OTHER_CANCELLABLE);
        if (loc != null) {
            if (getPlugin().isFolia()) {
                player.teleportAsync(BukkitAdapter.adapt(loc));
            } else {
                player.teleport(BukkitAdapter.adapt(loc));
            }
        }

        session.uninitialize(localPlayer);
        ((BukkitSessionManager) WorldGuard.getInstance().getPlatform()
                .getSessionManager()).remove(localPlayer);
        getPlugin().forgetPlayer(player);
    }

    private boolean isFlightAllowed(Player player, Location location, StateFlag flag) {
        if (Entities.isNPC(player)) {
            return true;
        }
        RegionManager manager = ((BukkitRegionContainer) WorldGuard.getInstance().getPlatform()
                .getRegionContainer()).get(location.getWorld());
        if (manager == null || !manager.hasState(flag, StateFlag.State.DENY)) {
            return true;
        }

        LocalPlayer localPlayer = getPlugin().wrapPlayer(player);
        if (WorldGuard.getInstance().getPlatform().getSessionManager()
                .hasBypass(localPlayer, BukkitAdapter.adapt(location.getWorld()))) {
            return true;
        }

        RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
        return query.testState(BukkitAdapter.adapt(location), localPlayer, flag);
    }

    private void enforceFlightFlags(Player player, Location location) {
        boolean flying = hasFlight(player);
        boolean gliding = player.isGliding();
        if (!flying && !gliding || Entities.isNPC(player)) {
            return;
        }
        RegionManager manager = ((BukkitRegionContainer) WorldGuard.getInstance().getPlatform()
                .getRegionContainer()).get(location.getWorld());
        if (manager == null) {
            return;
        }
        boolean checkFly = flying && manager.hasState(Flags.FLY, StateFlag.State.DENY);
        boolean checkElytra = gliding && manager.hasState(Flags.ELYTRA, StateFlag.State.DENY);
        if (!checkFly && !checkElytra) {
            return;
        }

        LocalPlayer localPlayer = getPlugin().wrapPlayer(player);
        if (WorldGuard.getInstance().getPlatform().getSessionManager()
                .hasBypass(localPlayer, BukkitAdapter.adapt(location.getWorld()))) {
            return;
        }

        RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
        com.sk89q.worldedit.util.Location target = BukkitAdapter.adapt(location);
        if (checkFly && !query.testState(target, localPlayer, Flags.FLY)) {
            disableFlight(player);
        }
        if (checkElytra && !query.testState(target, localPlayer, Flags.ELYTRA)) {
            player.setGliding(false);
        }
    }

    protected static boolean hasFlight(Player player) {
        return player.getAllowFlight() || player.isFlying();
    }

    protected static void disableFlight(Player player) {
        if (player.isFlying()) {
            player.setFlying(false);
        }
        if (player.getAllowFlight()) {
            player.setAllowFlight(false);
        }
    }

    @EventHandler
    public void onEntityMount(EntityMountEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof Player bukkitPlayer) {
            LocalPlayer player = getPlugin().wrapPlayer(bukkitPlayer);
            Session session = WorldGuard.getInstance().getPlatform().getSessionManager().get(player);
            if (null != session.testMoveTo(player, BukkitAdapter.adapt(event.getMount().getLocation()), MoveType.EMBARK, true)) {
                event.setCancelled(true);
            }
        }
    }
}
