package dev.darkblade.mbe.addon.ui.runtime;

import org.bukkit.Material;

import java.util.Locale;
import java.util.Optional;

public final class UiMaterialResolver {
    private UiMaterialResolver() {
    }

    public static boolean isValid(String expression) {
        return resolve(expression).isPresent();
    }

    public static Optional<Material> resolve(String expression) {
        if (expression == null) {
            return Optional.empty();
        }
        String raw = expression.trim();
        if (raw.isEmpty()) {
            return Optional.empty();
        }
        if (raw.startsWith("[") && raw.endsWith("]")) {
            String inner = raw.substring(1, raw.length() - 1).trim();
            if (inner.isEmpty()) {
                return Optional.empty();
            }
            String normalized = inner.replace("|", ",");
            for (String token : normalized.split(",")) {
                Optional<Material> resolved = resolveSingle(token);
                if (resolved.isPresent()) {
                    return resolved;
                }
            }
            return Optional.empty();
        }
        return resolveSingle(raw);
    }

    private static Optional<Material> resolveSingle(String token) {
        if (token == null) {
            return Optional.empty();
        }
        String raw = token.trim();
        if (raw.isEmpty()) {
            return Optional.empty();
        }
        String lower = raw.toLowerCase(Locale.ROOT);
        if (lower.equals("head") || lower.equals("player_head")) {
            return Optional.of(Material.PLAYER_HEAD);
        }
        String key = lower;
        if (key.contains(":")) {
            key = key.substring(key.indexOf(':') + 1);
        }
        key = key.replace('-', '_');
        try {
            return Optional.of(Material.valueOf(key.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
