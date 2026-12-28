package com.sk89q.worldguard.protection.regions;

import static com.google.common.base.Preconditions.checkNotNull;

import com.sk89q.worldedit.util.Location;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.RegionQuery.QueryOption;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class QueryCache {
    private final ConcurrentMap<World, WorldCache> worlds = new ConcurrentHashMap<>();
    private final ThreadLocal<RecentQueries> recent = ThreadLocal.withInitial(RecentQueries::new);
    private volatile long invalidationRevision;

    public ApplicableRegionSet queryContains(RegionManager manager, Location location, QueryOption option) {
        return queryContains(manager, location, option, null);
    }

    public ApplicableRegionSet queryContains(RegionManager manager, Location location, QueryOption option, Cursor cursor) {
        checkNotNull(manager);
        checkNotNull(location);
        checkNotNull(option);
        int x = location.getBlockX();
        int y = location.getBlockY();
        int z = location.getBlockZ();
        if (!isPackable(x, y, z)) return manager.getApplicableRegions(BlockVector3.at(x, y, z), option);
        long position = pack(x, y, z);
        LocalEntry personal = cursor == null ? null : cursor.recent.get();
        WorldCache world = personal == null ? null : personal.world;
        if (usable(world, manager)) {
            QueryGeneration generation = world.current();
            QueryCacheEntry entry = personal.find(world, generation, position, x, y, z);
            if (entry != null) {
                ApplicableRegionSet result = resolve(world, generation, entry, option, location);
                if (result != null) return result;
            }
        }
        return queryShared(manager, location, option, personal, world, position);
    }

    private ApplicableRegionSet queryShared(RegionManager manager, Location location, QueryOption option,
                                            LocalEntry personal, WorldCache world, long position) {
        RecentQueries local = recent.get();
        while (true) {
            if (!usable(world, manager)) world = worldCache(manager, (World) location.getExtent(), local);
            QueryGeneration generation = world.current();
            QueryCacheEntry entry = local.find(world, generation, position,
                    location.getBlockX(), location.getBlockY(), location.getBlockZ());
            boolean localMiss = entry == null;
            if (localMiss) entry = generation.getOrCreate(mix(position));
            ApplicableRegionSet result = resolve(world, generation, entry, option, location);
            if (result == null) continue;
            if (localMiss) local.remember(world, generation, position, entry);
            if (personal != null && personal.entry != entry) personal.set(world, generation, position, entry);
            return result;
        }
    }

    private ApplicableRegionSet resolve(WorldCache world, QueryGeneration generation, QueryCacheEntry entry,
                                        QueryOption option, Location location) {
        ApplicableRegionSet result = entry.result(option);
        if (result != null) return result;
        result = entry.get(option, world.manager, location);
        return usable(world, world.manager) && generation == world.current() ? result : null;
    }

    private WorldCache worldCache(RegionManager manager, World world, RecentQueries local) {
        for (LocalEntry entry : local.entries) if (usable(entry.world, manager)) return entry.world;
        WorldCache existing = worlds.get(world);
        if (usable(existing, manager)) return existing;
        return worlds.compute(world, (ignored, current) -> {
            if (usable(current, manager)) return current;
            if (current != null) current.retire();
            return new WorldCache(manager, invalidationRevision, this);
        });
    }

    private boolean usable(WorldCache cache, RegionManager manager) {
        return cache != null && cache.owner == this && cache.manager == manager && !cache.retired
                && cache.ownerRevision == invalidationRevision;
    }

    public void invalidate(World world) {
        WorldCache removed = worlds.remove(world);
        if (removed != null) removed.retire();
    }

    public synchronized void invalidateAll() {
        invalidationRevision++;
        worlds.forEach((world, cache) -> cache.retire());
        worlds.clear();
        recent.remove();
    }

    private static boolean isPackable(int x, int y, int z) {
        return x >= -33554432 && x <= 33554431 && z >= -33554432 && z <= 33554431
                && y >= -2048 && y <= 2047;
    }

    private static long pack(int x, int y, int z) {
        return ((long) x & 0x3FFFFFFL) << 38 | ((long) z & 0x3FFFFFFL) << 12 | (y & 0xFFFL);
    }

    private static long mix(long value) {
        value = (value ^ value >>> 30) * 0xbf58476d1ce4e5b9L;
        value = (value ^ value >>> 27) * 0x94d049bb133111ebL;
        return value ^ value >>> 31;
    }

    public static final class Cursor {
        private final ThreadLocal<LocalEntry> recent = ThreadLocal.withInitial(LocalEntry::new);
    }

    private static final class WorldCache {
        public final RegionManager manager;
        public final long ownerRevision;
        public final QueryCache owner;
        private volatile QueryGeneration generation;
        private volatile boolean retired;
        private long sequence;

        private WorldCache(RegionManager manager, long ownerRevision, QueryCache owner) {
            this.manager = manager;
            this.ownerRevision = ownerRevision;
            this.owner = owner;
            generation = fresh();
        }

        private QueryGeneration fresh() {
            return new QueryGeneration(++sequence, manager.getQueryRevision(), ProtectedRegion.structureRevision());
        }

        private synchronized void retire() {
            retired = true;
            generation = fresh();
        }

        private QueryGeneration current() {
            QueryGeneration current = generation;
            if (current.managerRevision == manager.getQueryRevision()
                    && current.structureRevision == ProtectedRegion.structureRevision()) return current;
            synchronized (this) {
                current = generation;
                if (current.managerRevision != manager.getQueryRevision()
                        || current.structureRevision != ProtectedRegion.structureRevision()) generation = current = fresh();
                return current;
            }
        }
    }

    private static final class LocalEntry {
        private WorldCache world;
        private long generation;
        private long position;
        private QueryCacheEntry entry;

        private QueryCacheEntry find(WorldCache world, QueryGeneration generation, long position, int x, int y, int z) {
            if (this.world != world || this.generation != generation.id) return null;
            if (this.position == position) return entry;
            QueryBounds.Cell cell = entry.cell;
            return cell != null && cell.contains(x, y, z) ? entry : null;
        }

        private void set(WorldCache world, QueryGeneration generation, long position, QueryCacheEntry entry) {
            this.world = world;
            this.generation = generation.id;
            this.position = position;
            this.entry = entry;
        }
    }

    private static final class RecentQueries {
        public final LocalEntry[] entries = {new LocalEntry(), new LocalEntry(), new LocalEntry(), new LocalEntry()};
        private int next;

        private QueryCacheEntry find(WorldCache world, QueryGeneration generation, long position, int x, int y, int z) {
            for (LocalEntry entry : entries) {
                QueryCacheEntry result = entry.find(world, generation, position, x, y, z);
                if (result != null) return result;
            }
            return null;
        }

        private void remember(WorldCache world, QueryGeneration generation, long position, QueryCacheEntry entry) {
            entries[next++ & 3].set(world, generation, position, entry);
        }
    }
}
