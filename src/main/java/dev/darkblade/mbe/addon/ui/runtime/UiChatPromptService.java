package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.addon.ui.model.UiPanelModel;
import dev.darkblade.mbe.core.domain.MultiblockInstance;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

public final class UiChatPromptService implements Listener {

    public record PromptSession(
        UUID playerUuid,
        UiPanelModel.PromptDefinition prompt,
        MultiblockInstance instance,
        Map<String, Object> variables,
        long createdAtMillis
    ) {
        public boolean isExpired(long nowMillis) {
            long timeoutMillis = Math.max(5, prompt.timeout()) * 1000L;
            return nowMillis - createdAtMillis > timeoutMillis;
        }
    }

    private final UiTextFormatter formatter;
    private final BiConsumer<Player, UiPanelModel.ActionDefinition> actionHandler;
    private final Map<UUID, PromptSession> activePrompts = new ConcurrentHashMap<>();

    public UiChatPromptService(UiTextFormatter formatter, BiConsumer<Player, UiPanelModel.ActionDefinition> actionHandler) {
        this.formatter = Objects.requireNonNull(formatter, "formatter");
        this.actionHandler = Objects.requireNonNull(actionHandler, "actionHandler");
    }

    public void startPrompt(Player player, UiPanelModel.PromptDefinition prompt, MultiblockInstance instance, Map<String, Object> variables) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(prompt, "prompt");

        activePrompts.put(player.getUniqueId(), new PromptSession(
            player.getUniqueId(),
            prompt,
            instance,
            variables == null ? Map.of() : Map.copyOf(variables),
            System.currentTimeMillis()
        ));

        if (prompt.message() != null && !prompt.message().isBlank()) {
            player.sendMessage(formatter.toLegacy(formatter.parse(prompt.message())));
        } else {
            player.sendMessage(formatter.toLegacy(
                Component.text("Escribe tu respuesta en el chat (o 'cancelar' para salir):", NamedTextColor.GREEN)
            ));
        }
    }

    public Optional<PromptSession> getActivePrompt(UUID playerUuid) {
        PromptSession session = activePrompts.get(playerUuid);
        if (session == null) {
            return Optional.empty();
        }
        if (session.isExpired(System.currentTimeMillis())) {
            activePrompts.remove(playerUuid);
            return Optional.empty();
        }
        return Optional.of(session);
    }

    public void cancelPrompt(UUID playerUuid) {
        PromptSession removed = activePrompts.remove(playerUuid);
        if (removed != null) {
            Player player = org.bukkit.Bukkit.getPlayer(playerUuid);
            if (player != null && player.isOnline() && removed.prompt().onCancel() != null) {
                actionHandler.accept(player, removed.prompt().onCancel());
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onAsyncPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        PromptSession session = activePrompts.remove(player.getUniqueId());
        if (session == null) {
            return;
        }

        event.setCancelled(true);

        if (session.isExpired(System.currentTimeMillis())) {
            player.sendMessage(formatter.toLegacy(
                Component.text("El tiempo para responder ha expirado.", NamedTextColor.RED)
            ));
            if (session.prompt().onCancel() != null) {
                actionHandler.accept(player, session.prompt().onCancel());
            }
            return;
        }

        String inputMessage = event.getMessage().trim();
        if ("cancelar".equalsIgnoreCase(inputMessage) || "cancel".equalsIgnoreCase(inputMessage)) {
            player.sendMessage(formatter.toLegacy(
                Component.text("Operación cancelada.", NamedTextColor.YELLOW)
            ));
            if (session.prompt().onCancel() != null) {
                actionHandler.accept(player, session.prompt().onCancel());
            }
            return;
        }

        if (session.prompt().onSubmit() != null) {
            actionHandler.accept(player, session.prompt().onSubmit());
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        activePrompts.remove(event.getPlayer().getUniqueId());
    }
}
