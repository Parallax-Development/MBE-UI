package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.addon.ui.model.UiPanelModel;
import dev.darkblade.mbe.addon.ui.parser.UiPanelParserException;
import dev.darkblade.mbe.addon.ui.parser.UiPanelYamlParser;
import dev.darkblade.mbe.api.ui.PanelViewService;
import dev.darkblade.mbe.api.ui.runtime.PanelDefinition;
import dev.darkblade.mbe.api.ui.runtime.PanelLayout;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public final class UiPanelRegistry {
    private static final String MODEL_KEY = "uiModel";

    private final PanelViewService panelViewService;
    private final Map<String, List<UiPanelModel.ValidationIssue>> parseFailures = new LinkedHashMap<>();
    private final List<String> registeredPanelIds = new ArrayList<>();

    public UiPanelRegistry(PanelViewService panelViewService) {
        this.panelViewService = panelViewService;
    }

    public synchronized UiPanelReloadReport reload(Path panelsDirectory, UiPanelYamlParser parser) {
        Map<String, PanelDefinition> loaded = new LinkedHashMap<>();
        Map<String, List<UiPanelModel.ValidationIssue>> failures = new LinkedHashMap<>();
        for (String id : registeredPanelIds) {
            panelViewService.unregisterPanel(id);
        }
        registeredPanelIds.clear();

        if (!Files.exists(panelsDirectory)) {
            parseFailures.clear();
            return new UiPanelReloadReport(0, 0, 0, Map.of());
        }

        int scanned = 0;
        try (Stream<Path> stream = Files.walk(panelsDirectory)) {
            List<Path> files = stream
                .filter(path -> Files.isRegularFile(path) && path.getFileName().toString().toLowerCase().endsWith(".yml"))
                .sorted(Comparator.comparing(Path::toString))
                .toList();
            for (Path file : files) {
                scanned++;
                String fileName = file.getFileName().toString();
                String panelId = fileName.substring(0, fileName.length() - 4);
                YamlConfiguration yaml = new YamlConfiguration();
                try {
                    yaml.load(file.toFile());
                    UiPanelModel.PanelDefinition panelModel = parser.parse(panelId, yaml);
                    loaded.put(panelId.toLowerCase(), toRuntimeDefinition(panelModel));
                } catch (UiPanelParserException ex) {
                    failures.put(panelId, ex.issues());
                } catch (IOException | InvalidConfigurationException ex) {
                    failures.put(panelId, List.of(new UiPanelModel.ValidationIssue("yaml", ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage())));
                }
            }
        } catch (IOException ex) {
            failures.put("__io__", List.of(new UiPanelModel.ValidationIssue("filesystem", ex.getMessage() == null ? "I/O error" : ex.getMessage())));
        }

        for (Map.Entry<String, PanelDefinition> entry : loaded.entrySet()) {
            try {
                panelViewService.registerPanel(entry.getKey(), entry.getValue());
                registeredPanelIds.add(entry.getKey());
            } catch (RuntimeException ex) {
                failures.put(entry.getKey(), List.of(new UiPanelModel.ValidationIssue("register", ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage())));
            }
        }
        parseFailures.clear();
        parseFailures.putAll(failures);
        return new UiPanelReloadReport(scanned, registeredPanelIds.size(), failures.size(), Map.copyOf(failures));
    }

    public synchronized Optional<UiPanelModel.PanelDefinition> get(String panelId) {
        if (panelId == null) {
            return Optional.empty();
        }
        return panelViewService.getPanel(panelId.toLowerCase()).flatMap(this::extractModel);
    }

    public synchronized List<String> panelIds() {
        return panelViewService.getRegisteredPanelIds();
    }

    public synchronized Map<String, List<UiPanelModel.ValidationIssue>> failures() {
        return Map.copyOf(parseFailures);
    }

    public synchronized int size() {
        return panelViewService.getAllPanels().size();
    }

    public synchronized void clearRegistered() {
        for (String id : registeredPanelIds) {
            panelViewService.unregisterPanel(id);
        }
        registeredPanelIds.clear();
    }

    private PanelDefinition toRuntimeDefinition(UiPanelModel.PanelDefinition panelModel) {
        return new PanelDefinition(
            panelModel.id(),
            new PanelLayout(Map.of(MODEL_KEY, panelModel)),
            Map.of()
        );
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

    public record UiPanelReloadReport(
        int scannedFiles,
        int loadedPanels,
        int failedPanels,
        Map<String, List<UiPanelModel.ValidationIssue>> errors
    ) {
    }
}
