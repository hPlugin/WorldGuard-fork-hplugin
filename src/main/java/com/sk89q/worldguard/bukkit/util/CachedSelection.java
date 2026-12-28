package com.sk89q.worldguard.bukkit.util;

import com.sk89q.worldguard.bukkit.util.SelectionLines.Line;
import com.sk89q.worldguard.config.SelectionLimit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.sk89q.worldguard.bukkit.util.SelectionVisibility.isOnWall;
import static com.sk89q.worldguard.bukkit.util.SelectionVisibility.wallKey;

final class CachedSelection {
    private static final int[] NO_LINES = new int[0];
    public final SelectionShape shape;
    public final List<Line> lines;
    public final double[] visibility;
    public final int[] visibleLines;
    public final boolean manualExpansionDisabled;
    public final SelectionLimit selectionLimit;
    public double totalVisibleLength;
    double eyeX = Double.NaN;
    double eyeY;
    double eyeZ;
    double maxDistanceSquared;
    long visibleWall;
    int visibleCount;
    List<Line> wallCandidates;
    Wall[] walls;

    CachedSelection(SelectionShape shape, List<Line> lines, boolean manualExpansionDisabled,
                            SelectionLimit selectionLimit) {
        this.shape = shape;
        this.lines = List.copyOf(lines);
        this.visibility = new double[lines.size() * 2];
        this.visibleLines = new int[lines.size()];
        this.manualExpansionDisabled = manualExpansionDisabled;
        this.selectionLimit = selectionLimit;
    }

    List<Line> wallCandidates() {
        if (wallCandidates != null) return wallCandidates;
        List<Line> candidates = new ArrayList<>();
        for (Line line : lines) {
            if ((line.startX == line.endX && line.startZ != line.endZ
                    || line.startZ == line.endZ && line.startX != line.endX)
                    && !hasWallSpan(candidates, line)) candidates.add(line);
        }
        wallCandidates = candidates;
        return candidates;
    }

    static boolean hasWallSpan(List<Line> candidates, Line line) {
        for (Line candidate : candidates) {
            if (candidate.startX == line.startX && candidate.endX == line.endX
                    && candidate.startZ == line.startZ && candidate.endZ == line.endZ) return true;
        }
        return false;
    }

    int[] wallLines(long key) {
        if (walls == null) walls = collectWalls();
        for (Wall wall : walls) {
            if (wall.key == key) return wall.lines;
        }
        return NO_LINES;
    }

    Wall[] collectWalls() {
        List<Wall> result = new ArrayList<>();
        for (Line candidate : wallCandidates()) {
            boolean xAxis = candidate.startX == candidate.endX;
            long key = wallKey(xAxis, (int) (xAxis ? candidate.startX : candidate.startZ));
            if (hasWall(result, key)) continue;
            int[] indices = new int[lines.size()];
            int count = 0;
            for (int i = 0; i < lines.size(); i++) {
                if (isOnWall(lines.get(i), key)) indices[count++] = i;
            }
            result.add(new Wall(key, Arrays.copyOf(indices, count)));
        }
        return result.toArray(Wall[]::new);
    }

    static boolean hasWall(List<Wall> walls, long key) {
        for (Wall wall : walls) {
            if (wall.key == key) return true;
        }
        return false;
    }
    private static final class Wall {
        public final long key;
        public final int[] lines;

        private Wall(long key, int[] lines) {
            this.key = key;
            this.lines = lines;
        }
    }
}
