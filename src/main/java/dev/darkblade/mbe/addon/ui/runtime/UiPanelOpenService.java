package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.api.ui.runtime.PanelOpenService;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Objects;

public final class UiPanelOpenService implements PanelOpenService {
    private final UiInventoryRuntime inventoryRuntime;

    public UiPanelOpenService(UiInventoryRuntime inventoryRuntime) {
        this.inventoryRuntime = Objects.requireNonNull(inventoryRuntime, "inventoryRuntime");
    }

    @Override
    public boolean openPanel(Player player, String panelId) {
        return inventoryRuntime.open(player, panelId, null, Map.of());
    }
}
