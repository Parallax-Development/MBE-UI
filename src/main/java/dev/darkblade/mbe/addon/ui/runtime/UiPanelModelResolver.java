package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.addon.ui.model.UiPanelModel;
import dev.darkblade.mbe.api.ui.PanelViewService;
import dev.darkblade.mbe.api.ui.runtime.PanelDefinition;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class UiPanelModelResolver {
    private static final String MODEL_KEY = "uiModel";

    private final PanelViewService panelViewService;

    public UiPanelModelResolver(PanelViewService panelViewService) {
        this.panelViewService = panelViewService;
    }

    public Optional<UiPanelModel.PanelDefinition> get(String panelId) {
        if (panelId == null) {
            return Optional.empty();
        }
        return panelViewService.getPanel(panelId.toLowerCase()).flatMap(this::extractModel);
    }

    private Optional<UiPanelModel.PanelDefinition> extractModel(PanelDefinition panel) {
        if (panel == null || panel.layout() == null) {
            return Optional.empty();
        }
        Object raw = panel.layout().properties().get(MODEL_KEY);
        if (raw instanceof UiPanelModel.PanelDefinition model) {
            return Optional.of(model);
        }
        return adaptGenericInventoryPanel(panel);
    }

    private Optional<UiPanelModel.PanelDefinition> adaptGenericInventoryPanel(PanelDefinition panel) {
        if (panel == null || panel.layout() == null) {
            return Optional.empty();
        }
        Map<String, Object> properties = panel.layout().properties();
        String title = asString(properties.get("title"), panel.id());
        int rows = asInt(properties.get("rows"), 3);
        int triggerSlot = asInt(properties.get("trigger-slot"), 22);
        String iconMaterial = asString(properties.get("icon-material"), "crafting_table");
        String iconName = asString(properties.get("icon-name"), panel.id());

        String itemKey = "trigger";
        Map<Integer, List<String>> indexed = Map.of(Math.max(0, triggerSlot), List.of(itemKey));
        UiPanelModel.LayoutDefinition layout = new UiPanelModel.LayoutDefinition(indexed, List.of());
        UiPanelModel.ItemDefinition item = new UiPanelModel.ItemDefinition(
                iconMaterial,
                iconName,
                false,
                true,
                "",
                1,
                List.of(),
                "",
                "",
                0,
                0,
                "",
                "",
                "",
                "",
                List.of(),
                List.of(),
                Map.of()
        );
        UiPanelModel.InventoryPanelDefinition model = new UiPanelModel.InventoryPanelDefinition(
                panel.id(),
                title,
                "",
                "",
                List.of(),
                new UiPanelModel.ActionDefinition(List.of(), List.of(), List.of()),
                new UiPanelModel.ActionDefinition(List.of(), List.of(), List.of()),
                new UiPanelModel.ActionDefinition(List.of(), List.of(), List.of()),
                0,
                Math.max(1, rows),
                true,
                "",
                layout,
                Map.of(itemKey, item)
        );
        return Optional.of(model);
    }

    private static String asString(Object raw, String fallback) {
        if (raw == null) {
            return fallback;
        }
        String value = String.valueOf(raw).trim();
        return value.isBlank() ? fallback : value;
    }

    private static int asInt(Object raw, int fallback) {
        if (raw instanceof Number number) {
            return number.intValue();
        }
        if (raw == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(String.valueOf(raw).trim());
        } catch (Exception ignored) {
            return fallback;
        }
    }
}
