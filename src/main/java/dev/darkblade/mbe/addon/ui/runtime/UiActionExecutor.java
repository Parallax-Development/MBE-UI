package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.addon.ui.model.UiPanelModel;
import dev.darkblade.mbe.api.logging.AddonLogger;
import dev.darkblade.mbe.api.logging.LogKv;
import dev.darkblade.mbe.api.logging.LogLevel;
import dev.darkblade.mbe.core.domain.MultiblockInstance;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class UiActionExecutor {
    private final AddonLogger logger;
    private final UiTextFormatter formatter;
    private UiChatPromptService chatPromptService;

    public UiActionExecutor(AddonLogger logger, UiTextFormatter formatter) {
        this(logger, formatter, null);
    }

    public UiActionExecutor(AddonLogger logger, UiTextFormatter formatter, UiChatPromptService chatPromptService) {
        this.logger = Objects.requireNonNull(logger, "logger");
        this.formatter = Objects.requireNonNull(formatter, "formatter");
        this.chatPromptService = chatPromptService;
    }

    public void setChatPromptService(UiChatPromptService chatPromptService) {
        this.chatPromptService = chatPromptService;
    }

    public void execute(UiPanelModel.ActionDefinition action, Player player, MultiblockInstance instance, Map<String, Object> variables) {
        if (action == null || player == null) {
            return;
        }
        boolean allowed = requirementsPass(action.requirements(), player, variables);
        if (allowed) {
            executeCommands(action.commands(), player, instance, variables);
            if (action.prompt() != null && chatPromptService != null) {
                player.closeInventory();
                chatPromptService.startPrompt(player, action.prompt(), instance, variables);
            }
        } else {
            executeCommands(action.fail(), player, instance, variables);
        }
    }

    private boolean requirementsPass(java.util.List<String> requirements, Player player, Map<String, Object> variables) {
        for (String raw : requirements) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String req = raw.trim();
            String lower = req.toLowerCase(Locale.ROOT);
            if (lower.startsWith("perm:")) {
                String permission = req.substring(5).trim();
                if (!permission.isEmpty() && !player.hasPermission(permission)) {
                    return false;
                }
                continue;
            }
            if (lower.equals("sneaking") || lower.equals("player.sneaking")) {
                if (!player.isSneaking()) {
                    return false;
                }
                continue;
            }
            if (lower.startsWith("var:")) {
                String expr = req.substring(4).trim();
                int idx = expr.indexOf('=');
                if (idx < 0) {
                    continue;
                }
                String key = expr.substring(0, idx).trim();
                String expected = expr.substring(idx + 1).trim();
                Object value = variables == null ? null : variables.get(key);
                if (value == null || !expected.equalsIgnoreCase(String.valueOf(value))) {
                    return false;
                }
            }
        }
        return true;
    }

    private void executeCommands(java.util.List<String> commands, Player player, MultiblockInstance instance, Map<String, Object> variables) {
        for (String raw : commands) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String resolved = interpolate(raw, player, instance, variables);
            dispatch(resolved, player);
        }
    }

    private String interpolate(String input, Player player, MultiblockInstance instance, Map<String, Object> variables) {
        String result = input
            .replace("%player_name%", player.getName())
            .replace("%player_uuid%", player.getUniqueId().toString())
            .replace("%multiblock_id%", instance == null || instance.type() == null ? "" : instance.type().id().toString());
        if (variables != null) {
            for (Map.Entry<String, Object> entry : variables.entrySet()) {
                String key = entry.getKey();
                Object value = entry.getValue();
                if (key == null || key.isBlank()) {
                    continue;
                }
                result = result.replace("%var_" + key + "%", value == null ? "" : String.valueOf(value));
            }
        }
        return result;
    }

    private void dispatch(String command, Player player) {
        String trimmed = command.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        try {
            if (lower.startsWith("[msg]")) {
                    String message = formatter.toLegacy(formatter.parse(trimmed.substring(5).trim(), null));
                    player.sendMessage(message);
                    return;
                }
                if (lower.startsWith("[actionbar]")) {
                    String actionbar = formatter.toLegacy(formatter.parse(trimmed.substring(11).trim(), null));
                    player.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR, net.md_5.bungee.api.chat.TextComponent.fromLegacyText(actionbar));
                    return;
                }
                if (lower.startsWith("[title]")) {
                    String title = formatter.toLegacy(formatter.parse(trimmed.substring(7).trim(), null));
                    player.sendTitle(title, "", 10, 70, 20);
                    return;
                }
                if (lower.startsWith("[subtitle]")) {
                    String subtitle = formatter.toLegacy(formatter.parse(trimmed.substring(10).trim(), null));
                    player.sendTitle("", subtitle, 10, 70, 20);
                    return;
            }
            if (lower.startsWith("[console]")) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), stripLeadingSlash(trimmed.substring(9).trim()));
                return;
            }
            if (lower.startsWith("[player]")) {
                player.performCommand(stripLeadingSlash(trimmed.substring(8).trim()));
                return;
            }
            if (lower.startsWith("[sound]")) {
                Sound sound = Sound.valueOf(trimmed.substring(7).trim().toUpperCase(Locale.ROOT));
                player.playSound(player.getLocation(), sound, 1f, 1f);
                return;
            }
            player.performCommand(stripLeadingSlash(trimmed));
        } catch (Exception ex) {
            logger.log(
                LogLevel.WARN,
                "mbe-ui action command failed",
                ex,
                LogKv.kv("player", player.getName()),
                LogKv.kv("command", trimmed)
            );
        }
    }

    private String stripLeadingSlash(String value) {
        if (value.startsWith("/")) {
            return value.substring(1);
        }
        return value;
    }
}
