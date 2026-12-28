package com.sk89q.worldguard.bukkit.listener;

import com.sk89q.worldguard.bukkit.cause.Cause;
import com.sk89q.worldguard.bukkit.event.entity.DestroyEntityEvent;
import com.sk89q.worldguard.bukkit.util.Events;
import com.sk89q.worldguard.protection.flags.Flags;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Hanging;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventException;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityEvent;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;

final class PaperEntityBreak {
    private static final String PACKAGE = "io.papermc.paper.event.entity.";

    static void register(Plugin plugin, Listener listener) {
        try {
            Class<? extends EntityEvent> base = Class.forName(PACKAGE + "EntityBreakEvent").asSubclass(EntityEvent.class);
            Class<?> byEntity = Class.forName(PACKAGE + "EntityBreakByEntityEvent");
            Method remover = byEntity.getMethod("getRemover");
            Method reason = base.getMethod("getCause");
            plugin.getServer().getPluginManager().registerEvent(base, listener, EventPriority.NORMAL,
                    (ignored, event) -> {
                        if (!base.isInstance(event) || !(event instanceof Cancellable cancellable)) return;
                        try {
                            Entity source = byEntity.isInstance(event) ? (Entity) remover.invoke(event) : null;
                            boolean explosion = "EXPLOSION".equals(((Enum<?>) reason.invoke(event)).name());
                            handle(base.cast(event), cancellable, source, explosion);
                        } catch (ReflectiveOperationException error) {
                            throw new EventException(error);
                        }
                    }, plugin, true);
        } catch (ClassNotFoundException absent) {
            plugin.getLogger().fine("Paper EntityBreakEvent is unavailable on this version");
        } catch (NoSuchMethodException error) {
            throw new IllegalStateException("Unsupported Paper EntityBreakEvent API", error);
        }
    }

    static void handle(EntityEvent event, Cancellable original, Entity source, boolean explosion) {
        if (event.getEntity() instanceof Hanging || source == null && !explosion) return;
        Cause cause = source == null ? Cause.unknown() : Cause.create(source);
        DestroyEntityEvent destroy = new DestroyEntityEvent(event, cause, event.getEntity());
        if (explosion) destroy.getRelevantFlags().add(Flags.OTHER_EXPLOSION);
        Events.fireToCancel(original, destroy);
    }
}
