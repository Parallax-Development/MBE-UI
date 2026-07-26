package dev.darkblade.mbe.addon.ui.runtime;
 
import dev.darkblade.mbe.api.i18n.I18nService;
import dev.darkblade.mbe.api.i18n.MessageKey;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.Locale;
import java.util.Map;

public final class UiTextFormatter {
    private static final LegacyComponentSerializer LEGACY_AMP = LegacyComponentSerializer.legacyAmpersand();
    private static final LegacyComponentSerializer LEGACY_SECTION = LegacyComponentSerializer.legacySection();
    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private final I18nService i18n;

    public UiTextFormatter(I18nService i18n) {
        this.i18n = i18n;
    }

    public Component parse(String raw) {
        return parse(raw, null);
    }

    public String toLegacy(Component component) {
        return LEGACY_SECTION.serialize(component);
    }

    public Component parse(String raw, Locale locale) {
        return parse(raw, locale, Map.of());
    }

    public Component parse(String raw, Locale locale, Map<String, Object> variables) {
        if (raw == null || raw.isBlank()) {
            return Component.empty();
        }
        String text = resolve(raw, locale).trim();
        if (variables != null && !variables.isEmpty()) {
            for (Map.Entry<String, Object> entry : variables.entrySet()) {
                String key = "{{" + entry.getKey() + "}}";
                String value = entry.getValue() == null ? "" : String.valueOf(entry.getValue());
                text = text.replace(key, value);
            }
        }
        if (looksLikeMiniMessage(text)) {
            try {
                return MINI.deserialize(text);
            } catch (RuntimeException ignored) {
            }
        }
        return LEGACY_AMP.deserialize(text);
    }

    private String resolve(String raw, Locale locale) {
        if (i18n == null || raw == null || raw.isBlank()) {
            return raw == null ? "" : raw;
        }
        String value = raw.trim();
        if (!value.contains(":")) {
            return raw;
        }
        int idx = value.indexOf(':');
        String origin = value.substring(0, idx).trim();
        String path = value.substring(idx + 1).trim();
        if (origin.isEmpty() || path.isEmpty()) {
            return raw;
        }
        if (!origin.matches("[a-z0-9_.-]+")) {
            return raw;
        }
        try {
            MessageKey key = MessageKey.of(origin, path);
            String translated = i18n.resolve(key, locale);
            if (translated == null || translated.isBlank() || translated.equals(key.fullKey())) {
                return raw;
            }
            return translated;
        } catch (Throwable ignored) {
            return raw;
        }
    }

    private static boolean looksLikeMiniMessage(String text) {
        int open = text.indexOf('<');
        int close = text.indexOf('>');
        return open >= 0 && close > open;
    }
}
