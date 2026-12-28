package com.sk89q.worldguard.bukkit;

import com.sk89q.util.yaml.YAMLProcessor;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.extension.platform.Capability;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldguard.config.TickInterval;
import com.sk89q.worldguard.config.YamlConfigurationManager;

import org.bukkit.Bukkit;

import java.io.File;
import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;

public class BukkitConfigurationManager extends YamlConfigurationManager {

    public final GlobalTimer selectionDiscovery;
    public final GlobalTimer limitChecks;
    private final WorldGuardPlugin plugin;
    private final ConcurrentMap<String, BukkitWorldConfiguration> worlds = new ConcurrentHashMap<>();
    private final AtomicLong revision = new AtomicLong();
    private volatile boolean hasBlacklists;
    private volatile DenyMessages denyMessages = new DenyMessages(DenyMessages.DEFAULT_MILLIS);
    volatile SpawnPortals spawnPortals = SpawnPortals.disabled();

    public BukkitConfigurationManager(WorldGuardPlugin plugin) {
        super();
        this.plugin = plugin;
        selectionDiscovery = new GlobalTimer(plugin, TickInterval.SELECTION.fallback);
        limitChecks = new GlobalTimer(plugin, TickInterval.LIMITS.fallback);
    }

    public Collection<BukkitWorldConfiguration> getWorldConfigs() {
        return worlds.values();
    }

    @Override
    public void load() {
        if (!plugin.isLocaleSelected()) {
            super.load();
            return;
        }
        plugin.getSelectionLimitTracker().clear();
        plugin.getLocaleManager().invalidateConfigValues();
        plugin.getLogs().load();
        BukkitConfigValidator.validateNoDuplicateKeys(
                plugin, new File(plugin.getDataFolder(), "config.yml"));
        BukkitConfigValidator.validatePrefix(plugin);
        plugin.getMessages().load();
        plugin.getRegionDefaults().load();
        if (plugin.getExplosions() != null) plugin.getExplosions().load();
        super.load();
    }

    @Override
    public File getDataFolder() {
        return plugin.getDataFolder();
    }

    @Override
    public void copyDefaults() {
        if (!plugin.isLocaleSelected()) return;

        plugin.createDefaultConfiguration(new File(plugin.getDataFolder(), "config.yml"), "config.yml");
    }

    @Override
    protected YAMLProcessor createYamlProcessor(File file) {
        return new CommentedYamlProcessor(
                file,
                () -> plugin.getDefaultConfigurationResource("config.yml"),
                plugin.getLogger());
    }

    @Override
    public void unload() {
        worlds.clear();
        hasBlacklists = false;
        revision.incrementAndGet();
    }

    @Override
    public void postLoad() {
        if (!plugin.isLocaleSelected()) return;
        denyMessages = DenyMessages.load(getConfig(), plugin.getLogger());
        spawnPortals = SpawnPortals.load(getConfig(), plugin.getLogger());

        for (World world : WorldEdit.getInstance().getPlatformManager().queryCapability(Capability.GAME_HOOKS).getWorlds()) {
            get(world);
        }
        plugin.getTerritoryNotifications().load();
        selectionDiscovery.configure(TickInterval.SELECTION.read(getConfig(), plugin.getLogger()));
        limitChecks.configure(TickInterval.LIMITS.read(getConfig(), plugin.getLogger()));
    }

    @Override
    public BukkitWorldConfiguration get(World world) {
        String worldName = world.getName();
        return get(worldName);
    }

    public BukkitWorldConfiguration get(String worldName) {
        BukkitWorldConfiguration configuration = worlds.computeIfAbsent(worldName,
                name -> new BukkitWorldConfiguration(plugin, name, this.getConfig()));
        if (!hasBlacklists && configuration.getBlacklist() != null) {
            hasBlacklists = true;
        }
        return configuration;
    }

    public BukkitWorldConfiguration get(org.bukkit.World world) {
        return get(world.getName());
    }

    @Override
    public long getRevision() {
        return revision.get();
    }

    public void sendDenial(BukkitPlayer actor, String action, String template) {
        DenyMessages current = denyMessages;
        var player = actor.getPlayer();
        if (template.startsWith("@wg:") && MessageRenderer.MESSAGE_TOKEN.matcher(template).matches()) {
            actor.print(template);
            return;
        }
        if (!current.allow(player, template)) return;
        if (Bukkit.isPrimaryThread()) {
            current.send(plugin.getMessages(), actor, action, template);
            return;
        }
        player.getScheduler().run(plugin, task -> {
            if (current == denyMessages) current.send(plugin.getMessages(), actor, action, template);
        }, null);
    }

    public boolean hasBlacklists() {
        return hasBlacklists;
    }

}
