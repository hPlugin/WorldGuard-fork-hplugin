package com.sk89q.worldguard.bukkit;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.plugin.Plugin;

public final class GlobalTimer {
    private final Plugin plugin;
    private Runnable action;
    private volatile ScheduledTask task;
    private int period;

    GlobalTimer(Plugin plugin, int period) {
        this.plugin = plugin;
        this.period = period;
    }

    public synchronized void start(Runnable action) {
        this.action = action;
        schedule(1);
    }

    synchronized void configure(int ticks) {
        period = ticks;
        if (action != null) schedule(1);
    }

    synchronized void repeat(Runnable action, int ticks) {
        if (task != null && period == ticks) return;
        this.action = action;
        period = ticks;
        schedule(ticks);
    }

    private void schedule(int delay) {
        ScheduledTask previous = task;
        Runnable callback = action;
        task = plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(plugin, current -> {
            if (current == task) callback.run();
        }, delay, period);
        if (previous != null) previous.cancel();
    }

    synchronized void stop() {
        ScheduledTask previous = task;
        task = null;
        action = null;
        if (previous != null) previous.cancel();
    }
}
