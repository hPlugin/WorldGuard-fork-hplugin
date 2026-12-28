package com.sk89q.worldguard.bukkit.util;

import com.sk89q.worldguard.bukkit.util.SelectionLines.Line;
import com.sk89q.worldguard.config.ConfigurationManager;
import com.sk89q.worldguard.config.SelectionParticleMode;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.util.List;

import static com.sk89q.worldguard.bukkit.util.SelectionVisibility.NO_WALL;
import static com.sk89q.worldguard.bukkit.util.SelectionVisibility.nearestWall;
import static com.sk89q.worldguard.bukkit.util.SelectionVisibility.updateVisibility;

final class SelectionRenderer {
    static void renderLines(ParticleSettings particles, Player player, CachedSelection cached) {
        List<Line> lines = cached.lines;
        if (lines.isEmpty()) {
            return;
        }

        int maxParticles = particles.maxCount;
        double maxDistanceSquared = particles.maxDistanceSquared;
        Location eye = player.getEyeLocation();
        long visibleWall = particles.mode == SelectionParticleMode.CHUNK_BORDERS
                ? nearestWall(cached.wallCandidates(), eye) : NO_WALL;
        int visibleCount = updateVisibility(cached, eye, maxDistanceSquared, visibleWall);
        if (visibleCount == 0) {
            return;
        }
        if (visibleCount >= maxParticles) {
            emitLineSamples(player, particles, cached, visibleCount, maxParticles);
            return;
        }
        emitSpacedParticles(player, particles, cached, visibleCount, maxParticles);
    }

    private static void emitLineSamples(Player player, ParticleSettings particles,
                                        CachedSelection cached, int visibleCount, int maxParticles) {
        int emitted = 0;
        for (int visibleIndex = 0; visibleIndex < visibleCount && emitted < maxParticles; visibleIndex++) {
            int i = cached.visibleLines[visibleIndex];
            int offset = i * 2;
            int target = emitted * visibleCount / maxParticles;
            if (visibleIndex < target) continue;
            emitParticle(player, particles, cached.lines.get(i),
                    cached.visibility[offset], cached.visibility[offset + 1], 0.5);
            emitted++;
        }
    }

    private static void emitSpacedParticles(Player player, ParticleSettings particles,
                                            CachedSelection cached, int visibleCount,
                                            int maxParticles) {
        int extraPointBudget = Math.max(1, maxParticles - visibleCount);
        double spacing = Math.max(particles.spacing, cached.totalVisibleLength / extraPointBudget);
        int emitted = 0;

        for (int visibleIndex = 0; visibleIndex < visibleCount; visibleIndex++) {
            int lineIndex = cached.visibleLines[visibleIndex];
            int offset = lineIndex * 2;
            Line line = cached.lines.get(lineIndex);
            double visibleLength = line.length
                    * (cached.visibility[offset + 1] - cached.visibility[offset]);
            int points = 1 + (int) Math.floor(visibleLength / spacing);
            for (int i = 0; i < points && emitted < maxParticles; i++) {
                emitParticle(player, particles, line,
                        cached.visibility[offset], cached.visibility[offset + 1],
                        points == 1 ? 0.5 : (double) i / (points - 1));
                emitted++;
            }
            if (emitted >= maxParticles) {
                return;
            }
        }
    }

    private static void emitParticle(
            Player player, ParticleSettings particles, Line line,
            double startProgress, double endProgress, double lineProgress) {
        double progress = startProgress + (endProgress - startProgress) * lineProgress;
        double x = line.startX + (line.endX - line.startX) * progress;
        double y = line.startY + (line.endY - line.startY) * progress;
        double z = line.startZ + (line.endZ - line.startZ) * progress;
        player.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0, particles.data);
    }

    static final class ParticleSettings {
        public final float size;
        public final double spacing;
        public final int maxCount;
        public final double viewDistance;
        public final double maxDistanceSquared;
        public final int red;
        public final int green;
        public final int blue;
        public final SelectionParticleMode mode;
        public final Particle.DustOptions data;

        private ParticleSettings(float size, double spacing, int maxCount, double viewDistance,
                                 int red, int green, int blue, SelectionParticleMode mode) {
            this.size = size;
            this.spacing = spacing;
            this.maxCount = maxCount;
            this.viewDistance = viewDistance;
            this.maxDistanceSquared = viewDistance * viewDistance;
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.mode = mode;
            this.data = new Particle.DustOptions(Color.fromRGB(red, green, blue), size);
        }

        static ParticleSettings from(ConfigurationManager settings) {
            return new ParticleSettings(
                    settings.selectionParticleSize,
                    settings.selectionParticleSpacing,
                    settings.selectionParticleMaxCount,
                    settings.selectionParticleViewDistance,
                    settings.selectionParticleRed,
                    settings.selectionParticleGreen,
                    settings.selectionParticleBlue,
                    settings.selectionParticleMode);
        }

        boolean matches(ConfigurationManager settings) {
            return Float.compare(size, settings.selectionParticleSize) == 0
                    && Double.compare(spacing, settings.selectionParticleSpacing) == 0
                    && maxCount == settings.selectionParticleMaxCount
                    && Double.compare(viewDistance, settings.selectionParticleViewDistance) == 0
                    && red == settings.selectionParticleRed
                    && green == settings.selectionParticleGreen
                    && blue == settings.selectionParticleBlue
                    && mode == settings.selectionParticleMode;
        }
    }
}
