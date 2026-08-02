package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.api.logging.AddonLogger;
import dev.darkblade.mbe.api.logging.LogLevel;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.InventoryHolder;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

public final class UiExportBlockListener implements Listener {

    private final UiExportSessionService sessionService;
    private final UiPanelExporterService exporterService;
    private final UiTextFormatter formatter;
    private final AddonLogger log;

    public UiExportBlockListener(
        UiExportSessionService sessionService,
        UiPanelExporterService exporterService,
        UiTextFormatter formatter,
        AddonLogger log
    ) {
        this.sessionService = Objects.requireNonNull(sessionService, "sessionService");
        this.exporterService = Objects.requireNonNull(exporterService, "exporterService");
        this.formatter = Objects.requireNonNull(formatter, "formatter");
        this.log = log;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Player player = event.getPlayer();
        Optional<UiExportSessionService.ExportSession> sessionOpt = sessionService.getSession(player.getUniqueId());
        if (sessionOpt.isEmpty()) {
            return;
        }

        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }

        BlockState state = block.getState();
        if (!(state instanceof InventoryHolder holder)) {
            return;
        }

        UiExportSessionService.ExportSession session = sessionOpt.get();
        event.setCancelled(true);

        sessionService.removeSession(player.getUniqueId());

        Path targetFile = sessionService.getExportsDirectory().resolve(session.panelId() + ".yml");

        player.sendMessage(formatter.toLegacy(
            Component.text("Exportando panel '" + session.panelId() + "'...", NamedTextColor.YELLOW)
        ));

        exporterService.exportInventoryToFileAsync(session.panelId(), holder.getInventory(), targetFile)
            .thenRun(() -> {
                player.sendMessage(formatter.toLegacy(
                    Component.text("¡Panel exportado con éxito a exports/" + session.panelId() + ".yml!", NamedTextColor.GREEN)
                ));
            })
            .exceptionally(ex -> {
                if (log != null) {
                    log.log(LogLevel.ERROR, "Error al exportar panel " + session.panelId(), ex);
                }
                player.sendMessage(formatter.toLegacy(
                    Component.text("Error al exportar el panel: " + ex.getMessage(), NamedTextColor.RED)
                ));
                return null;
            });
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        sessionService.removeSession(event.getPlayer().getUniqueId());
    }
}
