package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.addon.ui.model.UiPanelModel;
import dev.darkblade.mbe.api.ui.PanelViewService;
import dev.darkblade.mbe.api.ui.runtime.PanelDefinition;
import dev.darkblade.mbe.api.ui.runtime.PanelId;
import dev.darkblade.mbe.api.ui.runtime.PanelLayout;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiPanelRegistryDynamicPanelAdaptationTest {

    @Test
    void adaptsGenericRuntimePanelIntoInventoryModelForRendering() {
        InMemoryPanelViewService panelViewService = new InMemoryPanelViewService();
        dev.darkblade.mbe.api.logging.EngineLogger dummyLogger = (level, msg, t, fields) -> {};
        UiPanelModelResolver resolver = new UiPanelModelResolver(panelViewService, dummyLogger);

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("title", "crafting_station");
        properties.put("rows", 3);
        properties.put("trigger-slot", 22);
        properties.put("icon-material", "crafting_table");
        properties.put("icon-name", "crafting_station");
        panelViewService.registerPanel("crafting_station", new PanelDefinition("crafting_station", new PanelLayout(properties), Map.of()));

        Optional<UiPanelModel.PanelDefinition> resolved = resolver.get("crafting_station");
        assertTrue(resolved.isPresent());
        UiPanelModel.InventoryPanelDefinition panel = assertInstanceOf(UiPanelModel.InventoryPanelDefinition.class, resolved.orElseThrow());
        assertEquals("crafting_station", panel.id());
        assertEquals("crafting_station", panel.title());
        assertEquals(3, panel.rows());
        assertEquals(List.of("trigger"), panel.layout().indexed().get(22));
        assertTrue(panel.items().containsKey("trigger"));
    }

    private static final class InMemoryPanelViewService implements PanelViewService {
        private final Map<PanelId, PanelDefinition> panels = new ConcurrentHashMap<>();

        @Override
        public void registerPanel(PanelId id, PanelDefinition panel) {
            panels.put(id, panel);
        }

        @Override
        public Optional<PanelDefinition> getPanel(PanelId id) {
            return Optional.ofNullable(panels.get(id));
        }

        @Override
        public Map<PanelId, PanelDefinition> getAllPanels() {
            return Map.copyOf(panels);
        }

        @Override
        public boolean unregisterPanel(PanelId id) {
            return panels.remove(id) != null;
        }

        @Override
        public void openPanel(Player player, String panelId) {
        }
    }
}
