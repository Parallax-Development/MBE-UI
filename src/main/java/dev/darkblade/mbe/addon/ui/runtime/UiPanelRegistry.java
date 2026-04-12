package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.addon.ui.model.UiPanelModel;
import dev.darkblade.mbe.addon.ui.parser.UiPanelParserException;
import dev.darkblade.mbe.addon.ui.parser.UiPanelYamlParser;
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
    private final Map<String, UiPanelModel.PanelDefinition> panels = new LinkedHashMap<>();
    private final Map<String, List<UiPanelModel.ValidationIssue>> parseFailures = new LinkedHashMap<>();

    public synchronized UiPanelReloadReport reload(Path panelsDirectory, UiPanelYamlParser parser) {
        Map<String, UiPanelModel.PanelDefinition> loaded = new LinkedHashMap<>();
        Map<String, List<UiPanelModel.ValidationIssue>> failures = new LinkedHashMap<>();

        if (!Files.exists(panelsDirectory)) {
            panels.clear();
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
                    UiPanelModel.PanelDefinition panel = parser.parse(panelId, yaml);
                    loaded.put(panelId.toLowerCase(), panel);
                } catch (UiPanelParserException ex) {
                    failures.put(panelId, ex.issues());
                } catch (IOException | InvalidConfigurationException ex) {
                    failures.put(panelId, List.of(new UiPanelModel.ValidationIssue("yaml", ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage())));
                }
            }
        } catch (IOException ex) {
            failures.put("__io__", List.of(new UiPanelModel.ValidationIssue("filesystem", ex.getMessage() == null ? "I/O error" : ex.getMessage())));
        }

        panels.clear();
        panels.putAll(loaded);
        parseFailures.clear();
        parseFailures.putAll(failures);
        return new UiPanelReloadReport(scanned, loaded.size(), failures.size(), Map.copyOf(failures));
    }

    public synchronized Optional<UiPanelModel.PanelDefinition> get(String panelId) {
        if (panelId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(panels.get(panelId.toLowerCase()));
    }

    public synchronized List<String> panelIds() {
        return new ArrayList<>(panels.keySet());
    }

    public synchronized Map<String, List<UiPanelModel.ValidationIssue>> failures() {
        return Map.copyOf(parseFailures);
    }

    public synchronized int size() {
        return panels.size();
    }

    public record UiPanelReloadReport(
        int scannedFiles,
        int loadedPanels,
        int failedPanels,
        Map<String, List<UiPanelModel.ValidationIssue>> errors
    ) {
    }
}
