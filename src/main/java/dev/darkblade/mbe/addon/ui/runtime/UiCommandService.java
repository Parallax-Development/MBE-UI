package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.addon.ui.model.UiPanelModel;
import dev.darkblade.mbe.api.ui.PanelViewService;
import dev.darkblade.mbe.addon.ui.runtime.UiPanelLoaderService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.incendo.cloud.annotations.Permission;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

public final class UiCommandService {
    private final UiPanelLoaderService loader;
    private final PanelViewService panelViewService;
    private final Supplier<UiPanelLoaderService.UiPanelReloadReport> reloadAction;
    private final UiInventoryRuntime runtime;
    private final UiTextFormatter formatter;
    private final UiExportSessionService exportSessionService;

    public UiCommandService(
        UiPanelLoaderService loader,
        PanelViewService panelViewService,
        Supplier<UiPanelLoaderService.UiPanelReloadReport> reloadAction,
        UiInventoryRuntime runtime,
        UiTextFormatter formatter,
        UiExportSessionService exportSessionService
    ) {
        this.loader = Objects.requireNonNull(loader, "loader");
        this.panelViewService = Objects.requireNonNull(panelViewService, "panelViewService");
        this.reloadAction = Objects.requireNonNull(reloadAction, "reloadAction");
        this.runtime = Objects.requireNonNull(runtime, "runtime");
        this.formatter = Objects.requireNonNull(formatter, "formatter");
        this.exportSessionService = Objects.requireNonNull(exportSessionService, "exportSessionService");
    }

    private void send(CommandSender sender, Component component) {
        sender.sendMessage(formatter.toLegacy(component));
    }

    @Command("mbe ui info")
    @Permission("multiblockengine.admin.ui")
    public void info(CommandSender sender) {
        send(sender, Component.text("Servicio: ui", NamedTextColor.YELLOW));
        send(sender, Component.text("Paneles cargados: " + panelViewService.getAllPanels().size(), NamedTextColor.GRAY));
        send(sender, Component.text("Paneles con error: " + loader.failures().size(), NamedTextColor.GRAY));
    }

    @Command("mbe ui info errors")
    @Permission("multiblockengine.admin.ui")
    public void infoErrors(CommandSender sender) {
        for (var entry : loader.failures().entrySet()) {
            send(sender, Component.text("- " + entry.getKey(), NamedTextColor.RED));
            for (var issue : entry.getValue()) {
                send(sender, Component.text("  " + issue.path() + ": " + issue.message(), NamedTextColor.GRAY));
            }
        }
    }

    @Command("mbe ui list")
    @Permission("multiblockengine.admin.ui")
    public void executeList(CommandSender sender) {
        List<String> ids = panelViewService.getRegisteredPanelIds();
        send(sender, Component.text("Paneles (" + ids.size() + "):", NamedTextColor.YELLOW));
        for (String id : ids) {
            send(sender, Component.text("- " + id, NamedTextColor.GRAY));
        }
    }

    @Command("mbe ui reload")
    @Permission("multiblockengine.admin.ui")
    public void executeReload(CommandSender sender) {
        UiPanelLoaderService.UiPanelReloadReport report = reloadAction.get();
        send(sender, Component.text("Reload UI completado", NamedTextColor.GREEN));
        send(sender, Component.text("Archivos: " + report.scannedFiles(), NamedTextColor.GRAY));
        send(sender, Component.text("Cargados: " + report.loadedPanels(), NamedTextColor.GRAY));
        send(sender, Component.text("Errores: " + report.failedPanels(), NamedTextColor.GRAY));
    }

    @Command("mbe ui open <panelId> [player]")
    @Permission("multiblockengine.admin.ui")
    public void executeOpen(CommandSender sender, @Argument("panelId") String panelId, @org.checkerframework.checker.nullness.qual.Nullable @Argument("player") String playerName) {
        Player target;
        if (playerName != null && !playerName.isEmpty()) {
            target = Bukkit.getPlayerExact(playerName);
            if (target == null) {
                send(sender, Component.text("Jugador no encontrado.", NamedTextColor.RED));
                return;
            }
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            send(sender, Component.text("Debes indicar un jugador desde consola.", NamedTextColor.RED));
            return;
        }
        boolean opened = runtime.open(target, panelId, null, java.util.Map.of());
        if (!opened) {
            send(sender, Component.text("Panel no encontrado o no es de tipo inventory: " + panelId, NamedTextColor.RED));
            return;
        }
        send(sender, Component.text("Panel abierto: " + panelId + " -> " + target.getName(), NamedTextColor.GREEN));
    }

    @Command("mbe ui exportpanel <panelId> [flags]")
    @Permission("multiblockengine.admin.ui")
    public void executeExportPanel(
        CommandSender sender,
        @Argument("panelId") String panelId,
        @org.checkerframework.checker.nullness.qual.Nullable @Argument("flags") String flags
    ) {
        handleExportCommand(sender, panelId, flags);
    }

    @Command("mbe ui export <panelId> [flags]")
    @Permission("multiblockengine.admin.ui")
    public void executeExport(
        CommandSender sender,
        @Argument("panelId") String panelId,
        @org.checkerframework.checker.nullness.qual.Nullable @Argument("flags") String flags
    ) {
        handleExportCommand(sender, panelId, flags);
    }

    private void handleExportCommand(CommandSender sender, String panelId, String flags) {
        if (!(sender instanceof Player player)) {
            send(sender, Component.text("Debes ser un jugador para exportar un panel.", NamedTextColor.RED));
            return;
        }

        boolean overwrite = flags != null && (flags.equalsIgnoreCase("--overwrite") || flags.equalsIgnoreCase("-f"));

        UiExportSessionService.SessionStartResult result = exportSessionService.startSession(
            player.getUniqueId(),
            panelId,
            overwrite
        );

        switch (result) {
            case SUCCESS -> send(player, Component.text(
                "Sesión de exportación iniciada para '" + panelId + "'. Haz click derecho a un cofre/contenedor en los próximos 30 segundos.",
                NamedTextColor.GREEN
            ));
            case FILE_ALREADY_EXISTS -> send(player, Component.text(
                "El panel 'exports/" + panelId + ".yml' ya existe. Usa --overwrite o -f para reemplazarlo.",
                NamedTextColor.RED
            ));
            case INVALID_PANEL_ID -> send(player, Component.text(
                "ID de panel inválido. Usa caracteres alfanuméricos, guiones bajos o guiones.",
                NamedTextColor.RED
            ));
        }
    }

    @FunctionalInterface
    public interface UiPanelReloader {
        UiPanelLoaderService.UiPanelReloadReport reload();
    }
}
