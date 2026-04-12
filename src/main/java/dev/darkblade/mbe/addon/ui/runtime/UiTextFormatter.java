package dev.darkblade.mbe.addon.ui.runtime;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public final class UiTextFormatter {
    private static final LegacyComponentSerializer LEGACY_AMP = LegacyComponentSerializer.legacyAmpersand();
    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private UiTextFormatter() {
    }

    public static Component parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return Component.empty();
        }
        String text = raw.trim();
        if (looksLikeMiniMessage(text)) {
            try {
                return MINI.deserialize(text);
            } catch (RuntimeException ignored) {
            }
        }
        return LEGACY_AMP.deserialize(text);
    }

    private static boolean looksLikeMiniMessage(String text) {
        int open = text.indexOf('<');
        int close = text.indexOf('>');
        return open >= 0 && close > open;
    }
}
