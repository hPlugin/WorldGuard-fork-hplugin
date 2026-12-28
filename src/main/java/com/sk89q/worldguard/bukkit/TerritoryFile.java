package com.sk89q.worldguard.bukkit;

import com.sk89q.util.yaml.YAMLProcessor;
import com.sk89q.worldguard.config.TerritoryNotificationSettings;
import org.yaml.snakeyaml.error.YAMLException;

import java.io.File;
import java.io.IOException;
import java.util.logging.Level;

final class TerritoryFile {
    static TerritoryNotificationSettings read(WorldGuardPlugin plugin) {
        File file = new File(plugin.getDataFolder(), "territoryNotifications.yml");
        plugin.createDefaultConfiguration(file, "territoryNotifications.yml");
        YAMLProcessor config = new CommentedYamlProcessor(
                file, () -> plugin.getDefaultConfigurationResource("territoryNotifications.yml"), plugin.getLogger());
        try {
            BukkitConfigValidator.validateNoDuplicateKeys(plugin, file);
            config.load();
            return TerritoryNotificationSettings.read(config, plugin.getLogger());
        } catch (IOException | YAMLException | IllegalArgumentException e) {
            plugin.getLogger().log(Level.SEVERE, "@wglog:unableLoadTerritoryNotifications@", e);
            return null;
        }
    }
}
