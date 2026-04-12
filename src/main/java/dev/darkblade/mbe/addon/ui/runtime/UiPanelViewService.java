package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.api.ui.PanelViewService;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Objects;

public final class UiPanelViewService implements PanelViewService {
    private final UiPanelRegistry registry;
    private final UiInventoryRuntime inventoryRuntime;

    public UiPanelViewService(UiPanelRegistry registry, UiInventoryRuntime inventoryRuntime) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.inventoryRuntime = Objects.requireNonNull(inventoryRuntime, "inventoryRuntime");
    }

    @Override
    public boolean panelExists(String panelId) {
        return registry.get(panelId).isPresent();
    }

    @Override
    public void openPanel(Player player, String panelId) {
        if (player == null || panelId == null || panelId.isBlank()) {
            return;
        }
        inventoryRuntime.open(player, panelId, null, Map.of());
    }
}
