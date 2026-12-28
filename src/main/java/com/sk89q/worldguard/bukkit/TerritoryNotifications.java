package com.sk89q.worldguard.bukkit;

import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.bukkit.event.player.ProcessPlayerEvent;
import com.sk89q.worldguard.bukkit.util.Entities;
import com.sk89q.worldguard.config.TerritoryNotificationSettings;
import com.sk89q.worldguard.config.TickInterval;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ConcurrentMap;

final class TerritoryNotifications implements Listener {

    private final WorldGuardPlugin plugin;
    private final ConcurrentMap<UUID, TerritoryTracker> trackers = new ConcurrentHashMap<>();
    private final ConcurrentLinkedQueue<TerritoryTracker> pending = new ConcurrentLinkedQueue<>();
    private volatile TerritoryNotificationSettings settings;
    private final GlobalTimer movement;
    private final GlobalTimer display;
    private boolean started;
    private int cycle;

    TerritoryNotifications(WorldGuardPlugin plugin) {
        this.plugin = plugin;
        movement = new GlobalTimer(plugin, TickInterval.TERRITORY.fallback);
        display = new GlobalTimer(plugin, 20);
    }

    void load() {
        TerritoryNotificationSettings next = TerritoryFile.read(plugin);
        if (next == null) return;
        settings = next;
        if (started) schedule();
    }

    void start() {
        if (started) return;
        started = true;
        schedule();
    }

    private void schedule() {
        TerritoryNotificationSettings current = settings;
        if (current == null || !current.enabled) {
            movement.stop();
            display.stop();
            for (TerritoryTracker tracker : trackers.values()) dispatch(tracker, true, false);
            pending.clear();
            return;
        }
        if (current.updatePeriodTicks == 20) movement.stop();
        else movement.repeat(() -> drain(false), current.updatePeriodTicks);
        display.repeat(this::refresh, 20);
        for (Player player : Bukkit.getOnlinePlayers()) requestUpdate(player);
    }

    void close() {
        started = false;
        movement.stop();
        display.stop();
        for (TerritoryTracker tracker : trackers.values()) tracker.clear();
        trackers.clear();
        pending.clear();
    }

    TerritoryTracker requestUpdate(Player player) {
        TerritoryNotificationSettings current = settings;
        if (current != null && !current.enabled) return null;
        TerritoryTracker tracker = trackers.get(player.getUniqueId());
        if (tracker == null) {
            if (current == null || !current.appliesTo(player.getWorld().getName()) || Entities.isNPC(player)) return null;
            tracker = trackers.computeIfAbsent(player.getUniqueId(),
                    ignored -> new TerritoryTracker(player, plugin.wrapPlayer(player)));
        } else if (tracker.disabled && tracker.settings == current && tracker.world == player.getWorld()) {
            return null;
        } else if (tracker.fixed != null && tracker.presentation != null && tracker.settings == current
                && tracker.world == player.getWorld() && tracker.worldConfig.useRegions) {
            return null;
        }
        if (!tracker.queued.get() && tracker.queued.compareAndSet(false, true)) pending.offer(tracker);
        return tracker;
    }

    void cacheRegions(Player player, Location location, RegionManager manager, ApplicableRegionSet regions) {
        TerritoryTracker tracker = requestUpdate(player);
        if (tracker == null || tracker.fixed != null || regions == null || regions.isVirtual()) return;
        tracker.cache(location, manager, regions);
    }

    private void refresh() {
        TerritoryNotificationSettings current = settings;
        cycle++;
        if (current.updatePeriodTicks == 20) drain(true);
        for (TerritoryTracker tracker : trackers.values()) {
            if (tracker.lastDispatchTick == cycle || tracker.settings != current && tracker.queued.get()) continue;
            if (tracker.presentation != null && tracker.presentation.needsRefresh()
                    || tracker.settings != current || tracker.retry) dispatch(tracker, false, true);
        }
    }

    private void drain(boolean refresh) {
        int remaining = trackers.size();
        while (remaining-- > 0) {
            TerritoryTracker tracker = pending.poll();
            if (tracker == null) break;
            dispatch(tracker, true, refresh);
        }
    }

    private void dispatch(TerritoryTracker tracker, boolean update, boolean refresh) {
        if (refresh) tracker.lastDispatchTick = cycle;
        if (plugin.isFolia()) {
            tracker.player.getScheduler().run(plugin, ignored -> process(tracker, update, refresh),
                    () -> retire(tracker));
        } else {
            process(tracker, update, refresh);
        }
    }

    private void process(TerritoryTracker tracker, boolean update, boolean refresh) {
        Player player = tracker.player;
        if (!player.isOnline() || trackers.get(player.getUniqueId()) != tracker) return;
        if (refresh && Entities.isNPC(player)) {
            trackers.remove(player.getUniqueId(), tracker);
            pending.remove(tracker);
            tracker.clear();
            return;
        }
        if (update || tracker.settings != settings || tracker.retry) {
            tracker.queued.set(false);
            tracker.update(plugin, settings, player.getLocation());
        } else if (tracker.fixed != null && !tracker.worldConfig.useRegions) {
            tracker.clear();
        }
        if (refresh && tracker.presentation != null) tracker.presentation.refresh(player, System.nanoTime());
    }

    private void retire(TerritoryTracker tracker) {
        trackers.remove(tracker.player.getUniqueId(), tracker);
        pending.remove(tracker);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        if (event.getTo() != null) requestUpdate(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerProcess(ProcessPlayerEvent event) {
        requestUpdate(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        requestUpdate(event.getPlayer());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        TerritoryTracker tracker = trackers.remove(event.getPlayer().getUniqueId());
        if (tracker != null) {
            pending.remove(tracker);
            tracker.clear();
        }
    }

    static ProtectedRegion selectCachedRegion(ApplicableRegionSet regions, BlockVector3 position, ProtectedRegion global) {
        ProtectedRegion selected = null;
        for (ProtectedRegion candidate : regions) {
            if (!candidate.isPhysicalArea() || !candidate.contains(position)) continue;
            if (selected == null || candidate.getPriority() > selected.getPriority()
                    || candidate.getPriority() == selected.getPriority()
                    && candidate.getId().compareTo(selected.getId()) < 0) selected = candidate;
        }
        return selected == null ? global : selected;
    }
}
