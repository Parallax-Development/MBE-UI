package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.api.event.MultiblockInteractEvent;
import org.bukkit.entity.Player;
import dev.darkblade.mbe.api.service.interaction.InteractionType;
import dev.darkblade.mbe.api.platform.PlatformService;
import dev.darkblade.mbe.api.event.EventBusService;
import dev.darkblade.mbe.api.ui.PanelMappingRegistry;
import dev.darkblade.mbe.api.logging.EngineLogger;
import dev.darkblade.mbe.api.logging.LogLevel;

import java.util.Map;
import java.util.Objects;

public final class UiMultiblockListener {
    private final UiAddonConfig config;
    private final UiInventoryRuntime inventoryRuntime;
    private final PlatformService platformService;
    private final PanelMappingRegistry mappingRegistry;
    private final EngineLogger log;

    public UiMultiblockListener(EventBusService eventBus, UiAddonConfig config, UiInventoryRuntime inventoryRuntime, PlatformService platformService, PanelMappingRegistry mappingRegistry, EngineLogger log) {
        this.config = Objects.requireNonNull(config, "config");
        this.inventoryRuntime = Objects.requireNonNull(inventoryRuntime, "inventoryRuntime");
        this.platformService = Objects.requireNonNull(platformService, "platformService");
        this.mappingRegistry = Objects.requireNonNull(mappingRegistry, "mappingRegistry");
        this.log = Objects.requireNonNull(log, "log");
        eventBus.subscribe(MultiblockInteractEvent.class, this::onMultiblockInteract);
    }

    public void onMultiblockInteract(MultiblockInteractEvent event) {
        log.log(LogLevel.TRACE, "[MBE-UI DEBUG] onMultiblockInteract triggered!", null);
        if (!config.openOnInteract()) {
            log.log(LogLevel.TRACE, "[MBE-UI DEBUG] config.openOnInteract is false", null);
            return;
        }
        if (event.getAction() != InteractionType.RIGHT_CLICK_BLOCK) {
            log.log(LogLevel.TRACE, "[MBE-UI DEBUG] action is not RIGHT_CLICK_BLOCK, it is " + event.getAction(), null);
            return;
        }
        String multiblockId = event.getMultiblock().type().id().toString();
        log.log(LogLevel.TRACE, "[MBE-UI DEBUG] multiblockId: " + multiblockId, null);
        
        String panelId = mappingRegistry.getMapping(multiblockId).orElse(null);
        log.log(LogLevel.TRACE, "[MBE-UI DEBUG] registry panelId: " + panelId, null);
        if (panelId == null || panelId.isBlank()) {
            panelId = config.resolvePanelId(multiblockId);
            log.log(LogLevel.TRACE, "[MBE-UI DEBUG] config fallback panelId: " + panelId, null);
        }
        
        if (panelId == null || panelId.isBlank()) {
            log.log(LogLevel.TRACE, "[MBE-UI DEBUG] panelId is null or blank, aborting.", null);
            return;
        }
        if (event.getPlayer() == null) {
            return;
        }
        Player player = platformService.unwrap(event.getPlayer(), Player.class);
        if (player == null) {
            return;
        }
        log.log(LogLevel.TRACE, "[MBE-UI DEBUG] Attempting to open panel: " + panelId + " for player: " + player.getName(), null);
        
        Map<String, Object> vars = new java.util.HashMap<>(event.getMultiblock().getVariables());
        vars.put("state", event.getMultiblock().state().name());
        
        boolean opened = inventoryRuntime.open(player, panelId, event.getMultiblock(), vars);
        log.log(LogLevel.TRACE, "[MBE-UI DEBUG] inventoryRuntime.open returned: " + opened, null);
        if (opened && config.cancelInteractOnOpen()) {
            event.setCancelled(true);
            log.log(LogLevel.TRACE, "[MBE-UI DEBUG] Event cancelled successfully.", null);
        }
    }
}
