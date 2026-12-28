package com.sk89q.worldguard.bukkit;

import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.domains.Association;
import com.sk89q.worldguard.protection.association.Associables;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.List;

final class PortalPlatform {
    private static final List<StateFlag> PROTECTION = List.of(
            Flags.BUILD, Flags.BLOCK_BREAK, Flags.BLOCK_PLACE, Flags.PVP, Flags.MOB_SPAWNING,
            Flags.CREEPER_EXPLOSION, Flags.OTHER_EXPLOSION, Flags.TNT, Flags.WITHER_DAMAGE,
            Flags.ENDERDRAGON_BLOCK_DAMAGE, Flags.PISTONS, Flags.FIRE_SPREAD, Flags.LAVA_FLOW, Flags.WATER_FLOW);

    static String id(World world) {
        return "wg_portal_" + world.getUID();
    }

    static Location saved(World world, RegionManager manager) {
        ProtectedRegion region = manager.getRegion(id(world));
        if (!isPlatform(region)) return null;
        BlockVector3 min = region.getMinimumPoint();
        return new Location(world, min.x() + 2.5, min.y() + 2, min.z() + 2.5);
    }

    private static boolean isPlatform(ProtectedRegion region) {
        if (!(region instanceof ProtectedCuboidRegion) || region.hasMembersOrOwners()) return false;
        if (region.getParent() != null || region.getFlag(Flags.BUILD) != StateFlag.State.DENY) return false;
        return region.getMinimumPoint().add(4, 4, 4).equals(region.getMaximumPoint());
    }

    static boolean prepare(Location exit, RegionManager manager, boolean repair) {
        World world = exit.getWorld();
        BlockVector3 center = BlockVector3.at(exit.getBlockX(), exit.getBlockY(), exit.getBlockZ());
        if (!validAnchor(world, center)) return false;
        String id = id(world);
        ProtectedRegion previous = manager.getRegion(id);
        BlockVector3 min = center.subtract(2, 2, 2);
        if (!canUse(previous, min, repair)) return false;
        if (!clearArea(world, center, repair)) return false;
        ProtectedCuboidRegion area = new ProtectedCuboidRegion(id, min, center.add(2, 2, 2));
        if (!available(manager, area, previous)) return false;
        protect(repair ? previous : area);
        if (!repair) manager.addRegion(area);
        return buildFloor(world, center);
    }

    private static boolean validAnchor(World world, BlockVector3 center) {
        return insideChunk(center.x(), center.z())
                && center.y() >= world.getMinHeight() + 2
                && PortalLanding.validHeight(world, center.y())
                && PortalLanding.safeFloor(world.getBlockAt(center.x(), center.y() - 2, center.z()));
    }

    private static boolean canUse(ProtectedRegion previous, BlockVector3 min, boolean repair) {
        if (previous == null) return !repair;
        if (!isPlatform(previous)) return false;
        return !repair || previous.getMinimumPoint().equals(min);
    }

    private static boolean clearArea(World world, BlockVector3 center, boolean repair) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean platform = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
                if (!clear(world, center.x() + dx, center.y(), center.z() + dz, platform, repair)) return false;
            }
        }
        return true;
    }

    private static boolean available(RegionManager manager, ProtectedCuboidRegion area, ProtectedRegion previous) {
        var regions = manager.getApplicableRegions(area);
        if (regions.isVirtual()) return false;
        if (!regions.testState(Associables.constant(Association.NON_MEMBER), Flags.ENTRY)) return false;
        for (ProtectedRegion other : regions) {
            if (other != previous) return false;
        }
        return true;
    }

    private static boolean buildFloor(World world, BlockVector3 center) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Block floor = world.getBlockAt(center.x() + dx, center.y() - 1, center.z() + dz);
                if (floor.isEmpty()) floor.setType(Material.OBSIDIAN, false);
                if (floor.getType() != Material.OBSIDIAN) return false;
            }
        }
        return true;
    }

    private static void protect(ProtectedRegion region) {
        for (StateFlag flag : PROTECTION) {
            if (region.getFlag(flag) != StateFlag.State.DENY) region.setFlag(flag, StateFlag.State.DENY);
        }
    }

    static boolean insideChunk(int x, int z) {
        return (x & 15) >= 2 && (x & 15) <= 13 && (z & 15) >= 2 && (z & 15) <= 13;
    }

    private static boolean clear(World world, int x, int y, int z, boolean platform, boolean repair) {
        if (!world.getWorldBorder().isInside(new Location(world, x + 0.5, y, z + 0.5))) return false;
        Block base = world.getBlockAt(x, y - 2, z);
        if (!base.isEmpty() && !PortalLanding.safeFloor(base)) return false;
        if (!validFloor(world.getBlockAt(x, y - 1, z), platform, repair)) return false;
        for (int dy = 0; dy <= 2; dy++) {
            if (!world.getBlockAt(x, y + dy, z).isEmpty()) return false;
        }
        return true;
    }

    private static boolean validFloor(Block floor, boolean platform, boolean repair) {
        if (floor.isEmpty()) return true;
        if (!platform) return PortalLanding.safeFloor(floor);
        return repair && floor.getType() == Material.OBSIDIAN;
    }
}
