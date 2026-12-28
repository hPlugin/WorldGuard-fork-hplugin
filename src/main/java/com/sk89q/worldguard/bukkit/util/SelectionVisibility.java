package com.sk89q.worldguard.bukkit.util;

import com.sk89q.worldguard.bukkit.util.SelectionLines.Line;

import org.bukkit.Location;

import java.util.List;

final class SelectionVisibility {
    static final long NO_WALL = Long.MIN_VALUE;
    static int updateVisibility(CachedSelection cached, Location eye,
                                        double maxDistanceSquared, long visibleWall) {
        if (cached.eyeX == eye.getX() && cached.eyeY == eye.getY() && cached.eyeZ == eye.getZ()
                && cached.maxDistanceSquared == maxDistanceSquared && cached.visibleWall == visibleWall) {
            return cached.visibleCount;
        }
        int visibleCount = 0;
        double totalVisibleLength = 0;
        int[] wallLines = visibleWall == NO_WALL ? null : cached.wallLines(visibleWall);
        int count = wallLines == null ? cached.lines.size() : wallLines.length;
        for (int index = 0; index < count; index++) {
            int i = wallLines == null ? index : wallLines[index];
            Line line = cached.lines.get(i);
            int offset = i * 2;
            if (visiblePart(line, eye, maxDistanceSquared, cached.visibility, offset)) {
                cached.visibleLines[visibleCount++] = i;
                totalVisibleLength += line.length
                        * (cached.visibility[offset + 1] - cached.visibility[offset]);
            }
        }
        cached.eyeX = eye.getX();
        cached.eyeY = eye.getY();
        cached.eyeZ = eye.getZ();
        cached.maxDistanceSquared = maxDistanceSquared;
        cached.visibleWall = visibleWall;
        cached.visibleCount = visibleCount;
        cached.totalVisibleLength = totalVisibleLength;
        return visibleCount;
    }

    static long nearestWall(List<Line> lines, Location eye) {
        long nearest = NO_WALL;
        double nearestDistanceSquared = Double.POSITIVE_INFINITY;
        for (Line line : lines) {
            boolean xWall = line.startX == line.endX && line.startZ != line.endZ;
            boolean zWall = line.startZ == line.endZ && line.startX != line.endX;
            if (!xWall && !zWall) {
                continue;
            }
            double distanceSquared = xWall
                    ? horizontalDistanceSquared(eye.getX(), eye.getZ(),
                            line.startX, line.startZ, line.endZ)
                    : horizontalDistanceSquared(eye.getZ(), eye.getX(),
                            line.startZ, line.startX, line.endX);
            if (distanceSquared < nearestDistanceSquared) {
                nearestDistanceSquared = distanceSquared;
                nearest = wallKey(xWall, (int) (xWall ? line.startX : line.startZ));
            }
        }
        return nearest;
    }

    static long wallKey(boolean xAxis, int coordinate) {
        return ((long) coordinate << 1) | (xAxis ? 1 : 0);
    }

    static boolean isOnWall(Line line, long wall) {
        double coordinate = (int) (wall >> 1);
        return (wall & 1) != 0
                ? line.startX == coordinate && line.endX == coordinate
                : line.startZ == coordinate && line.endZ == coordinate;
    }

    static double horizontalDistanceSquared(
            double perpendicular, double parallel, double plane, double start, double end) {
        double perpendicularDistance = perpendicular - plane;
        double minimum = Math.min(start, end);
        double maximum = Math.max(start, end);
        double parallelDistance = parallel < minimum ? parallel - minimum
                : parallel > maximum ? parallel - maximum : 0;
        return perpendicularDistance * perpendicularDistance + parallelDistance * parallelDistance;
    }

    static boolean visiblePart(
            Line line, Location eye, double maxDistanceSquared, double[] visibility, int offset) {
        if (line.length == 0) {
            double deltaX = eye.getX() - line.startX;
            double deltaY = eye.getY() - line.startY;
            double deltaZ = eye.getZ() - line.startZ;
            boolean visible = deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ <= maxDistanceSquared;
            visibility[offset] = visible ? 0 : Double.NaN;
            visibility[offset + 1] = 0;
            return visible;
        }

        double vectorX = line.endX - line.startX;
        double vectorY = line.endY - line.startY;
        double vectorZ = line.endZ - line.startZ;
        double fromStartX = eye.getX() - line.startX;
        double fromStartY = eye.getY() - line.startY;
        double fromStartZ = eye.getZ() - line.startZ;
        double lengthSquared = line.length * line.length;
        double projectedProgress =
                (fromStartX * vectorX + fromStartY * vectorY + fromStartZ * vectorZ) / lengthSquared;
        double closestX = line.startX + vectorX * projectedProgress;
        double closestY = line.startY + vectorY * projectedProgress;
        double closestZ = line.startZ + vectorZ * projectedProgress;
        double closestDeltaX = eye.getX() - closestX;
        double closestDeltaY = eye.getY() - closestY;
        double closestDeltaZ = eye.getZ() - closestZ;
        double closestDistanceSquared = closestDeltaX * closestDeltaX
                + closestDeltaY * closestDeltaY + closestDeltaZ * closestDeltaZ;
        if (closestDistanceSquared > maxDistanceSquared) {
            visibility[offset] = Double.NaN;
            return false;
        }

        double visibleProgress = Math.sqrt(maxDistanceSquared - closestDistanceSquared) / line.length;
        double startProgress = Math.max(0, projectedProgress - visibleProgress);
        double endProgress = Math.min(1, projectedProgress + visibleProgress);
        if (startProgress > endProgress) {
            visibility[offset] = Double.NaN;
            return false;
        }
        visibility[offset] = startProgress;
        visibility[offset + 1] = endProgress;
        return true;
    }
}
