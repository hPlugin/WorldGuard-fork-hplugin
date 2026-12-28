package com.sk89q.worldguard.config;

import com.sk89q.util.yaml.YAMLProcessor;

import java.util.logging.Logger;

public enum TickInterval {
    SELECTION("config.yml", "settings.selectionParticles.discoveryPeriodTicks", 30, 60, 40),
    LIMITS("config.yml", "settings.regions.limitCheckPeriodTicks", 20, 100, 50),
    TERRITORY("territoryNotifications.yml", "settings.updatePeriodTicks", 20, 40, 30);

    public final String file;
    public final String path;
    public final int minimum;
    public final int maximum;
    public final int fallback;

    TickInterval(String file, String path, int minimum, int maximum, int fallback) {
        this.file = file;
        this.path = path;
        this.minimum = minimum;
        this.maximum = maximum;
        this.fallback = fallback;
    }

    public int read(YAMLProcessor config, Logger logger) {
        Object value = config.getProperty(path);
        if (value instanceof Integer || value instanceof Long) {
            long ticks = ((Number) value).longValue();
            if (ticks >= minimum && ticks <= maximum) return (int) ticks;
        }
        String reason = value == null ? "missing" : "expected an integer in " + minimum + ".." + maximum;
        logger.warning(file + " [" + path + "] " + reason + ", using " + fallback + " ticks");
        return fallback;
    }
}
