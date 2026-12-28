package com.sk89q.worldguard.protection.flags;

import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.registry.FlagConflictException;
import com.sk89q.worldguard.protection.flags.registry.FlagRegistry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

final class BuiltinRegistration {
    private static final List<String> NAMES = new ArrayList<>();
    static final List<String> BUILTINS = Collections.unmodifiableList(NAMES);

    static <T extends Flag<?>> T register(final T flag) throws FlagConflictException {
        WorldGuard.getInstance().getFlagRegistry().register(flag);
        NAMES.add(flag.getName());
        return flag;
    }

    static <T extends Flag<?>> T register(final T flag, Consumer<T> cfg) throws FlagConflictException {
        T f = register(flag);
        cfg.accept(f);
        return f;
    }

    static Flag<?> fuzzyMatchFlag(FlagRegistry flagRegistry, String id) {
        final String compId = id.replace("-", "");
        for (Flag<?> flag : flagRegistry) {
            if (flag.getName().replace("-", "").equalsIgnoreCase(compId)) {
                return flag;
            }
        }

        return null;
    }
}
