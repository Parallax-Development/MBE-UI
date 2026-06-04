package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.addon.ui.model.UiPanelModel;
import dev.darkblade.mbe.api.ui.PanelViewService;
import dev.darkblade.mbe.addon.ui.runtime.UiPanelLoaderService;
import dev.darkblade.mbe.api.command.CommandResult;
import dev.darkblade.mbe.api.command.MbeCommandService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

public final class UiCommandService implements MbeCommandService {
    private final UiPanelLoaderService loader;
    private final PanelViewService panelViewService;
    private final Supplier<UiPanelLoaderService.UiPanelReloadReport> reloadAction;
    private final UiInventoryRuntime runtime;

    public UiCommandService(UiPanelLoaderService loader, PanelViewService panelViewService, Supplier<UiPanelLoaderService.UiPanelReloadReport> reloadAction, UiInventoryRuntime runtime) {
        this.loader = Objects.requireNonNull(loader, "loader");
        this.panelViewService = Objects.requireNonNull(panelViewService, "panelViewService");
        this.reloadAction = Objects.requireNonNull(reloadAction, "reloadAction");
        this.runtime = Objects.requireNonNull(runtime, "runtime");
    }

    @Override
    public String id() {
        return "ui";
    }

    @Override
    public String description() {
        return "Gestión de paneles YAML del addon mbe-ui";
    }

    @Override
    public List<String> infoUsage() {
        return List.of(
            "/mbe services call ui info",
            "/mbe services call ui info errors"
        );
    }

    @Override
    public List<String> executeUsage() {
        return List.of(
            "/mbe services call ui execute list",
            "/mbe services call ui execute reload",
            "/mbe services call ui execute open <panelId> [player]"
        );
    }

    @Override
    public void info(CommandSender sender, List<String> args) {
        sender.sendMessage(Component.text("Servicio: ui", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("Paneles cargados: " + panelViewService.getAllPanels().size(), NamedTextColor.GRAY));
        sender.sendMessage(Component.text("Paneles con error: " + loader.failures().size(), NamedTextColor.GRAY));
        if (!args.isEmpty() && "errors".equalsIgnoreCase(args.getFirst())) {
            for (var entry : loader.failures().entrySet()) {
                sender.sendMessage(Component.text("- " + entry.getKey(), NamedTextColor.RED));
                for (var issue : entry.getValue()) {
                    sender.sendMessage(Component.text("  " + issue.path() + ": " + issue.message(), NamedTextColor.GRAY));
                }
            }
        }
    }

    @Override
    public void execute(CommandSender sender, List<String> args) {
        if (args.isEmpty()) {
            sender.sendMessage(Component.text("Acción requerida: list | reload | open", NamedTextColor.RED));
            return;
        }
        String action = args.getFirst().toLowerCase(Locale.ROOT);
        switch (action) {
            case "list" -> executeList(sender);
            case "reload" -> executeReload(sender);
            case "open" -> executeOpen(sender, args);
            default -> sender.sendMessage(Component.text("Acción no soportada: " + action, NamedTextColor.RED));
        }
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String mode, List<String> args) {
        if (!"execute".equalsIgnoreCase(mode)) {
            return List.of();
        }
        if (args.isEmpty()) {
            return List.of("list", "reload", "open");
        }
        if (args.size() == 1) {
            String prefix = args.getFirst().toLowerCase(Locale.ROOT);
            return List.of("list", "reload", "open").stream().filter(it -> it.startsWith(prefix)).toList();
        }
        if ("open".equalsIgnoreCase(args.getFirst()) && args.size() == 2) {
            String prefix = args.get(1).toLowerCase(Locale.ROOT);
            return panelViewService.getRegisteredPanelIds().stream().filter(it -> it.startsWith(prefix)).toList();
        }
        if ("open".equalsIgnoreCase(args.getFirst()) && args.size() == 3) {
            String prefix = args.get(2).toLowerCase(Locale.ROOT);
            List<String> names = new ArrayList<>();
            Bukkit.getOnlinePlayers().forEach(p -> names.add(p.getName()));
            return names.stream().filter(it -> it.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
        }
        return List.of();
    }

    private void executeList(CommandSender sender) {
        List<String> ids = panelViewService.getRegisteredPanelIds();
        sender.sendMessage(Component.text("Paneles (" + ids.size() + "):", NamedTextColor.YELLOW));
        for (String id : ids) {
            sender.sendMessage(Component.text("- " + id, NamedTextColor.GRAY));
        }
    }

    private void executeReload(CommandSender sender) {
        UiPanelLoaderService.UiPanelReloadReport report = reloadAction.get();
        sender.sendMessage(Component.text("Reload UI completado", NamedTextColor.GREEN));
        sender.sendMessage(Component.text("Archivos: " + report.scannedFiles(), NamedTextColor.GRAY));
        sender.sendMessage(Component.text("Cargados: " + report.loadedPanels(), NamedTextColor.GRAY));
        sender.sendMessage(Component.text("Errores: " + report.failedPanels(), NamedTextColor.GRAY));
    }

    private void executeOpen(CommandSender sender, List<String> args) {
        if (args.size() < 2) {
            sender.sendMessage(Component.text("Uso: /mbe services call ui execute open <panelId> [player]", NamedTextColor.RED));
            return;
        }
        String panelId = args.get(1);
        Player target;
        if (args.size() >= 3) {
            target = Bukkit.getPlayerExact(args.get(2));
            if (target == null) {
                sender.sendMessage(Component.text("Jugador no encontrado.", NamedTextColor.RED));
                return;
            }
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            sender.sendMessage(Component.text("Debes indicar un jugador desde consola.", NamedTextColor.RED));
            return;
        }
        boolean opened = inventoryRuntime.open(target, panelId, null, java.util.Map.of());
        if (!opened) {
            sender.sendMessage(Component.text("Panel no encontrado o no es de tipo inventory: " + panelId, NamedTextColor.RED));
            return;
        }
        sender.sendMessage(Component.text("Panel abierto: " + panelId + " -> " + target.getName(), NamedTextColor.GREEN));
    }

    @FunctionalInterface
    public interface UiPanelReloader {
        UiPanelLoaderService.UiPanelReloadReport reload();
    }
}
