package com.sk89q.worldguard.bukkit.util;

import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.regions.Polygonal2DRegion;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.util.SelectionLines.Line;
import com.sk89q.worldguard.commands.region.ClaimRegionExpander;
import com.sk89q.worldguard.config.SelectionParticleMode;
import com.sk89q.worldguard.config.WorldConfiguration;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.ProtectedPolygonalRegion;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;

import java.util.List;

final class SelectionOutline {
    public final List<Line> lines;
    public final int originalVolume;
    public final int expandedVolume;
    public final boolean offerRemoval;
    public final ProtectedRegion originalRegion;

    private SelectionOutline(List<Line> lines, int originalVolume, int expandedVolume,
                    boolean offerRemoval, ProtectedRegion originalRegion) {
        this.lines = lines;
        this.originalVolume = originalVolume;
        this.expandedVolume = expandedVolume;
        this.offerRemoval = offerRemoval;
        this.originalRegion = originalRegion;
    }

    static SelectionOutline create(SelectionParticleMode mode, LocalPlayer player, World world, Region selection,
                                  boolean expansionDisabled) {
        WorldConfiguration configuration = WorldGuard.getInstance()
                .getPlatform().getGlobalStateManager().get(world);
        if (selection instanceof CuboidRegion) {
            ProtectedCuboidRegion original = new ProtectedCuboidRegion(
                    "selection_preview", selection.getMinimumPoint(), selection.getMaximumPoint());
            ProtectedCuboidRegion preview = original;
            int originalVolume = original.volume();
            RegionManager manager = WorldGuard.getInstance().getPlatform().getRegionContainer().get(world);
            if (manager != null && !expansionDisabled) {
                preview = ClaimRegionExpander.expand(
                        preview,
                        world.getMinimumPoint(),
                        world.getMaximumPoint(),
                        configuration.claimExpansion,
                        configuration.getMaxClaimVolume(player),
                        candidate -> manager.getApplicableRegions(candidate).isOwnerOfAll(player));
            }
            List<Line> lines = switch (mode) {
                case OUTLINE -> CuboidLines.createCuboidOutline(preview.getMinimumPoint(), preview.getMaximumPoint());
                case CHUNKS -> CuboidLines.createChunkGridOutline(preview.getMinimumPoint(), preview.getMaximumPoint());
                case CHUNK_BORDERS -> CuboidLines.createChunkBorderOutline(
                        preview.getMinimumPoint(), preview.getMaximumPoint());
            };
            return new SelectionOutline(
                    lines,
                    originalVolume, preview.volume(),
                    configuration.claimExpansionOfferMode.selection && !expansionDisabled,
                    original);
        }
        if (selection instanceof Polygonal2DRegion polygon) {
            ProtectedPolygonalRegion original = new ProtectedPolygonalRegion(
                    "selection_preview",
                    polygon.getPoints(),
                    polygon.getMinimumPoint().y(),
                    polygon.getMaximumPoint().y());
            ProtectedPolygonalRegion preview = original;
            int originalVolume = original.volume();
            RegionManager manager = WorldGuard.getInstance().getPlatform().getRegionContainer().get(world);
            if (manager != null && !expansionDisabled) {
                preview = ClaimRegionExpander.expand(
                        preview,
                        world.getMinimumPoint(),
                        world.getMaximumPoint(),
                        configuration.claimExpansion,
                        configuration.getMaxClaimVolume(player),
                        candidate -> manager.getApplicableRegions(candidate).isOwnerOfAll(player));
            }
            List<Line> lines = switch (mode) {
                case OUTLINE -> PolygonLines.createPolygonOutline(
                        preview.getPoints(),
                        preview.getMinimumPoint().y(),
                        preview.getMaximumPoint().y());
                case CHUNKS -> PolygonLines.createPolygonChunkOutline(polygon, preview);
                case CHUNK_BORDERS -> PolygonLines.createPolygonChunkBorderOutline(polygon, preview);
            };
            return new SelectionOutline(
                    lines,
                    originalVolume, preview.volume(),
                    configuration.claimExpansionOfferMode.selection && !expansionDisabled,
                    original);
        }
        return new SelectionOutline(List.of(), 0, 0, false,
                new ProtectedCuboidRegion(
                        "selection_preview", selection.getMinimumPoint(), selection.getMaximumPoint()));
    }
}
