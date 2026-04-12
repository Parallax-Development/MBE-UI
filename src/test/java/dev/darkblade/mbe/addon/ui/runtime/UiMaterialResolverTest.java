package dev.darkblade.mbe.addon.ui.runtime;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class UiMaterialResolverTest {
    @Test
    void resolveNamespacedMaterial() {
        assertEquals(Material.STONE, UiMaterialResolver.resolve("minecraft:stone").orElseThrow());
    }

    @Test
    void resolveExpressionList() {
        assertEquals(Material.BARRIER, UiMaterialResolver.resolve("[invalid,minecraft:barrier]").orElseThrow());
    }

    @Test
    void resolveHeadAlias() {
        assertEquals(Material.PLAYER_HEAD, UiMaterialResolver.resolve("[head]").orElseThrow());
        assertTrue(UiMaterialResolver.isValid("[player_head]"));
    }
}
