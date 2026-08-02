package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.addon.ui.model.UiPanelModel;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public final class UiPanelYamlExporter {

    public String dumpToYamlString(UiPanelModel.InventoryPanelDefinition panel) {
        Objects.requireNonNull(panel, "panel");
        YamlConfiguration yaml = new YamlConfiguration();

        yaml.set("type", "inventory");
        yaml.set("title", panel.title() != null ? panel.title() : panel.id());
        yaml.set("rows", panel.rows());
        yaml.set("inventory-lock", panel.inventoryLock());

        if (panel.conditions() != null && !panel.conditions().isBlank()) {
            yaml.set("conditions", panel.conditions());
        }
        if (panel.command() != null && !panel.command().isBlank()) {
            yaml.set("command", panel.command());
        }
        if (!panel.aliases().isEmpty()) {
            yaml.set("aliases", panel.aliases());
        }
        if (panel.updateDelay() > 0) {
            yaml.set("update-delay", panel.updateDelay());
        }

        UiPanelModel.LayoutDefinition layout = panel.layout();
        if (layout != null) {
            for (Map.Entry<Integer, List<String>> entry : layout.indexed().entrySet()) {
                yaml.set("layout." + entry.getKey(), entry.getValue());
            }
            if (!layout.fill().isEmpty()) {
                yaml.set("layout.fill", layout.fill());
            }
        }

        for (Map.Entry<String, UiPanelModel.ItemDefinition> entry : panel.items().entrySet()) {
            String itemKey = entry.getKey();
            UiPanelModel.ItemDefinition item = entry.getValue();
            String path = "items." + itemKey + ".";

            yaml.set(path + "material", item.material());
            if (item.name() != null && !item.name().isBlank()) {
                yaml.set(path + "name", item.name());
            }
            if (item.stack() > 1) {
                yaml.set(path + "stack", item.stack());
            }
            if (item.customModelData() > 0) {
                yaml.set(path + "custom-model-data", item.customModelData());
            }
            if (!item.lore().isEmpty()) {
                yaml.set(path + "lore", item.lore());
            }
            if (!item.enchantments().isEmpty()) {
                yaml.set(path + "enchantments", item.enchantments());
            }
        }

        return yaml.saveToString();
    }

    public CompletableFuture<Void> exportToFileAsync(UiPanelModel.InventoryPanelDefinition panel, Path targetFile) {
        Objects.requireNonNull(panel, "panel");
        Objects.requireNonNull(targetFile, "targetFile");
        return CompletableFuture.runAsync(() -> {
            try {
                if (targetFile.getParent() != null) {
                    Files.createDirectories(targetFile.getParent());
                }
                String yamlString = dumpToYamlString(panel);
                Files.writeString(targetFile, yamlString);
            } catch (IOException ex) {
                throw new RuntimeException("Error saving panel YAML file: " + targetFile, ex);
            }
        });
    }
}
