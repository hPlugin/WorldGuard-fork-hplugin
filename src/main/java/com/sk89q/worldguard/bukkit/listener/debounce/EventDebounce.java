package com.sk89q.worldguard.bukkit.listener.debounce;

import com.sk89q.worldguard.bukkit.util.Events;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;

import javax.annotation.Nullable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.function.Supplier;

public class EventDebounce<K> {

    private static final int GENERATION_CAPACITY = 1024;

    private static final int SLOTS = 128;
    private volatile AtomicReferenceArray<Hit<K>> recent = new AtomicReferenceArray<>(SLOTS);

    private record Hit<K>(K key, Entry entry) {
    }

    private final long debounceNanos;
    private volatile ConcurrentMap<K, Entry> current = new ConcurrentHashMap<>();
    private volatile ConcurrentMap<K, Entry> previous = new ConcurrentHashMap<>();
    private final AtomicInteger currentSize = new AtomicInteger();

    public EventDebounce(int debounceTime) {
        debounceNanos = debounceTime * 1_000_000L;
    }

    public <T extends Event & Cancellable> void fireToCancel(Cancellable originalEvent, T firedEvent, K key) {
        Entry entry = getOrCreate(key);
        if (applyCached(entry, originalEvent)) return;
        synchronized (entry) {
            if (applyCached(entry, originalEvent)) return;
            boolean cancelled = Events.fireAndTestCancel(firedEvent);
            if (cancelled) {
                originalEvent.setCancelled(true);
            }
            entry.cancelled = cancelled;
        }
    }

    public <T extends Event & Cancellable> void fireToCancelLazy(Cancellable originalEvent, Supplier<T> factory, K key) {
        Entry entry = getOrCreate(key);
        if (applyCached(entry, originalEvent)) return;
        synchronized (entry) {
            if (applyCached(entry, originalEvent)) return;
            entry.cancelled = Events.fireAndTestCancel(factory.get());
            if (entry.cancelled) originalEvent.setCancelled(true);
        }
    }

    @Nullable
    public <T extends Event & Cancellable> Entry getIfNotPresent(K key, Cancellable originalEvent) {
        Entry entry = getOrCreate(key);
        if (applyCached(entry, originalEvent)) return null;
        synchronized (entry) {
            return applyCached(entry, originalEvent) ? null : entry;
        }
    }

    private static boolean applyCached(Entry entry, Cancellable originalEvent) {
        Boolean cancelled = entry.cancelled;
        if (cancelled == null) return false;
        if (cancelled) originalEvent.setCancelled(true);
        return true;
    }

    private Entry getOrCreate(K key) {
        long now = System.nanoTime();
        AtomicReferenceArray<Hit<K>> cache = recent;
        int slot = key.hashCode() & (SLOTS - 1);
        Hit<K> hit = cache.get(slot);
        if (hit != null && now < hit.entry.expiresAtNanos && key.equals(hit.key)) return hit.entry;
        ConcurrentMap<K, Entry> entries = current;
        Entry entry = entries.get(key);
        if (entry == null) {
            entry = previous.get(key);
        }
        if (entry != null && now < entry.expiresAtNanos) {
            return entry;
        }

        Entry created = new Entry(now + debounceNanos);
        while (true) {
            Entry raced = entries.putIfAbsent(key, created);
            if (raced == null) break;
            if (now < raced.expiresAtNanos) return raced;
            if (entries.replace(key, raced, created)) break;
        }
        cache.set(slot, new Hit<>(key, created));
        if (entries == current && currentSize.incrementAndGet() >= GENERATION_CAPACITY) {
            rotate();
        }
        return created;
    }

    private synchronized void rotate() {
        if (currentSize.get() < GENERATION_CAPACITY) {
            return;
        }
        previous = current;
        current = new ConcurrentHashMap<>();
        currentSize.set(0);
        recent = new AtomicReferenceArray<>(SLOTS);
    }

    public static <K> EventDebounce<K> create(int debounceTime) {
        return new EventDebounce<>(debounceTime);
    }

    public static class Entry {
        public final long expiresAtNanos;
        private volatile Boolean cancelled;

        public Entry() {
            this(Long.MAX_VALUE);
        }

        private Entry(long expiresAtNanos) {
            this.expiresAtNanos = expiresAtNanos;
        }

        public void setCancelled(boolean cancelled) {
            this.cancelled = cancelled;
        }
    }

}
