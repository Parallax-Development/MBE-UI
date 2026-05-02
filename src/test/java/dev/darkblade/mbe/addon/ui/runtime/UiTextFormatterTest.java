package dev.darkblade.mbe.addon.ui.runtime;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class UiTextFormatterTest {

    private final UiTextFormatter formatter = new UiTextFormatter(null);

    @Test
    void parseLegacyAmpersand() {
        String rendered = LegacyComponentSerializer.legacySection().serialize(formatter.parse("&aHola"));
        assertTrue(rendered.startsWith("§a"));
    }

    @Test
    void parseMiniMessage() {
        String rendered = LegacyComponentSerializer.legacySection().serialize(formatter.parse("<red>Hola</red>"));
        assertTrue(rendered.startsWith("§c"));
    }
}
