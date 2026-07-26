package dev.darkblade.mbe.addon.ui.runtime;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

public record UiAddonConfig(
    boolean openOnInteract,
    boolean cancelInteractOnOpen,
    boolean useMultiblockIdAsPanelId,
    int globalUpdateTaskPeriod,
    int defaultUpdateDelay,
    Map<String, String> explicitMappings
) {
    public static UiAddonConfig load(File file) {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        boolean openOnInteract = yaml.getBoolean("interaction.open-on-interact", true);
        boolean cancelInteractOnOpen = yaml.getBoolean("interaction.cancel-interact-on-open", true);
        boolean useMultiblockIdAsPanelId = yaml.getBoolean("mapping.use-multiblock-id-as-panel-id", true);
        int globalUpdateTaskPeriod = yaml.getInt("refresh.global-update-task-period", 1);
        int defaultUpdateDelay = yaml.getInt("refresh.default-update-delay", 0);
        Map<String, String> mappings = new LinkedHashMap<>();
        ConfigurationSection sec = yaml.getConfigurationSection("mapping.explicit");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                String value = sec.getString(key);
                if (value != null && !value.isBlank()) {
                    mappings.put(key.toLowerCase(), value.toLowerCase());
                }
            }
        }
        return new UiAddonConfig(openOnInteract, cancelInteractOnOpen, useMultiblockIdAsPanelId, globalUpdateTaskPeriod, defaultUpdateDelay, Map.copyOf(mappings));
    }

    public String resolvePanelId(String multiblockId) {
        if (multiblockId == null || multiblockId.isBlank()) {
            return null;
        }
        String key = multiblockId.toLowerCase();
        String mapped = explicitMappings.get(key);
        if (mapped != null && !mapped.isBlank()) {
            return mapped;
        }
        return useMultiblockIdAsPanelId ? key : null;
    }
}
