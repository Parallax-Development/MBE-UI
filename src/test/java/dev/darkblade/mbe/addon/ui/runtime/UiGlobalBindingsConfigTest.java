package dev.darkblade.mbe.addon.ui.runtime;

import org.bukkit.configuration.InvalidConfigurationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class UiGlobalBindingsConfigTest {

    @Test
    void loadValidConfiguration(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve("global-bindings.yml");
        Files.writeString(file, """
            bindings:
              test_machine:
                auto-link: true
                panel-id: example
                trigger: click
              disabled_machine:
                auto-link: false
            """);

        UiGlobalBindingsConfig config = UiGlobalBindingsConfig.load(file.toFile());
        assertTrue(config.ruleFor("test_machine").isPresent());
        assertEquals("example", config.ruleFor("test_machine").orElseThrow().panelId());
        assertTrue(config.ruleFor("test_machine").orElseThrow().autoLink());
        assertTrue(config.ruleFor("disabled_machine").isPresent());
        assertFalse(config.ruleFor("disabled_machine").orElseThrow().autoLink());
    }

    @Test
    void loadRejectsInvalidYamlSyntax(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("global-bindings.yml");
        Files.writeString(file, """
            bindings:
              invalid: [1,2
            """);
        assertThrows(InvalidConfigurationException.class, () -> UiGlobalBindingsConfig.load(file.toFile()));
    }

    @Test
    void loadSkipsUnexpectedValues(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve("global-bindings.yml");
        Files.writeString(file, """
            bindings:
              bad_auto:
                auto-link: nope
                panel-id: example
                trigger: click
              bad_trigger:
                auto-link: true
                panel-id: example
                trigger: redstone
              missing_panel:
                auto-link: true
            """);

        UiGlobalBindingsConfig config = UiGlobalBindingsConfig.load(file.toFile());
        assertTrue(config.bindings().isEmpty());
    }
}
