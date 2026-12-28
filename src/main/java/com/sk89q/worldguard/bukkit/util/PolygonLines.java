package com.sk89q.worldguard.bukkit.util;

import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.Polygonal2DRegion;
import com.sk89q.worldguard.bukkit.util.SelectionLines.Edge;
import com.sk89q.worldguard.bukkit.util.SelectionLines.Line;
import com.sk89q.worldguard.protection.regions.ProtectedPolygonalRegion;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static com.sk89q.worldguard.bukkit.util.CuboidLines.chunkBoundaries;
import static com.sk89q.worldguard.bukkit.util.CuboidLines.createChunkBorderOutline;
import static com.sk89q.worldguard.bukkit.util.SelectionLines.MAX_CHUNK_CUBES;
import static com.sk89q.worldguard.bukkit.util.SelectionLines.addCuboidEdges;
import static com.sk89q.worldguard.bukkit.util.SelectionLines.addLine;
import static com.sk89q.worldguard.bukkit.util.SelectionLines.linesFromEdges;

final class PolygonLines {
    private static final int MAX_POLYGON_VERTICES = 24;
    static List<Line> createPolygonChunkOutline(
            Polygonal2DRegion polygon, ProtectedPolygonalRegion preview) {
        BlockVector3 minimum = preview.getMinimumPoint();
        BlockVector3 maximum = preview.getMaximumPoint();
        long boundingChunks = ((long) Math.floorDiv(maximum.x(), 16) - Math.floorDiv(minimum.x(), 16) + 1)
                * ((long) Math.floorDiv(maximum.z(), 16) - Math.floorDiv(minimum.z(), 16) + 1);
        if (boundingChunks > MAX_CHUNK_CUBES) {
            return createPolygonOutline(preview.getPoints(), minimum.y(), maximum.y());
        }
        Collection<BlockVector2> chunks = polygon.getChunks();
        if (chunks.size() > MAX_CHUNK_CUBES) {
            return createPolygonOutline(preview.getPoints(), minimum.y(), maximum.y());
        }
        Set<Edge> edges = new LinkedHashSet<>(Math.max(16, chunks.size() * 8));
        int minimumY = minimum.y();
        int maximumY = maximum.y() + 1;
        for (BlockVector2 chunk : chunks) {
            int minimumX = chunk.x() << 4;
            int minimumZ = chunk.z() << 4;
            addCuboidEdges(edges, minimumX, minimumY, minimumZ,
                    minimumX + 16, maximumY, minimumZ + 16);
        }
        return linesFromEdges(edges);
    }

    static List<Line> createPolygonChunkBorderOutline(
            Polygonal2DRegion polygon, ProtectedPolygonalRegion preview) {
        BlockVector3 minimum = preview.getMinimumPoint();
        BlockVector3 maximum = preview.getMaximumPoint();
        Collection<BlockVector2> chunks = polygon.getChunks();
        if (chunks.size() > MAX_CHUNK_CUBES) {
            return createChunkBorderOutline(minimum, maximum);
        }
        Set<BlockVector2> chunkSet = new HashSet<>(chunks);
        Set<Edge> edges = new LinkedHashSet<>(Math.max(16, chunks.size() * 8));
        int minimumY = minimum.y();
        int maximumY = maximum.y() + 1;
        List<Integer> yBoundaries = chunkBoundaries(
                minimumY, maximum.y(), Math.floorDiv(minimumY, 16), Math.floorDiv(maximum.y(), 16));
        for (BlockVector2 chunk : chunks) {
            int chunkX = chunk.x();
            int chunkZ = chunk.z();
            int minimumX = chunkX << 4;
            int minimumZ = chunkZ << 4;
            if (!chunkSet.contains(BlockVector2.at(chunkX - 1, chunkZ))) {
                addXWallGrid(edges, minimumX, minimumY, maximumY,
                        minimumZ, minimumZ + 16, yBoundaries);
            }
            if (!chunkSet.contains(BlockVector2.at(chunkX + 1, chunkZ))) {
                addXWallGrid(edges, minimumX + 16, minimumY, maximumY,
                        minimumZ, minimumZ + 16, yBoundaries);
            }
            if (!chunkSet.contains(BlockVector2.at(chunkX, chunkZ - 1))) {
                addZWallGrid(edges, minimumZ, minimumY, maximumY,
                        minimumX, minimumX + 16, yBoundaries);
            }
            if (!chunkSet.contains(BlockVector2.at(chunkX, chunkZ + 1))) {
                addZWallGrid(edges, minimumZ + 16, minimumY, maximumY,
                        minimumX, minimumX + 16, yBoundaries);
            }
        }
        return linesFromEdges(edges);
    }

    private static void addXWallGrid(Set<Edge> edges, int x, int minimumY, int maximumY,
                                     int minimumZ, int maximumZ, List<Integer> yBoundaries) {
        edges.add(new Edge(x, minimumY, minimumZ, x, maximumY, minimumZ));
        edges.add(new Edge(x, minimumY, maximumZ, x, maximumY, maximumZ));
        for (int y : yBoundaries) {
            edges.add(new Edge(x, y, minimumZ, x, y, maximumZ));
        }
    }

    private static void addZWallGrid(Set<Edge> edges, int z, int minimumY, int maximumY,
                                     int minimumX, int maximumX, List<Integer> yBoundaries) {
        edges.add(new Edge(minimumX, minimumY, z, minimumX, maximumY, z));
        edges.add(new Edge(maximumX, minimumY, z, maximumX, maximumY, z));
        for (int y : yBoundaries) {
            edges.add(new Edge(minimumX, y, z, maximumX, y, z));
        }
    }

    static List<Line> createPolygonOutline(
            List<BlockVector2> polygonPoints, int minimumY, int maximumY) {
        List<BlockVector2> points = sampleVertices(polygonPoints);
        if (points.size() < 2) {
            return List.of();
        }

        double maxY = maximumY + 1.0;
        List<Line> lines = new ArrayList<>(points.size() * 3);
        for (int i = 0; i < points.size(); i++) {
            BlockVector2 point = points.get(i);
            BlockVector2 next = points.get((i + 1) % points.size());
            double x = point.x() + 0.5;
            double z = point.z() + 0.5;
            double nextX = next.x() + 0.5;
            double nextZ = next.z() + 0.5;
            addLine(lines, x, minimumY, z, nextX, minimumY, nextZ);
            addLine(lines, x, maxY, z, nextX, maxY, nextZ);
            addLine(lines, x, minimumY, z, x, maxY, z);
        }
        return lines;
    }

    private static List<BlockVector2> sampleVertices(List<BlockVector2> points) {
        if (points.size() <= MAX_POLYGON_VERTICES) {
            return points;
        }
        List<BlockVector2> sampled = new ArrayList<>(MAX_POLYGON_VERTICES);
        for (int i = 0; i < MAX_POLYGON_VERTICES; i++) {
            sampled.add(points.get(i * points.size() / MAX_POLYGON_VERTICES));
        }
        return sampled;
    }
}
