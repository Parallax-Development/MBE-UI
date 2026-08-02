package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.addon.ui.model.UiPanelModel;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public final class UiPanelExporterService {

    private final UiPanelYamlExporter yamlExporter;

    public UiPanelExporterService(UiPanelYamlExporter yamlExporter) {
        this.yamlExporter = Objects.requireNonNull(yamlExporter, "yamlExporter");
    }

    public UiPanelModel.InventoryPanelDefinition convertInventoryToPanel(String panelId, Inventory inventory) {
        Objects.requireNonNull(panelId, "panelId");
        Objects.requireNonNull(inventory, "inventory");

        int slotsCount = inventory.getSize();
        int rows = (int) Math.ceil(slotsCount / 9.0);
        if (rows < 1) rows = 1;
        if (rows > 6) rows = 6;

        Map<Integer, List<String>> layoutIndexed = new LinkedHashMap<>();
        Map<String, UiPanelModel.ItemDefinition> items = new LinkedHashMap<>();

        ItemStack[] contents = inventory.getContents();
        int maxSlots = Math.min(contents.length, rows * 9);

        for (int slot = 0; slot < maxSlots; slot++) {
            ItemStack stack = contents[slot];
            if (stack == null || stack.getType().isAir()) {
                continue;
            }

            String itemKey = "item_" + slot;
            layoutIndexed.put(slot, List.of(itemKey));

            UiPanelModel.ItemDefinition itemDef = extractItemDefinition(stack);
            items.put(itemKey, itemDef);
        }

        UiPanelModel.LayoutDefinition layout = new UiPanelModel.LayoutDefinition(layoutIndexed, List.of());

        return new UiPanelModel.InventoryPanelDefinition(
            panelId,
            panelId,
            null,
            null,
            List.of(),
            null,
            null,
            null,
            0,
            rows,
            true,
            null,
            layout,
            items
        );
    }

    public CompletableFuture<Void> exportInventoryToFileAsync(String panelId, Inventory inventory, Path targetFile) {
        UiPanelModel.InventoryPanelDefinition panel = convertInventoryToPanel(panelId, inventory);
        return yamlExporter.exportToFileAsync(panel, targetFile);
    }

    private UiPanelModel.ItemDefinition extractItemDefinition(ItemStack stack) {
        String material = stack.getType().name();
        String name = null;
        List<String> lore = List.of();
        int customModelData = 0;
        List<String> enchantments = new ArrayList<>();

        if (stack.hasItemMeta()) {
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                if (meta.hasDisplayName()) {
                    name = meta.getDisplayName().replace("§", "&");
                }
                if (meta.hasLore() && meta.getLore() != null) {
                    lore = meta.getLore().stream()
                        .map(line -> line.replace("§", "&"))
                        .toList();
                }
                if (meta.hasCustomModelData()) {
                    customModelData = meta.getCustomModelData();
                }
                if (meta.hasEnchants()) {
                    for (var entry : meta.getEnchants().entrySet()) {
                        String enchantKey = entry.getKey().getKey().getKey();
                        enchantments.add(enchantKey + ":" + entry.getValue());
                    }
                }
            }
        }

        return new UiPanelModel.ItemDefinition(
            material,
            name,
            false,
            true,
            null,
            stack.getAmount(),
            enchantments,
            null,
            null,
            customModelData,
            0,
            null,
            null,
            null,
            null,
            List.of(),
            lore,
            Map.of()
        );
    }
}
