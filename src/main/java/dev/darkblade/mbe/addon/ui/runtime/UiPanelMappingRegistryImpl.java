package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.api.ui.PanelMappingRegistry;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class UiPanelMappingRegistryImpl implements PanelMappingRegistry {
    private final Map<String, String> mappings = new ConcurrentHashMap<>();

    @Override
    public void registerMapping(String multiblockId, String panelId) {
        if (multiblockId == null || multiblockId.isBlank()) {
            return;
        }
        if (panelId == null || panelId.isBlank()) {
            return;
        }
        mappings.put(multiblockId.trim().toLowerCase(), panelId.trim().toLowerCase());
    }

    @Override
    public Optional<String> getMapping(String multiblockId) {
        if (multiblockId == null || multiblockId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(mappings.get(multiblockId.trim().toLowerCase()));
    }
}
