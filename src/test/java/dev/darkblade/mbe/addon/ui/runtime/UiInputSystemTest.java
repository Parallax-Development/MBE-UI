package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.addon.ui.model.UiPanelModel;
import dev.darkblade.mbe.addon.ui.parser.UiPanelYamlParser;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UiInputSystemTest {

    @Test
    void testParseInputSlotAndPrompt() {
        String yamlContent = """
            type: inventory
            title: "Input Test"
            rows: 3
            inventory-lock: true
            
            layout:
              13: [fuel_slot]
            
            items:
              fuel_slot:
                type: input
                material: BARRIER
                allowed-materials:
                  - COAL
                  - CHARCOAL
                actions:
                  prompt:
                    message: "Escribe nombre:"
                    timeout: 20
                    variable: "custom_name"
            """;

        YamlConfiguration config = new YamlConfiguration();
        try {
            config.loadFromString(yamlContent);
        } catch (Exception ex) {
            fail("YAML parsing failed", ex);
        }

        UiPanelYamlParser parser = new UiPanelYamlParser();
        UiPanelModel.PanelDefinition parsed = parser.parse("input_test", config);

        assertNotNull(parsed);
        assertTrue(parsed instanceof UiPanelModel.InventoryPanelDefinition);

        UiPanelModel.InventoryPanelDefinition inv = (UiPanelModel.InventoryPanelDefinition) parsed;
        UiPanelModel.ItemDefinition fuelItem = inv.items().get("fuel_slot");

        assertNotNull(fuelItem);
        assertTrue(fuelItem.isInputSlot());
        assertEquals("input", fuelItem.type());
        assertEquals(List.of("COAL", "CHARCOAL"), fuelItem.allowedMaterials());

        UiPanelModel.ActionDefinition action = fuelItem.clickActions().get("actions");
        assertNotNull(action);
        assertNotNull(action.prompt());
        assertEquals("Escribe nombre:", action.prompt().message());
        assertEquals(20, action.prompt().timeout());
        assertEquals("custom_name", action.prompt().variable());
    }

    @Test
    void testParseInputMessagesSection() {
        String yamlContent = """
            type: inventory
            title: "Messages Test"
            rows: 3
            inventory-lock: true
            
            layout:
              13: [fuel_slot]
            
            items:
              fuel_slot:
                type: input
                material: BARRIER
                allowed-materials:
                  - COAL
                messages:
                  on-success: "&aDeposit successful"
                  on-fail: "&cInvalid item"
            """;

        YamlConfiguration config = new YamlConfiguration();
        try {
            config.loadFromString(yamlContent);
        } catch (Exception ex) {
            fail("YAML parsing failed", ex);
        }

        UiPanelYamlParser parser = new UiPanelYamlParser();
        UiPanelModel.PanelDefinition parsed = parser.parse("messages_test", config);

        assertNotNull(parsed);
        UiPanelModel.InventoryPanelDefinition inv = (UiPanelModel.InventoryPanelDefinition) parsed;
        UiPanelModel.ItemDefinition fuelItem = inv.items().get("fuel_slot");

        assertNotNull(fuelItem);
        assertNotNull(fuelItem.messages());
        assertEquals("&aDeposit successful", fuelItem.messages().onSuccess());
        assertEquals("&cInvalid item", fuelItem.messages().onFail());
    }
}
