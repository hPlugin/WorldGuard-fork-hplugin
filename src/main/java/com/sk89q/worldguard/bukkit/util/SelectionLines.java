package com.sk89q.worldguard.bukkit.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

final class SelectionLines {
    static final int MAX_CHUNK_CUBES = 1024;
    static List<Line> linesFromEdges(Set<Edge> edges) {
        List<Line> lines = new ArrayList<>(edges.size());
        for (Edge edge : edges) {
            addLine(lines, edge.startX, edge.startY, edge.startZ,
                    edge.endX, edge.endY, edge.endZ);
        }
        return lines;
    }

    static void addCuboidEdges(Set<Edge> edges,
                                       int minX, int minY, int minZ,
                                       int maxX, int maxY, int maxZ) {
        edges.add(new Edge(minX, minY, minZ, maxX, minY, minZ));
        edges.add(new Edge(minX, minY, maxZ, maxX, minY, maxZ));
        edges.add(new Edge(minX, maxY, minZ, maxX, maxY, minZ));
        edges.add(new Edge(minX, maxY, maxZ, maxX, maxY, maxZ));
        edges.add(new Edge(minX, minY, minZ, minX, minY, maxZ));
        edges.add(new Edge(maxX, minY, minZ, maxX, minY, maxZ));
        edges.add(new Edge(minX, maxY, minZ, minX, maxY, maxZ));
        edges.add(new Edge(maxX, maxY, minZ, maxX, maxY, maxZ));
        edges.add(new Edge(minX, minY, minZ, minX, maxY, minZ));
        edges.add(new Edge(maxX, minY, minZ, maxX, maxY, minZ));
        edges.add(new Edge(minX, minY, maxZ, minX, maxY, maxZ));
        edges.add(new Edge(maxX, minY, maxZ, maxX, maxY, maxZ));
    }

    static void addLine(List<Line> lines,
                                double startX, double startY, double startZ,
                                double endX, double endY, double endZ) {
        lines.add(new Line(startX, startY, startZ, endX, endY, endZ));
    }

    static final class Line {
        final double startX;
        final double startY;
        final double startZ;
        final double endX;
        final double endY;
        final double endZ;
        final double length;

        Line(double startX, double startY, double startZ,
             double endX, double endY, double endZ) {
            this.startX = startX;
            this.startY = startY;
            this.startZ = startZ;
            this.endX = endX;
            this.endY = endY;
            this.endZ = endZ;
            double deltaX = endX - startX;
            double deltaY = endY - startY;
            double deltaZ = endZ - startZ;
            this.length = Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);
        }
    }

    static final class Edge {
        public final int startX;
        public final int startY;
        public final int startZ;
        public final int endX;
        public final int endY;
        public final int endZ;
        public final int hashCode;

        Edge(int firstX, int firstY, int firstZ, int secondX, int secondY, int secondZ) {
            boolean ordered = firstX < secondX
                    || firstX == secondX && (firstY < secondY
                    || firstY == secondY && firstZ <= secondZ);
            startX = ordered ? firstX : secondX;
            startY = ordered ? firstY : secondY;
            startZ = ordered ? firstZ : secondZ;
            endX = ordered ? secondX : firstX;
            endY = ordered ? secondY : firstY;
            endZ = ordered ? secondZ : firstZ;
            int hash = startX;
            hash = 31 * hash + startY;
            hash = 31 * hash + startZ;
            hash = 31 * hash + endX;
            hash = 31 * hash + endY;
            hashCode = 31 * hash + endZ;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Edge edge)) return false;
            return startX == edge.startX && startY == edge.startY && startZ == edge.startZ
                    && endX == edge.endX && endY == edge.endY && endZ == edge.endZ;
        }

        @Override
        public int hashCode() {
            return hashCode;
        }
    }
}
