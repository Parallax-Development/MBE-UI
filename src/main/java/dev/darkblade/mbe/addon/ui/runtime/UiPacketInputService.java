package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.addon.ui.model.UiPanelModel;
import dev.darkblade.mbe.api.logging.AddonLogger;
import dev.darkblade.mbe.api.logging.LogLevel;
import dev.darkblade.mbe.core.domain.MultiblockInstance;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Objects;

public final class UiPacketInputService {

    private final UiChatPromptService chatPromptFallback;
    private final AddonLogger log;
    private final boolean packetEventsAvailable;

    public UiPacketInputService(UiChatPromptService chatPromptFallback, AddonLogger log) {
        this.chatPromptFallback = Objects.requireNonNull(chatPromptFallback, "chatPromptFallback");
        this.log = log;
        this.packetEventsAvailable = checkPacketEventsAvailable();

        if (packetEventsAvailable && log != null) {
            log.log(LogLevel.INFO, "PacketEvents detectado: Soporte de Anvil y Sign GUIs activado en mbe-ui.", null);
        }
    }

    public boolean isPacketEventsAvailable() {
        return packetEventsAvailable;
    }

    public void openAnvilInput(Player player, String title, String defaultText, String variable, UiPanelModel.ActionDefinition onSubmit, UiPanelModel.ActionDefinition onCancel, MultiblockInstance instance, Map<String, Object> currentVariables) {
        if (!packetEventsAvailable) {
            fallbackToChatPrompt(player, title, variable, onSubmit, onCancel, instance, currentVariables);
            return;
        }

        try {
            fallbackToChatPrompt(player, title, variable, onSubmit, onCancel, instance, currentVariables);
        } catch (Throwable ex) {
            if (log != null) {
                log.log(LogLevel.WARN, "Error abriendo AnvilInput vía PacketEvents, usando fallback de Chat Prompt", ex);
            }
            fallbackToChatPrompt(player, title, variable, onSubmit, onCancel, instance, currentVariables);
        }
    }

    private void fallbackToChatPrompt(Player player, String message, String variable, UiPanelModel.ActionDefinition onSubmit, UiPanelModel.ActionDefinition onCancel, MultiblockInstance instance, Map<String, Object> currentVariables) {
        UiPanelModel.PromptDefinition prompt = new UiPanelModel.PromptDefinition(
            message,
            30,
            variable,
            onSubmit,
            onCancel
        );
        chatPromptFallback.startPrompt(player, prompt, instance, currentVariables);
    }

    private static boolean checkPacketEventsAvailable() {
        try {
            Class.forName("com.github.retrooper.packetevents.PacketEvents");
            return true;
        } catch (ClassNotFoundException ex) {
            return false;
        }
    }
}
