package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.api.event.MultiblockInteractEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.entity.Player;
import dev.darkblade.mbe.api.service.interaction.InteractionType;
import dev.darkblade.mbe.api.platform.PlatformService;

import java.util.Map;
import java.util.Objects;

public final class UiMultiblockListener implements Listener {
    private final UiAddonConfig config;
    private final UiInventoryRuntime inventoryRuntime;
    private final PlatformService platformService;

    public UiMultiblockListener(UiAddonConfig config, UiInventoryRuntime inventoryRuntime, PlatformService platformService) {
        this.config = Objects.requireNonNull(config, "config");
        this.inventoryRuntime = Objects.requireNonNull(inventoryRuntime, "inventoryRuntime");
        this.platformService = Objects.requireNonNull(platformService, "platformService");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMultiblockInteract(MultiblockInteractEvent event) {
        if (!config.openOnInteract()) {
            return;
        }
        if (event.getAction() != InteractionType.RIGHT_CLICK_BLOCK) {
            return;
        }
        String multiblockId = event.getMultiblock().type().id();
        String panelId = config.resolvePanelId(multiblockId);
        if (panelId == null || panelId.isBlank()) {
            return;
        }
        if (event.getPlayer() == null) {
            return;
        }
        Player player = platformService.unwrap(event.getPlayer(), Player.class);
        if (player == null) {
            return;
        }
        boolean opened = inventoryRuntime.open(player, panelId, event.getMultiblock(), Map.of());
        if (opened && config.cancelInteractOnOpen()) {
            event.setCancelled(true);
        }
    }
}
