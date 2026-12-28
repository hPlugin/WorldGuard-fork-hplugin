package com.sk89q.worldguard.bukkit.util;

import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.bukkit.util.SelectionLines.Edge;
import com.sk89q.worldguard.bukkit.util.SelectionLines.Line;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static com.sk89q.worldguard.bukkit.util.SelectionLines.MAX_CHUNK_CUBES;
import static com.sk89q.worldguard.bukkit.util.SelectionLines.addLine;
import static com.sk89q.worldguard.bukkit.util.SelectionLines.linesFromEdges;

final class CuboidLines {
    static List<Line> createCuboidOutline(BlockVector3 minimum, BlockVector3 maximum) {
        double minX = minimum.x();
        double minY = minimum.y();
        double minZ = minimum.z();
        double maxX = maximum.x() + 1.0;
        double maxY = maximum.y() + 1.0;
        double maxZ = maximum.z() + 1.0;
        List<Line> lines = new ArrayList<>(12);

        addLine(lines, minX, minY, minZ, maxX, minY, minZ);
        addLine(lines, minX, minY, maxZ, maxX, minY, maxZ);
        addLine(lines, minX, maxY, minZ, maxX, maxY, minZ);
        addLine(lines, minX, maxY, maxZ, maxX, maxY, maxZ);

        addLine(lines, minX, minY, minZ, minX, minY, maxZ);
        addLine(lines, maxX, minY, minZ, maxX, minY, maxZ);
        addLine(lines, minX, maxY, minZ, minX, maxY, maxZ);
        addLine(lines, maxX, maxY, minZ, maxX, maxY, maxZ);

        addLine(lines, minX, minY, minZ, minX, maxY, minZ);
        addLine(lines, maxX, minY, minZ, maxX, maxY, minZ);
        addLine(lines, minX, minY, maxZ, minX, maxY, maxZ);
        addLine(lines, maxX, minY, maxZ, maxX, maxY, maxZ);
        return lines;
    }

    static List<Line> createChunkGridOutline(BlockVector3 minimum, BlockVector3 maximum) {
        int minimumChunkX = Math.floorDiv(minimum.x(), 16);
        int maximumChunkX = Math.floorDiv(maximum.x(), 16);
        int minimumChunkZ = Math.floorDiv(minimum.z(), 16);
        int maximumChunkZ = Math.floorDiv(maximum.z(), 16);
        long chunkCount = ((long) maximumChunkX - minimumChunkX + 1)
                * ((long) maximumChunkZ - minimumChunkZ + 1);
        if (chunkCount > MAX_CHUNK_CUBES) {
            return createCuboidOutline(minimum, maximum);
        }

        List<Integer> xBoundaries = chunkBoundaries(minimum.x(), maximum.x(), minimumChunkX, maximumChunkX);
        List<Integer> zBoundaries = chunkBoundaries(minimum.z(), maximum.z(), minimumChunkZ, maximumChunkZ);
        double minimumY = minimum.y();
        double maximumY = maximum.y() + 1.0;
        double minimumX = minimum.x();
        double maximumX = maximum.x() + 1.0;
        double minimumZ = minimum.z();
        double maximumZ = maximum.z() + 1.0;
        List<Line> lines = new ArrayList<>(
                xBoundaries.size() * zBoundaries.size()
                        + (xBoundaries.size() + zBoundaries.size()) * 2);

        for (int z : zBoundaries) {
            addLine(lines, minimumX, minimumY, z, maximumX, minimumY, z);
            addLine(lines, minimumX, maximumY, z, maximumX, maximumY, z);
        }
        for (int x : xBoundaries) {
            addLine(lines, x, minimumY, minimumZ, x, minimumY, maximumZ);
            addLine(lines, x, maximumY, minimumZ, x, maximumY, maximumZ);
            for (int z : zBoundaries) {
                addLine(lines, x, minimumY, z, x, maximumY, z);
            }
        }
        return lines;
    }

    static List<Integer> chunkBoundaries(
            int minimum, int maximum, int minimumChunk, int maximumChunk) {
        List<Integer> boundaries = new ArrayList<>(maximumChunk - minimumChunk + 2);
        boundaries.add(minimum);
        for (int chunk = minimumChunk + 1; chunk <= maximumChunk; chunk++) {
            boundaries.add(chunk << 4);
        }
        int end = maximum + 1;
        if (boundaries.get(boundaries.size() - 1) != end) {
            boundaries.add(end);
        }
        return boundaries;
    }

    static List<Line> createChunkBorderOutline(BlockVector3 minimum, BlockVector3 maximum) {
        int minimumChunkX = Math.floorDiv(minimum.x(), 16);
        int maximumChunkX = Math.floorDiv(maximum.x(), 16);
        int minimumChunkZ = Math.floorDiv(minimum.z(), 16);
        int maximumChunkZ = Math.floorDiv(maximum.z(), 16);
        long chunkCount = ((long) maximumChunkX - minimumChunkX + 1)
                * ((long) maximumChunkZ - minimumChunkZ + 1);
        if (chunkCount > MAX_CHUNK_CUBES) {
            return createCuboidOutline(
                    BlockVector3.at(minimumChunkX << 4, minimum.y(), minimumChunkZ << 4),
                    BlockVector3.at(((maximumChunkX + 1) << 4) - 1, maximum.y(),
                            ((maximumChunkZ + 1) << 4) - 1));
        }

        int minimumX = minimumChunkX << 4;
        int maximumX = (maximumChunkX + 1) << 4;
        int minimumZ = minimumChunkZ << 4;
        int maximumZ = (maximumChunkZ + 1) << 4;
        int minimumY = minimum.y();
        int maximumY = maximum.y() + 1;
        List<Integer> yBoundaries = chunkBoundaries(
                minimumY, maximum.y(), Math.floorDiv(minimumY, 16), Math.floorDiv(maximum.y(), 16));
        Set<Edge> edges = new LinkedHashSet<>(
                Math.max(16, 2 * (maximumChunkX - minimumChunkX + maximumChunkZ - minimumChunkZ + 4)
                        + yBoundaries.size() * 4));

        for (int y : yBoundaries) {
            edges.add(new Edge(minimumX, y, minimumZ, maximumX, y, minimumZ));
            edges.add(new Edge(minimumX, y, maximumZ, maximumX, y, maximumZ));
            edges.add(new Edge(minimumX, y, minimumZ, minimumX, y, maximumZ));
            edges.add(new Edge(maximumX, y, minimumZ, maximumX, y, maximumZ));
        }
        for (int chunkX = minimumChunkX; chunkX <= maximumChunkX + 1; chunkX++) {
            int x = chunkX << 4;
            edges.add(new Edge(x, minimumY, minimumZ, x, maximumY, minimumZ));
            edges.add(new Edge(x, minimumY, maximumZ, x, maximumY, maximumZ));
        }
        for (int chunkZ = minimumChunkZ; chunkZ <= maximumChunkZ + 1; chunkZ++) {
            int z = chunkZ << 4;
            edges.add(new Edge(minimumX, minimumY, z, minimumX, maximumY, z));
            edges.add(new Edge(maximumX, minimumY, z, maximumX, maximumY, z));
        }
        return linesFromEdges(edges);
    }
}
