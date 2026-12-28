package com.sk89q.worldguard.bukkit.listener;

import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.flags.LimitFlag;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.event.world.WorldLoadEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

final class RegionLimits implements Listener {
    private final WorldGuardPlugin plugin;
    private final AtomicBoolean queued = new AtomicBoolean();
    private final Map<UUID, WorldQuotas> worlds = new ConcurrentHashMap<>();
    private final EntityLimits entities = new EntityLimits(this);
    private final HopperLimits hoppers = new HopperLimits(this);
    private final EntityMovementLimits movement = new EntityMovementLimits(this);
    private boolean watchingMovement;
    private boolean watchingEntities;
    private boolean watchingHoppers;

    RegionLimits(WorldGuardPlugin plugin) {
        this.plugin = plugin;
    }

    void register() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        plugin.getConfigManager().limitChecks.start(this::refresh);
        LimitFlag.observe(this::requestRefresh);
    }

    @EventHandler
    public void onDisable(PluginDisableEvent event) {
        if (event.getPlugin() == plugin) LimitFlag.observe(null);
    }

    @EventHandler
    public void onLoad(WorldLoadEvent event) {
        requestRefresh();
    }

    private void requestRefresh() {
        if (!plugin.isEnabled() || !queued.compareAndSet(false, true)) return;
        plugin.getServer().getGlobalRegionScheduler().execute(plugin, () -> {
            queued.set(false);
            refresh();
        });
    }

    WorldQuotas get(World world) {
        return worlds.get(world.getUID());
    }

    private void refresh() {
        boolean moving = false;
        boolean mobs = false;
        boolean blocks = false;
        for (World world : plugin.getServer().getWorlds()) {
            var manager = RegionRules.manager(world);
            if (manager == null) {
                worlds.remove(world.getUID());
                continue;
            }
            WorldQuotas quotas = get(world);
            if (quotas == null || !quotas.current(manager)) {
                WorldQuotas next = new WorldQuotas(manager);
                if (quotas == null || !quotas.reuse(next)) {
                    quotas = next;
                    worlds.put(world.getUID(), quotas);
                    if (!quotas.entities.isEmpty() || !quotas.hoppers.isEmpty()) initialize(world, quotas);
                }
            }
            moving |= quotas.localEntities;
            mobs |= !quotas.entities.isEmpty();
            blocks |= !quotas.hoppers.isEmpty();
        }
        if (moving != watchingMovement) toggle(movement, watchingMovement = moving);
        if (mobs != watchingEntities) toggle(entities, watchingEntities = mobs);
        if (blocks != watchingHoppers) toggle(hoppers, watchingHoppers = blocks);
    }

    private void toggle(Listener listener, boolean active) {
        if (active) plugin.getServer().getPluginManager().registerEvents(listener, plugin);
        else HandlerList.unregisterAll(listener);
    }

    private void initialize(World world, WorldQuotas quotas) {
        Chunk[] loaded = world.getLoadedChunks();
        int count = 0;
        for (Chunk chunk : loaded) {
            int x = chunk.getX();
            int z = chunk.getZ();
            if (!quotas.intersects(x, z)) continue;
            quotas.pending.incrementAndGet();
            plugin.getServer().getRegionScheduler().runDelayed(plugin, world, x, z, task -> {
                try {
                    if (get(world) == quotas && world.isChunkLoaded(x, z)) quotas.scan(chunk, true);
                } finally {
                    quotas.pending.decrementAndGet();
                }
            }, 1 + count++ / 64);
        }
        quotas.pending.decrementAndGet();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLoad(ChunkLoadEvent event) {
        WorldQuotas quotas = get(event.getWorld());
        if (quotas == null || quotas.hoppers.isEmpty()) return;
        Chunk chunk = event.getChunk();
        if (quotas.intersects(chunk.getX(), chunk.getZ())) quotas.scan(chunk, false);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onUnload(ChunkUnloadEvent event) {
        WorldQuotas quotas = get(event.getWorld());
        if (quotas == null || quotas.hoppers.isEmpty()) return;
        quotas.unload(event.getChunk().getX(), event.getChunk().getZ());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWorldUnload(WorldUnloadEvent event) {
        worlds.remove(event.getWorld().getUID());
    }
}
