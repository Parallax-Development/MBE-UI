package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.addon.ui.model.UiPanelModel;
import dev.darkblade.mbe.addon.ui.parser.UiPanelParserException;
import dev.darkblade.mbe.addon.ui.parser.UiPanelYamlParser;
import dev.darkblade.mbe.api.ui.PanelDirectoryRegistry;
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
import java.util.stream.Stream;

public final class UiPanelLoaderService implements PanelDirectoryRegistry {
    private static final String MODEL_KEY = "uiModel";

    private final PanelViewService panelViewService;
    private final UiPanelYamlParser parser;
    private final Map<String, List<UiPanelModel.ValidationIssue>> parseFailures = new LinkedHashMap<>();
    private final List<String> registeredPanelIds = new ArrayList<>();
    private final List<Path> registeredDirectories = new ArrayList<>();

    public UiPanelLoaderService(PanelViewService panelViewService, UiPanelYamlParser parser) {
        this.panelViewService = panelViewService;
        this.parser = parser;
    }

    @Override
    public synchronized void registerDirectory(Path directory) {
        if (directory != null && !registeredDirectories.contains(directory)) {
            registeredDirectories.add(directory);
            if (this.parser != null) {
                loadDirectory(directory);
            }
        }
    }

    private void loadDirectory(Path directory) {
        if (!Files.exists(directory)) {
            return;
        }
        try (Stream<Path> stream = Files.walk(directory)) {
            List<Path> files = stream
                .filter(path -> Files.isRegularFile(path) && path.getFileName().toString().toLowerCase().endsWith(".yml"))
                .sorted(Comparator.comparing(Path::toString))
                .toList();
            for (Path file : files) {
                String fileName = file.getFileName().toString();
                String panelId = fileName.substring(0, fileName.length() - 4);
                YamlConfiguration yaml = new YamlConfiguration();
                try {
                    yaml.load(file.toFile());
                    UiPanelModel.PanelDefinition panelModel = parser.parse(panelId, yaml);
                    PanelDefinition def = toRuntimeDefinition(panelModel);
                    if (panelViewService.getPanel(panelId.toLowerCase()).isEmpty()) {
                        panelViewService.registerPanel(panelId.toLowerCase(), def);
                        registeredPanelIds.add(panelId.toLowerCase());
                    } else {
                        System.out.println("[MBE-UI] Panel " + panelId + " ya estaba registrado, ignorando duplicado.");
                    }
                } catch (UiPanelParserException ex) {
                    ex.printStackTrace();
                    parseFailures.put(panelId, ex.issues());
                } catch (IOException | InvalidConfigurationException | RuntimeException ex) {
                    ex.printStackTrace();
                    parseFailures.put(panelId, List.of(new UiPanelModel.ValidationIssue("yaml", ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage())));
                }
            }
        } catch (IOException ex) {
            parseFailures.put("__io__" + directory.getFileName().toString(), List.of(new UiPanelModel.ValidationIssue("filesystem", ex.getMessage() == null ? "I/O error" : ex.getMessage())));
        }
    }

    public synchronized UiPanelReloadReport reload(Path panelsDirectory, UiPanelYamlParser parser) {
        Map<String, PanelDefinition> loaded = new LinkedHashMap<>();
        Map<String, List<UiPanelModel.ValidationIssue>> failures = new LinkedHashMap<>();
        for (String id : registeredPanelIds) {
            panelViewService.unregisterPanel(id);
        }
        registeredPanelIds.clear();

        List<Path> allDirectories = new ArrayList<>();
        allDirectories.add(panelsDirectory);
        allDirectories.addAll(registeredDirectories);

        int scanned = 0;
        for (Path directory : allDirectories) {
            if (!Files.exists(directory)) {
                continue;
            }
            try (Stream<Path> stream = Files.walk(directory)) {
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
                failures.put("__io__" + directory.getFileName().toString(), List.of(new UiPanelModel.ValidationIssue("filesystem", ex.getMessage() == null ? "I/O error" : ex.getMessage())));
            }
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

    public synchronized Map<String, List<UiPanelModel.ValidationIssue>> failures() {
        return Map.copyOf(parseFailures);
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

    public record UiPanelReloadReport(
        int scannedFiles,
        int loadedPanels,
        int failedPanels,
        Map<String, List<UiPanelModel.ValidationIssue>> errors
    ) {
    }
}
