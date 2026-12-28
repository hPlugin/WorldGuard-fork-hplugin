package com.sk89q.worldguard.bukkit.listener;

import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.Flags;

import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import java.util.IdentityHashMap;
import java.util.concurrent.atomic.AtomicLong;

@SuppressWarnings("deprecation")
final class MovementFlags {
    static volatile Set<Flag<?>> movementFlags = Set.of(
            Flags.ENTRY,
            Flags.ENTRY_COMMAND,
            Flags.EXIT_COMMAND,
            Flags.ENTRY_CONSOLE_COMMAND,
            Flags.EXIT_CONSOLE_COMMAND,
            Flags.EXIT,
            Flags.EXIT_OVERRIDE,
            Flags.GREET_MESSAGE,
            Flags.GREET_TITLE,
            Flags.FAREWELL_MESSAGE,
            Flags.FAREWELL_TITLE,
            Flags.GAME_MODE,
            Flags.TIME_LOCK,
            Flags.WEATHER_LOCK,
            Flags.NOTIFY_ENTER,
            Flags.NOTIFY_LEAVE
    );
    private static Set<Flag<?>> registeredMovementFlags = movementFlags;
    private static final Map<Object, Set<Flag<?>>> movementFlagOwners =
            new IdentityHashMap<>();
    static final AtomicLong MOVEMENT_FLAGS_REVISION = new AtomicLong();

    public static synchronized void registerMovementFlag(
            Flag<?> flag) {
        HashSet<Flag<?>> updated =
                new HashSet<>(registeredMovementFlags);
        updated.add(flag);
        registeredMovementFlags = Set.copyOf(updated);
        refreshMovementFlags();
    }

    public static synchronized void setMovementFlags(Object owner,
            Set<? extends Flag<?>> flags) {
        if (flags.isEmpty()) {
            movementFlagOwners.remove(owner);
        } else {
            movementFlagOwners.put(owner, Set.copyOf(flags));
        }
        refreshMovementFlags();
    }

    private static void refreshMovementFlags() {
        HashSet<Flag<?>> updated =
                new HashSet<>(registeredMovementFlags);
        for (Set<Flag<?>> flags : movementFlagOwners.values()) updated.addAll(flags);
        Set<Flag<?>> active = Set.copyOf(updated);
        if (movementFlags.equals(active)) return;
        movementFlags = active;
        MOVEMENT_FLAGS_REVISION.incrementAndGet();
    }
}
