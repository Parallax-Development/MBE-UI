package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.addon.ui.model.UiPanelModel;
import dev.darkblade.mbe.addon.ui.parser.UiPanelYamlParser;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class UiPanelYamlExporterTest {

    @Test
    void testDumpToYamlAndReParse() {
        UiPanelYamlExporter exporter = new UiPanelYamlExporter();
        UiPanelYamlParser parser = new UiPanelYamlParser();

        UiPanelModel.ItemDefinition item0 = new UiPanelModel.ItemDefinition(
            "DIAMOND_SWORD",
            "&6Espada Legendaria",
            false,
            true,
            null,
            1,
            List.of("sharpness:5"),
            null,
            null,
            1001,
            0,
            null,
            null,
            null,
            null,
            List.of(),
            List.of("&7Daño: +10"),
            Map.of()
        );

        UiPanelModel.LayoutDefinition layout = new UiPanelModel.LayoutDefinition(
            Map.of(0, List.of("item_0")),
            List.of()
        );

        UiPanelModel.InventoryPanelDefinition panel = new UiPanelModel.InventoryPanelDefinition(
            "test_panel",
            "test_panel",
            null,
            null,
            List.of(),
            null,
            null,
            null,
            0,
            3,
            true,
            null,
            layout,
            Map.of("item_0", item0)
        );

        String yamlString = exporter.dumpToYamlString(panel);
        assertNotNull(yamlString);
        assertFalse(yamlString.isBlank());

        YamlConfiguration yamlConfig = new YamlConfiguration();
        try {
            yamlConfig.loadFromString(yamlString);
        } catch (Exception ex) {
            fail("Failed to parse dumped YAML string", ex);
        }

        UiPanelModel.PanelDefinition parsed = parser.parse("test_panel", yamlConfig);

        assertNotNull(parsed);
        assertEquals(UiPanelModel.PanelType.INVENTORY, parsed.panelType());
        assertTrue(parsed instanceof UiPanelModel.InventoryPanelDefinition);

        UiPanelModel.InventoryPanelDefinition invParsed = (UiPanelModel.InventoryPanelDefinition) parsed;
        assertEquals(3, invParsed.rows());
        assertTrue(invParsed.items().containsKey("item_0"));
        assertEquals("DIAMOND_SWORD", invParsed.items().get("item_0").material());
        assertEquals("&6Espada Legendaria", invParsed.items().get("item_0").name());
    }
}
