package com.sk89q.worldguard.bukkit.listener;

import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.isWhitelisted;
import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.tellErrorMessage;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.BukkitMessages;
import com.sk89q.worldguard.bukkit.BukkitPlayer;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.bukkit.cause.Cause;
import com.sk89q.worldguard.bukkit.event.DelegateEvent;
import com.sk89q.worldguard.bukkit.event.block.BreakBlockEvent;
import com.sk89q.worldguard.bukkit.event.block.PlaceBlockEvent;
import com.sk89q.worldguard.bukkit.event.block.UseBlockEvent;
import com.sk89q.worldguard.bukkit.event.entity.DamageEntityEvent;
import com.sk89q.worldguard.bukkit.event.entity.DestroyEntityEvent;
import com.sk89q.worldguard.bukkit.event.entity.SpawnEntityEvent;
import com.sk89q.worldguard.bukkit.event.entity.UseEntityEvent;
import com.sk89q.worldguard.bukkit.internal.WGMetadata;
import com.sk89q.worldguard.bukkit.util.Entities;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.vehicle.VehicleExitEvent;

@SuppressWarnings("deprecation")
public class RegionProtectionListener extends AbstractListener {
    private static final String DISEMBARK_MESSAGE_KEY = "worldguard.region.disembarkMessage";
    private static final int LAST_MESSAGE_DELAY = 500;

    public RegionProtectionListener(WorldGuardPlugin plugin) {
        super(plugin);
    }

    static void formatAndSendDenyMessage(String what, LocalPlayer localPlayer, String message) {
        if (message == null || message.isBlank()) return;
        if (message.equals(Flags.DENY_MESSAGE.getDefault())) {
            localPlayer.print(deniedMessage(what));
        } else if (localPlayer instanceof BukkitPlayer player) {
            getConfig().sendDenial(player, what, message);
        } else {
            String text = WorldGuard.getInstance().getPlatform().getMatcher().replaceMacros(localPlayer, message);
            localPlayer.print(BukkitMessages.replacePlaceholder(text, "what", what));
        }
    }

    private static String deniedMessage(String action) {
        String actionPrefix = "@wg:protectionAction";
        if (!action.startsWith(actionPrefix)) {
            return action;
        }
        return "@wg:protectionDenied" + action.substring(actionPrefix.length());
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlaceBlock(final PlaceBlockEvent event) {
        RegionBlockChanges.onPlaceBlock(this, event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreakBlock(final BreakBlockEvent event) {
        RegionBlockChanges.onBreakBlock(this, event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onUseBlock(final UseBlockEvent event) {
        RegionBlockUse.onUseBlock(this, event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSpawnEntity(SpawnEntityEvent event) {
        RegionEntityChanges.onSpawnEntity(this, event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDestroyEntity(DestroyEntityEvent event) {
        RegionEntityChanges.onDestroyEntity(this, event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onUseEntity(UseEntityEvent event) {
        RegionEntityUse.onUseEntity(this, event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamageEntity(DamageEntityEvent event) {
        RegionEntityDamage.onDamageEntity(this, event);
    }

    @EventHandler
    public void onEntityMount(EntityMountEvent event) {
        Entity vehicle = event.getMount();
        if (!isRegionSupportEnabled(vehicle.getWorld())) return;
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        Cause cause = Cause.create(player);
        if (isWhitelisted(cause, vehicle.getWorld(), false)) {
            return;
        }
        RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
        Location location = vehicle.getLocation();
        LocalPlayer localPlayer = WorldGuardPlugin.inst().wrapPlayer(player);
        if (!query.testBuild(BukkitAdapter.adapt(location), localPlayer, Flags.RIDE, Flags.INTERACT)) {
            event.setCancelled(true);
            DelegateEvent dummy = new UseEntityEvent(event, cause, vehicle);
            tellErrorMessage(dummy, cause, vehicle.getLocation(), "@wg:protectionActionRide@");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onVehicleExit(VehicleExitEvent event) {
        Entity vehicle = event.getVehicle();
        if (!isRegionSupportEnabled(vehicle.getWorld())) return;
        Entity exited = event.getExited();

        if (vehicle instanceof Tameable && exited instanceof Player player && !Entities.isNPC(player)) {
            LocalPlayer localPlayer = WorldGuardPlugin.inst().wrapPlayer(player);
            if (!isWhitelisted(Cause.create(player), vehicle.getWorld(), false)) {
                RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
                Location location = vehicle.getLocation();
                if (!query.testBuild(BukkitAdapter.adapt(location), localPlayer, Flags.RIDE, Flags.INTERACT)) {
                    long now = System.currentTimeMillis();
                    Long lastTime = WGMetadata.getIfPresent(player, DISEMBARK_MESSAGE_KEY, Long.class);
                    if (lastTime == null || now - lastTime >= LAST_MESSAGE_DELAY) {
                        getPlugin().getMessages().send(player, "@wg:disembarkDenied@");
                        WGMetadata.put(player, DISEMBARK_MESSAGE_KEY, now);
                    }

                    event.setCancelled(true);
                }
            }
        }
    }
}
