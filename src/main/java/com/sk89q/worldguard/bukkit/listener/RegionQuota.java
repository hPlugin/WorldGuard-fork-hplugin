package com.sk89q.worldguard.bukkit.listener;

import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

final class RegionQuota {
    final ProtectedRegion region;
    final boolean entities;
    final boolean hoppers;
    private final boolean global;
    private final Integer mobLimit;
    private final Integer entityLimit;
    private final Integer hopperLimit;
    private final Map<UUID, Boolean> members = new HashMap<>();
    private final Map<Long, Set<BlockVector3>> chunks = new HashMap<>();
    private int blocks;
    private int mobs;

    RegionQuota(ProtectedRegion region) {
        this.region = region;
        global = ProtectedRegion.GLOBAL_REGION.equals(region.getId());
        mobLimit = region.getFlag(Flags.MOB_LIMIT);
        entityLimit = region.getFlag(Flags.ENTITY_LIMIT);
        hopperLimit = region.getFlag(Flags.HOPPER_LIMIT);
        entities = mobLimit != null || entityLimit != null;
        hoppers = hopperLimit != null;
    }

    boolean same(RegionQuota other) {
        return region == other.region && Objects.equals(mobLimit, other.mobLimit)
                && Objects.equals(entityLimit, other.entityLimit) && Objects.equals(hopperLimit, other.hopperLimit);
    }

    boolean intersects(int x, int z) {
        if (global) return true;
        BlockVector3 min = region.getMinimumPoint();
        BlockVector3 max = region.getMaximumPoint();
        return x >= min.x() >> 4 && x <= max.x() >> 4 && z >= min.z() >> 4 && z <= max.z() >> 4;
    }

    boolean contains(BlockVector3 point) {
        return global || region.contains(point);
    }

    boolean full(UUID id, boolean mob, boolean pending) {
        if (entityLimit == null && (!mob || mobLimit == null)) return false;
        if (members.containsKey(id)) return false;
        return pending || entityLimit != null && members.size() >= entityLimit
                || mob && mobLimit != null && mobs >= mobLimit;
    }

    void update(UUID id, boolean mob, boolean inside) {
        if (inside && (mob || entityLimit != null)) {
            if (members.putIfAbsent(id, mob) == null && mob) mobs++;
        } else if (Boolean.TRUE.equals(members.remove(id))) {
            mobs--;
        }
    }

    boolean full(BlockVector3 point, boolean pending) {
        if (!hoppers || !contains(point) || !pending && blocks < hopperLimit) return false;
        Set<BlockVector3> positions = chunks.get(chunk(point.x() >> 4, point.z() >> 4));
        return positions == null || !positions.contains(point);
    }

    void hopper(BlockVector3 point, boolean present) {
        long key = chunk(point.x() >> 4, point.z() >> 4);
        if (present) {
            if (contains(point) && chunks.computeIfAbsent(key, ignored -> new HashSet<>()).add(point)) blocks++;
        } else {
            Set<BlockVector3> positions = chunks.get(key);
            if (positions == null || !positions.remove(point)) return;
            blocks--;
            if (positions.isEmpty()) chunks.remove(key);
        }
    }

    void unload(int x, int z) {
        Set<BlockVector3> positions = chunks.remove(chunk(x, z));
        if (positions != null) blocks -= positions.size();
    }

    private long chunk(int x, int z) {
        return (long) x << 32 | z & 0xffffffffL;
    }
}
