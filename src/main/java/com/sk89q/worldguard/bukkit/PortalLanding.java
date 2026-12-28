package com.sk89q.worldguard.bukkit;

import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.SpawnPortals.Route;
import com.sk89q.worldguard.domains.Association;
import com.sk89q.worldguard.protection.association.Associables;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.managers.RegionManager;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockSupport;

import java.util.Set;

final class PortalLanding {
    private final World world;
    private final RegionManager manager;
    private final Location candidate;
    private final int spawnX;
    private final int spawnY;
    private final int spawnZ;
    private final int minY;
    private final int maxY;
    private final int radiusSquared;

    private PortalLanding(Location spawn, RegionManager manager, int radius) {
        this.world = spawn.getWorld();
        this.manager = manager;
        candidate = spawn.clone();
        spawnX = spawn.getBlockX();
        spawnY = spawn.getBlockY();
        spawnZ = spawn.getBlockZ();
        minY = world.getMinHeight() + 2;
        maxY = maximumHeight(world);
        radiusSquared = radius * radius;
    }

    static RegionManager manager(World world) {
        return ((BukkitRegionContainer) WorldGuard.getInstance().getPlatform().getRegionContainer()).get(world);
    }

    static boolean accessible(Location exit, Route route) {
        RegionManager manager = manager(exit.getWorld());
        return manager != null && accessible(manager, exit.getBlockX(), exit.getBlockY(), exit.getBlockZ(), route.allowedRegions());
    }

    static boolean accessible(RegionManager manager, int x, int y, int z, Set<String> allowedRegions) {
        for (int dy = -1; dy <= 1; dy++) {
            var regions = manager.getApplicableRegions(BlockVector3.at(x, y + dy, z));
            if (regions.isVirtual() || !regions.testState(Associables.constant(Association.NON_MEMBER), Flags.ENTRY)) {
                return false;
            }
            for (var region : regions) {
                if (region.hasMembersOrOwners() && !allowedRegions.contains(region.getId())) return false;
            }
        }
        return true;
    }

    static boolean validHeight(World world, int y) {
        return y > world.getMinHeight() && y <= maximumHeight(world);
    }

    private static int maximumHeight(World world) {
        int ceiling = Math.min(world.getMaxHeight(), world.getMinHeight() + world.getLogicalHeight());
        if (world.getEnvironment() == World.Environment.NETHER) ceiling = Math.min(ceiling, 127);
        return ceiling - 3;
    }

    static boolean manual(Location exit, RegionManager manager, Route route) {
        World world = exit.getWorld();
        int x = exit.getBlockX();
        int y = exit.getBlockY();
        int z = exit.getBlockZ();
        return validHeight(world, y) && world.getWorldBorder().isInside(exit)
                && safeFloor(world.getBlockAt(x, y - 1, z))
                && world.getBlockAt(x, y, z).isEmpty()
                && world.getBlockAt(x, y + 1, z).isEmpty()
                && accessible(manager, x, y, z, route.allowedRegions());
    }

    static Location findExit(Location spawn, int cx, int cz, RegionManager manager, Route route) {
        PortalLanding search = new PortalLanding(spawn, manager, route.searchRadius());
        return search.searchChunk(cx << 4, cz << 4);
    }

    private Location searchChunk(int originX, int originZ) {
        int startX = Math.clamp(spawnX, originX + 2, originX + 13);
        int startZ = Math.clamp(spawnZ, originZ + 2, originZ + 13);
        for (int ring = 0; ring < 12; ring++) {
            int left = Math.max(originX + 2, startX - ring);
            int right = Math.min(originX + 13, startX + ring);
            for (int x = left; x <= right; x++) {
                boolean side = Math.abs(x - startX) == ring;
                if (searchRow(x, startZ, originZ, ring, side)) return candidate;
            }
        }
        return null;
    }

    private boolean searchRow(int x, int centerZ, int originZ, int ring, boolean side) {
        int first = centerZ - ring;
        int last = centerZ + ring;
        if (!side) {
            if (first >= originZ + 2 && searchColumn(x, first)) return true;
            return last <= originZ + 13 && searchColumn(x, last);
        }
        int end = Math.min(last, originZ + 13);
        for (int z = Math.max(first, originZ + 2); z <= end; z++) {
            if (searchColumn(x, z)) return true;
        }
        return false;
    }

    private boolean searchColumn(int x, int z) {
        long dx = (long) x - spawnX;
        long dz = (long) z - spawnZ;
        if (dx * dx + dz * dz > radiusSquared) return false;
        candidate.setX(x + 0.5);
        candidate.setZ(z + 0.5);
        if (!world.getWorldBorder().isInside(candidate)) return false;
        int top = maxY;
        if (world.getEnvironment() == World.Environment.THE_END) {
            int surface = world.getHighestBlockYAt(x, z, HeightMap.WORLD_SURFACE);
            top = Math.min(maxY, surface + 2);
        }
        if (top < minY) return false;
        return searchHeights(x, z, top);
    }

    private boolean searchHeights(int x, int z, int top) {
        int center = Math.clamp(spawnY, minY, top);
        if (tryExit(x, center, z)) return true;
        int range = Math.max(top - center, center - minY);
        for (int offset = 1; offset <= range; offset++) {
            if (center + offset <= top && tryExit(x, center + offset, z)) return true;
            if (center - offset >= minY && tryExit(x, center - offset, z)) return true;
        }
        return false;
    }

    private boolean tryExit(int x, int y, int z) {
        if (!world.getBlockAt(x, y - 1, z).isEmpty()) return false;
        if (!safeFloor(world.getBlockAt(x, y - 2, z))) return false;
        if (!manager.getApplicableRegions(BlockVector3.at(x, y, z)).getRegions().isEmpty()) return false;
        candidate.setY(y);
        return PortalPlatform.prepare(candidate, manager, false);
    }

    static boolean safeFloor(Block block) {
        if (block.isEmpty() || block.isLiquid()) return false;
        Material type = block.getType();
        return switch (type) {
            case MAGMA_BLOCK, BEDROCK, CACTUS, CAMPFIRE, SOUL_CAMPFIRE, POWDER_SNOW, POINTED_DRIPSTONE,
                    SWEET_BERRY_BUSH, WITHER_ROSE, FIRE, SOUL_FIRE, LAVA, WATER, END_PORTAL, NETHER_PORTAL,
                    END_GATEWAY, END_PORTAL_FRAME, TNT -> false;
            default -> !type.hasGravity() && block.getBlockData().isFaceSturdy(BlockFace.UP, BlockSupport.FULL);
        };
    }
}
