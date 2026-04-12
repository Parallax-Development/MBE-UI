package dev.darkblade.mbe.addon.ui.runtime;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public record UiGlobalBindingsConfig(Map<String, BindingRule> bindings) {
    public static UiGlobalBindingsConfig empty() {
        return new UiGlobalBindingsConfig(Map.of());
    }

    public static UiGlobalBindingsConfig load(File file) throws IOException, InvalidConfigurationException {
        if (file == null || !file.exists()) {
            return empty();
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(file);
        ConfigurationSection root = yaml.getConfigurationSection("bindings");
        if (root == null) {
            return empty();
        }
        Map<String, BindingRule> out = new LinkedHashMap<>();
        for (String multiblockId : root.getKeys(false)) {
            ConfigurationSection sec = root.getConfigurationSection(multiblockId);
            if (sec == null) {
                continue;
            }
            Object rawAuto = sec.get("auto-link");
            if (rawAuto != null && !(rawAuto instanceof Boolean)) {
                continue;
            }
            boolean autoLink = sec.getBoolean("auto-link", false);
            String panelId = coalesce(sec.getString("panel-id"), sec.getString("panel"));
            String trigger = normalizeTrigger(sec.getString("trigger", "click"));
            if (autoLink && (panelId == null || panelId.isBlank())) {
                continue;
            }
            if (!"click".equalsIgnoreCase(trigger)) {
                continue;
            }
            out.put(multiblockId.toLowerCase(Locale.ROOT), new BindingRule(autoLink, panelId == null ? "" : panelId.trim().toLowerCase(Locale.ROOT), trigger.toLowerCase(Locale.ROOT)));
        }
        return new UiGlobalBindingsConfig(Map.copyOf(out));
    }

    public Optional<BindingRule> ruleFor(String multiblockId) {
        if (multiblockId == null || multiblockId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(bindings.get(multiblockId.toLowerCase(Locale.ROOT)));
    }

    private static String normalizeTrigger(String value) {
        if (value == null || value.isBlank()) {
            return "click";
        }
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private static String coalesce(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return second;
    }

    public record BindingRule(boolean autoLink, String panelId, String triggerType) {
    }
}
