package com.sk89q.worldguard.bukkit.listener;

import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Item;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

final class WorldQuotas {
    final List<RegionQuota> entities = new ArrayList<>();
    final List<RegionQuota> hoppers = new ArrayList<>();
    boolean localEntities;
    final AtomicInteger pending = new AtomicInteger(1);
    private final RegionManager manager;
    private long query;
    private long flags;

    WorldQuotas(RegionManager manager) {
        this.manager = manager;
        query = manager.getQueryRevision();
        flags = ProtectedRegion.flagRevision();
        if (!manager.hasFlag(Flags.MOB_LIMIT) && !manager.hasFlag(Flags.ENTITY_LIMIT)
                && !manager.hasFlag(Flags.HOPPER_LIMIT)) return;
        for (ProtectedRegion region : manager.getRegions().values()) {
            if (region.getFlag(Flags.MOB_LIMIT) == null && region.getFlag(Flags.ENTITY_LIMIT) == null
                    && region.getFlag(Flags.HOPPER_LIMIT) == null) continue;
            RegionQuota quota = new RegionQuota(region);
            if (quota.entities) {
                entities.add(quota);
                if (!ProtectedRegion.GLOBAL_REGION.equals(region.getId())) localEntities = true;
            }
            if (quota.hoppers) hoppers.add(quota);
        }
    }

    boolean current(RegionManager manager) {
        return this.manager == manager && flags == ProtectedRegion.flagRevision()
                && query == manager.getQueryRevision();
    }

    boolean reuse(WorldQuotas other) {
        if (manager != other.manager
                || !same(entities, other.entities) || !same(hoppers, other.hoppers)) return false;
        query = other.query;
        flags = other.flags;
        return true;
    }

    private boolean same(List<RegionQuota> first, List<RegionQuota> second) {
        if (first.size() != second.size()) return false;
        for (int i = 0; i < first.size(); i++) {
            if (!first.get(i).same(second.get(i))) return false;
        }
        return true;
    }

    boolean intersects(int x, int z) {
        for (RegionQuota quota : entities) if (quota.intersects(x, z)) return true;
        for (RegionQuota quota : hoppers) if (quota.intersects(x, z)) return true;
        return false;
    }

    static boolean counted(Entity entity) {
        return !(entity instanceof Player || entity instanceof Item || entity instanceof ExperienceOrb
                || entity instanceof Projectile) && entity.isPersistent();
    }

    boolean add(Entity entity, boolean enforce) {
        if (entities.isEmpty() || !counted(entity)) return true;
        return add(entity.getUniqueId(), entity instanceof Mob, RegionRules.point(entity.getLocation()), enforce);
    }

    synchronized boolean add(UUID id, boolean mob, BlockVector3 point, boolean enforce) {
        if (enforce) {
            for (RegionQuota quota : entities) {
                if (quota.contains(point) && quota.full(id, mob, pending.get() != 0)) return false;
            }
        }
        for (RegionQuota quota : entities) quota.update(id, mob, quota.contains(point));
        return true;
    }

    synchronized void remove(UUID id) {
        for (RegionQuota quota : entities) quota.update(id, false, false);
    }

    synchronized boolean place(BlockVector3 point) {
        for (RegionQuota quota : hoppers) if (quota.full(point, pending.get() != 0)) return false;
        hopper(point, true);
        return true;
    }

    synchronized void hopper(BlockVector3 point, boolean present) {
        for (RegionQuota quota : hoppers) quota.hopper(point, present);
    }

    synchronized void unload(int x, int z) {
        for (RegionQuota quota : hoppers) if (quota.intersects(x, z)) quota.unload(x, z);
    }

    void scan(Chunk chunk, boolean initial) {
        if (!hoppers.isEmpty()) {
            for (var state : chunk.getTileEntities(block -> block.getType() == Material.HOPPER, false)) {
                hopper(BlockVector3.at(state.getX(), state.getY(), state.getZ()), true);
            }
        }
        if (initial && !entities.isEmpty() && chunk.isEntitiesLoaded()) {
            for (Entity entity : chunk.getEntities()) add(entity, false);
        }
    }
}
