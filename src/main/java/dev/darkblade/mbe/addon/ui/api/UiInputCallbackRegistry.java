package dev.darkblade.mbe.addon.ui.api;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

public interface UiInputCallbackRegistry {
    void registerCallback(String callbackKey, UiInputCallback callback);
    void unregisterCallback(String callbackKey);
    void triggerCallback(String callbackKey, Player player, ItemStack item, Map<String, Object> variables);
}
