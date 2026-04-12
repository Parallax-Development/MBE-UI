package dev.darkblade.mbe.addon.ui.parser;

import dev.darkblade.mbe.addon.ui.model.UiPanelModel;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class UiPanelYamlParserTest {

    @Test
    void parseInventoryPanelValid() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString("""
            type: inventory
            title: '&aPanel'
            rows: 2
            update-delay: 20
            layout:
              fill:
                - bg
              5:
                - start
            items:
              bg:
                material: BLACK_STAINED_GLASS_PANE
                name: '&8 '
              start:
                material: LIME_WOOL
                name: '&aStart'
                left-click:
                  commands:
                    - '[msg] ok'
            """);

        UiPanelYamlParser parser = new UiPanelYamlParser();
        UiPanelModel.PanelDefinition panel = parser.parse("demo", yaml);
        UiPanelModel.InventoryPanelDefinition inventory = assertInstanceOf(UiPanelModel.InventoryPanelDefinition.class, panel);
        assertEquals("demo", inventory.id());
        assertEquals(2, inventory.rows());
        assertEquals(2, inventory.items().size());
        assertEquals(20, inventory.updateDelay());
    }

    @Test
    void parseFailsOnInvalidRowsAndMissingReferences() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString("""
            type: inventory
            title: '&cPanel'
            rows: 9
            layout:
              0:
                - unknown
            items:
              only:
                material: STONE
            """);

        UiPanelYamlParser parser = new UiPanelYamlParser();
        UiPanelParserException ex = assertThrows(UiPanelParserException.class, () -> parser.parse("bad", yaml));
        assertTrue(ex.getMessage().contains("rows"));
        assertTrue(ex.getMessage().contains("Referencia desconocida"));
    }

    @Test
    void parseFailsOnMissingRequiredFields() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString("""
            type: dialog
            items:
              button:
                type: button
            layout:
              0:
                - button
            """);

        UiPanelYamlParser parser = new UiPanelYamlParser();
        UiPanelParserException ex = assertThrows(UiPanelParserException.class, () -> parser.parse("bad2", yaml));
        assertTrue(ex.getMessage().contains("title"));
    }

    @Test
    void parseAcceptsItemTypeAliasAndExpression() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString("""
            type: inventory
            title: '&aPanel'
            rows: 1
            layout:
              0:
                - first
              1:
                - second
            items:
              first:
                item_type: minecraft:stone
              second:
                item-type: '[minecraft:barrier,minecraft:paper]'
            """);

        UiPanelYamlParser parser = new UiPanelYamlParser();
        UiPanelModel.PanelDefinition panel = parser.parse("alias", yaml);
        UiPanelModel.InventoryPanelDefinition inventory = assertInstanceOf(UiPanelModel.InventoryPanelDefinition.class, panel);
        assertEquals("minecraft:stone", inventory.items().get("first").material());
        assertEquals("[minecraft:barrier,minecraft:paper]", inventory.items().get("second").material());
    }
}
