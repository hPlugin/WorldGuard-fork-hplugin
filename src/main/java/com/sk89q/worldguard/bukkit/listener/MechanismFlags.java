package com.sk89q.worldguard.bukkit.listener;

import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag.State;
import com.sk89q.worldedit.math.BlockVector3;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.event.Event.Result;
import org.bukkit.event.EventException;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockRedstoneEvent;
import org.bukkit.event.entity.EntityEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;

final class MechanismFlags implements Listener {
    private static final String TRANSPORT = "io.papermc.paper.event.entity.ItemTransportingEntity";

    MechanismFlags(Plugin plugin) {
        register(plugin, "ValidateTargetEvent", "getBlock", "setAllowed", boolean.class, false);
        register(plugin, "SortEvent", "getContainerInventory", "setResult", Result.class, Result.DENY);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPower(BlockRedstoneEvent event) {
        if (event.getNewCurrent() <= event.getOldCurrent()) return;
        Block block = event.getBlock();
        var manager = RegionRules.manager(block.getWorld());
        if (manager != null && manager.hasState(Flags.REDSTONE, State.DENY)
                && manager.getApplicableRegions(BlockVector3.at(block.getX(), block.getY(), block.getZ()))
                .queryState(null, Flags.REDSTONE) == State.DENY) {
            event.setNewCurrent(0);
        }
    }

    private void register(Plugin plugin, String name, String target, String setter, Class<?> parameter, Object deny) {
        try {
            var type = Class.forName(TRANSPORT + name).asSubclass(EntityEvent.class);
            Method destination = type.getMethod(target);
            Method restrict = type.getMethod(setter, parameter);
            plugin.getServer().getPluginManager().registerEvent(type, this, EventPriority.HIGHEST, (listener, event) -> {
                if (!type.isInstance(event)) return;
                var entity = type.cast(event).getEntity();
                if (!entity.getType().name().equals("COPPER_GOLEM")) return;
                try {
                    Object container = destination.invoke(event);
                    Location location = container instanceof Block block ? block.getLocation()
                            : ((Inventory) container).getLocation();
                    if (RegionRules.denied(entity.getLocation(), null, Flags.COPPER_GOLEM)
                            || location != null && RegionRules.denied(location, null, Flags.COPPER_GOLEM)) {
                        restrict.invoke(event, deny);
                    }
                } catch (ReflectiveOperationException error) {
                    throw new EventException(error);
                }
            }, plugin, true);
        } catch (ClassNotFoundException absent) {
            plugin.getLogger().fine(name + " is unavailable on this version");
        } catch (NoSuchMethodException error) {
            throw new IllegalStateException("Unsupported Paper event " + name, error);
        }
    }
}
