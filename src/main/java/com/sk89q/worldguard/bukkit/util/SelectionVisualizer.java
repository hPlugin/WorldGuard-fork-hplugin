package com.sk89q.worldguard.bukkit.util;

import com.sk89q.worldedit.IncompleteRegionException;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.bukkit.BukkitMessages;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.bukkit.util.SelectionRenderer.ParticleSettings;
import com.sk89q.worldguard.config.ConfigurationManager;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class SelectionVisualizer {

    private final WorldGuardPlugin plugin;
    private final ConfigurationManager settings;
    private final ConcurrentMap<UUID, CachedSelection> activeSelections = new ConcurrentHashMap<>();
    private volatile ParticleSettings particleSettings;

    public SelectionVisualizer(WorldGuardPlugin plugin) {
        this.plugin = plugin;
        this.settings = plugin.getConfigManager();
        this.particleSettings = ParticleSettings.from(settings);
    }

    public void start() {
        plugin.getConfigManager().selectionDiscovery.start(this::discoverSelections);
        long period = Math.max(1, settings.selectionParticleUpdatePeriodTicks);
        plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(plugin, ignored -> render(), period, period);
    }

    private void discoverSelections() {
        refreshSettings();
        if (!shouldProcessSelections()) return;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (plugin.isFolia()) player.getScheduler().run(plugin, task -> discover(player), null);
            else discover(player);
        }
    }

    private void render() {
        if (!settings.showSelectionBorders) return;
        for (UUID playerId : activeSelections.keySet()) {
            Player player = Bukkit.getPlayer(playerId);
            if (player == null) activeSelections.remove(playerId);
            else if (plugin.isFolia()) player.getScheduler().run(plugin, task -> renderCached(player), null);
            else renderCached(player);
        }
    }

    private boolean shouldProcessSelections() {
        if (settings.showSelectionBorders || settings.selectionMaximumLifetimeSeconds >= 0
                || settings.selectionLimit != null && settings.selectionLimit.enabled) {
            return true;
        }
        for (org.bukkit.World world : Bukkit.getWorlds()) {
            if (settings.get(BukkitAdapter.adapt(world)).claimExpansionOfferMode.selection) {
                return true;
            }
        }
        return false;
    }

    private void discover(Player player) {
        if (!player.isOnline()) {
            activeSelections.remove(player.getUniqueId());
            return;
        }

        LocalPlayer actor = plugin.wrapPlayer(player);
        LocalSession session = WorldEdit.getInstance().getSessionManager().getIfPresent(actor);
        if (session == null) {
            activeSelections.remove(player.getUniqueId());
            return;
        }

        World selectionWorld = session.getSelectionWorld();
        if (selectionWorld == null || !selectionWorld.getName().equals(player.getWorld().getName())) {
            activeSelections.remove(player.getUniqueId());
            return;
        }

        var selector = session.getRegionSelector(selectionWorld);
        if (!selector.isDefined()) {
            activeSelections.remove(player.getUniqueId());
            return;
        }
        try {
            updateSelection(player, actor, selectionWorld, selector.getRegion());
        } catch (IncompleteRegionException ignored) {
            activeSelections.remove(player.getUniqueId());

        }
    }

    private void updateSelection(Player player, LocalPlayer actor, World selectionWorld, Region selection) {
        CachedSelection cached = activeSelections.get(player.getUniqueId());
        boolean manualExpansionDisabled = plugin.isClaimExpansionDisabled(player.getUniqueId());
        boolean newSelection = cached == null || !cached.shape.matches(selectionWorld, selection);
        if (!newSelection
                && cached.manualExpansionDisabled == manualExpansionDisabled
                && cached.selectionLimit == settings.selectionLimit) {
            return;
        }
        SelectionShape shape = newSelection ? SelectionShape.capture(selectionWorld, selection) : cached.shape;
        SelectionExpiry expiry = SelectionExpiry.capture(actor, selectionWorld);
        expiry.schedule(settings.selectionMaximumLifetimeSeconds);
        SelectionOutline outline = SelectionOutline.create(particleSettings.mode, actor, selectionWorld, selection, manualExpansionDisabled);
        SelectionLimitTracker.Decision limitDecision = plugin.getSelectionLimitTracker()
                .evaluate(actor, selectionWorld, outline.originalRegion, outline.expandedVolume);
        if (limitDecision == SelectionLimitTracker.Decision.DENY) {
            expiry.clear();
            activeSelections.remove(player.getUniqueId());
            plugin.getSelectionLimitTracker().forget(player.getUniqueId());
            plugin.getMessages().send(player, BukkitMessages.template(
                    "selectionLimitExceeded",
                    "maximum", settings.selectionLimit.maximumVolume,
                    "current", outline.originalVolume));
            return;
        }
        if (limitDecision == SelectionLimitTracker.Decision.WITHOUT_EXPANSION) {
            plugin.getMessages().send(player, BukkitMessages.template(
                    "selectionLimitExpansionSkipped",
                    "maximum", settings.selectionLimit.maximumVolume,
                    "expanded", outline.expandedVolume));
            outline = SelectionOutline.create(particleSettings.mode, actor, selectionWorld, selection, true);
        } else if (limitDecision == SelectionLimitTracker.Decision.CONFIRM
                && plugin.getSelectionLimitTracker().markPrompted(
                        actor, selectionWorld, outline.originalRegion)) {
            plugin.getMessages().send(player, BukkitMessages.template(
                    "selectionLimitConfirmationRequired",
                    "maximum", settings.selectionLimit.maximumVolume,
                    "current", outline.originalVolume));
        }
        activeSelections.put(player.getUniqueId(), new CachedSelection(
                shape, outline.lines, manualExpansionDisabled, settings.selectionLimit));
        if (newSelection && outline.offerRemoval && outline.expandedVolume != outline.originalVolume) {
            plugin.getMessages().send(player, BukkitMessages.template(
                    "claimExpansionSelection",
                    "original", outline.originalVolume,
                    "expanded", outline.expandedVolume));
        }
    }

    private void renderCached(Player player) {
        if (!player.isOnline()) {
            activeSelections.remove(player.getUniqueId());
            return;
        }
        CachedSelection cached = activeSelections.get(player.getUniqueId());
        if (cached == null || !cached.shape.worldName.equals(player.getWorld().getName())) {
            return;
        }
        SelectionRenderer.renderLines(particleSettings, player, cached);
    }

    private void refreshSettings() {
        ParticleSettings cached = particleSettings;
        if (!cached.matches(settings)) {
            ParticleSettings replacement = ParticleSettings.from(settings);
            particleSettings = replacement;
            if (cached.mode != replacement.mode) {
                activeSelections.clear();
            }
        }
    }
}
