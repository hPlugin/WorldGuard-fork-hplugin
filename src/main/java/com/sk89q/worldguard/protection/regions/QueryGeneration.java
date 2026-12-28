package com.sk89q.worldguard.protection.regions;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;

final class QueryGeneration {
    private static final int CAPACITY = 32768;
    public final long id;
    public final long managerRevision;
    public final long structureRevision;
    private volatile Maps maps = new Maps(new ConcurrentHashMap<>(), new ConcurrentHashMap<>());

    QueryGeneration(long id, long managerRevision, long structureRevision) {
        this.id = id;
        this.managerRevision = managerRevision;
        this.structureRevision = structureRevision;
    }

    QueryCacheEntry getOrCreate(Long key) {
        Maps current = maps;
        QueryCacheEntry entry = current.current.get(key);
        if (entry == null) entry = current.previous.get(key);
        if (entry != null) return entry;
        QueryCacheEntry replacement = new QueryCacheEntry();
        QueryCacheEntry raced = current.current.putIfAbsent(key, replacement);
        if (raced != null) return raced;
        if (current.size.incrementAndGet() >= CAPACITY) rotate(current);
        return replacement;
    }

    private synchronized void rotate(Maps current) {
        if (maps == current && current.size.get() >= CAPACITY) {
            maps = new Maps(new ConcurrentHashMap<>(), current.current);
        }
    }

    private static final class Maps {
        public final ConcurrentMap<Long, QueryCacheEntry> current;
        public final ConcurrentMap<Long, QueryCacheEntry> previous;
        public final AtomicInteger size = new AtomicInteger();

        private Maps(ConcurrentMap<Long, QueryCacheEntry> current, ConcurrentMap<Long, QueryCacheEntry> previous) {
            this.current = current;
            this.previous = previous;
        }
    }
}
