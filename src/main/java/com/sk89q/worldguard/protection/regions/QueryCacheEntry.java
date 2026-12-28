package com.sk89q.worldguard.protection.regions;

import com.sk89q.worldedit.util.Location;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.RegionResultSet;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.RegionQuery.QueryOption;
import java.util.HashSet;
import java.util.Set;

final class QueryCacheEntry {
    private volatile ApplicableRegionSet none;
    private volatile ApplicableRegionSet sorted;
    private volatile ApplicableRegionSet parents;
    volatile QueryBounds.Cell cell;

    ApplicableRegionSet get(QueryOption option, RegionManager manager, Location location) {
        ApplicableRegionSet cached = result(option);
        if (cached != null) return cached;
        synchronized (this) {
            cached = result(option);
            if (cached != null) return cached;
            return switch (option) {
                case NONE -> none = compute(manager, location, option);
                case SORT -> sorted = none == null ? none = compute(manager, location, option)
                        : new RegionResultSet(none.getRegions(), manager.getRegion(ProtectedRegion.GLOBAL_REGION));
                case COMPUTE_PARENTS -> parents = computeParents(manager, location);
            };
        }
    }

    ApplicableRegionSet result(QueryOption option) {
        return switch (option) {
            case NONE -> none;
            case SORT -> sorted;
            case COMPUTE_PARENTS -> parents;
        };
    }

    private ApplicableRegionSet compute(RegionManager manager, Location location, QueryOption option) {
        BlockVector3 point = BlockVector3.at(location.getBlockX(), location.getBlockY(), location.getBlockZ());
        QueryBounds bounds = new QueryBounds();
        ApplicableRegionSet result = manager.getApplicableRegions(point, option, bounds);
        cell = bounds.snapshot();
        return result;
    }

    private ApplicableRegionSet computeParents(RegionManager manager, Location location) {
        if (none == null) {
            return compute(manager, location, QueryOption.COMPUTE_PARENTS);
        }
        Set<ProtectedRegion> applicable = none.getRegions();
        Set<ProtectedRegion> regions = null;
        for (ProtectedRegion region : none) {
            for (ProtectedRegion parent = region.getParent(); parent != null; parent = parent.getParent()) {
                if (applicable.contains(parent)) continue;
                if (regions == null) regions = new HashSet<>(applicable);
                regions.add(parent);
            }
        }
        if (regions == null && sorted != null) return sorted;
        return new RegionResultSet(regions == null ? applicable : regions,
                manager.getRegion(ProtectedRegion.GLOBAL_REGION));
    }
}
