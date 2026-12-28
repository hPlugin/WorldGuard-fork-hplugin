package com.sk89q.worldguard.bukkit.util;

import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.Polygonal2DRegion;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.world.World;

import java.util.List;

final class SelectionShape {
    public final String worldName;
    public final BlockVector3 minimum;
    public final BlockVector3 maximum;
    public final List<BlockVector2> polygonPoints;

    private SelectionShape(String worldName, BlockVector3 minimum, BlockVector3 maximum,
                           List<BlockVector2> polygonPoints) {
        this.worldName = worldName;
        this.minimum = minimum;
        this.maximum = maximum;
        this.polygonPoints = polygonPoints;
    }

    static SelectionShape capture(World world, Region region) {
        List<BlockVector2> points = region instanceof Polygonal2DRegion polygon
                ? List.copyOf(polygon.getPoints()) : List.of();
        return new SelectionShape(
                world.getName(), region.getMinimumPoint(), region.getMaximumPoint(), points);
    }

    boolean matches(World world, Region region) {
        return worldName.equals(world.getName())
                && minimum.equals(region.getMinimumPoint())
                && maximum.equals(region.getMaximumPoint())
                && (region instanceof Polygonal2DRegion polygon
                ? polygonPoints.equals(polygon.getPoints()) : polygonPoints.isEmpty());
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SelectionShape shape)) {
            return false;
        }
        return worldName.equals(shape.worldName)
                && minimum.equals(shape.minimum)
                && maximum.equals(shape.maximum)
                && polygonPoints.equals(shape.polygonPoints);
    }

    @Override
    public int hashCode() {
        int result = worldName.hashCode();
        result = 31 * result + minimum.hashCode();
        result = 31 * result + maximum.hashCode();
        return 31 * result + polygonPoints.hashCode();
    }
}
