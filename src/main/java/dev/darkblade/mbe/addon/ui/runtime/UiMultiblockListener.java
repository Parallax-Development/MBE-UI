package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.api.event.MultiblockInteractEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;

import java.util.Map;
import java.util.Objects;

public final class UiMultiblockListener implements Listener {
    private final UiAddonConfig config;
    private final UiInventoryRuntime inventoryRuntime;

    public UiMultiblockListener(UiAddonConfig config, UiInventoryRuntime inventoryRuntime) {
        this.config = Objects.requireNonNull(config, "config");
        this.inventoryRuntime = Objects.requireNonNull(inventoryRuntime, "inventoryRuntime");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMultiblockInteract(MultiblockInteractEvent event) {
        if (!config.openOnInteract()) {
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        String multiblockId = event.getMultiblock().type().id();
        String panelId = config.resolvePanelId(multiblockId);
        if (panelId == null || panelId.isBlank()) {
            return;
        }
        boolean opened = inventoryRuntime.open(event.getPlayer(), panelId, event.getMultiblock(), Map.of());
        if (opened && config.cancelInteractOnOpen()) {
            event.setCancelled(true);
        }
    }
}
