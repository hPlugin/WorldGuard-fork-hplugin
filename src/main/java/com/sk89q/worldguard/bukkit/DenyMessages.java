package com.sk89q.worldguard.bukkit;

import com.sk89q.util.yaml.YAMLProcessor;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.util.MMSupport;
import org.bukkit.entity.Player;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

final class DenyMessages {
    static final long DEFAULT_MILLIS = 2500;
    private static final String PATH = "settings.messages.denyMessageCooldownMillis";
    private static final int MAX_PER_PLAYER = 64;
    private static final String ACTION_BAR = "actionbar!";
    private static final String TITLE = "title!";
    private static final List<String> COLORS = List.of(
            "black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple", "gold", "gray",
            "dark_gray", "blue", "green", "aqua", "red", "light_purple", "yellow", "white");

    private final long intervalNanos;
    private final Map<Player, LinkedHashMap<String, Long>> recent = new WeakHashMap<>();

    DenyMessages(long millis) {
        intervalNanos = TimeUnit.MILLISECONDS.toNanos(millis);
    }

    static DenyMessages load(YAMLProcessor yaml, Logger logger) {
        Object raw = yaml.getProperty(PATH);
        if (raw instanceof Number number) {
            long value = number.longValue();
            if (value == number.doubleValue() && (value == -1 || value >= 1000 && value <= 60000)) {
                return new DenyMessages(value);
            }
        }
        logger.warning("config.yml: " + PATH + " missing or invalid, expected -1 or 1000..60000 ms. Using "
                + DEFAULT_MILLIS + " ms");
        return new DenyMessages(DEFAULT_MILLIS);
    }

    boolean allow(Player player, String template) {
        return allow(player, template, System.nanoTime());
    }

    synchronized boolean allow(Player player, String template, long now) {
        if (intervalNanos < 0) return true;
        var times = recent.computeIfAbsent(player, ignored -> new LinkedHashMap<>());
        Long previous = times.get(template);
        if (previous != null && now - previous < intervalNanos) return false;
        if (previous != null) times.remove(template);
        if (times.size() >= MAX_PER_PLAYER) times.pollFirstEntry();
        times.put(template, now);
        return true;
    }

    void send(BukkitMessages messages, BukkitPlayer actor, String action, String template) {
        String text = template;
        if (text.indexOf('{') >= 0 || text.indexOf('%') >= 0) {
            text = WorldGuard.getInstance().getPlatform().getMatcher().replaceMacros(actor, text);
        }
        deliver(messages, actor.getPlayer(), action, text);
    }

    static void deliver(BukkitMessages messages, Player player, String action, String text) {
        if (text == null || text.isBlank()) return;
        String stripped = text.stripLeading();
        if (stripped.regionMatches(true, 0, ACTION_BAR, 0, ACTION_BAR.length())) {
            String body = stripped.substring(ACTION_BAR.length()).stripLeading();
            String line = renderLine(messages, player, action, body);
            if (!line.isBlank()) MessageDelivery.sendActionBar(player, line);
        } else if (stripped.regionMatches(true, 0, TITLE, 0, TITLE.length())) {
            String body = stripped.substring(TITLE.length()).replace("\\n", "\n").replace("\r\n", "\n");
            int split = body.indexOf('\n');
            String title = renderLine(messages, player, action, split < 0 ? body : body.substring(0, split));
            String subtitle = split < 0 ? "" : renderLine(messages, player, action, body.substring(split + 1));
            if (!title.isBlank() || !subtitle.isBlank()) {
                MessageDelivery.sendTitle(player, List.of(title, subtitle));
            }
        } else {
            String message = BukkitMessages.replacePlaceholder(text, "what", action);
            MMSupport.send(player, messages.render(message, false, player));
        }
    }

    private static String renderLine(BukkitMessages messages, Player player, String action, String input) {
        String line = input.strip();
        if (line.isEmpty()) return "";
        if (line.length() > 1 && line.charAt(0) == '&') {
            int color = Character.digit(line.charAt(1), 16);
            if (color >= 0) line = "<" + COLORS.get(color) + ">" + line.substring(2);
        }
        var rendered = messages.render(BukkitMessages.replacePlaceholder(line, "what", action), false, player);
        return rendered.isEmpty() ? "" : rendered.get(0);
    }
}
