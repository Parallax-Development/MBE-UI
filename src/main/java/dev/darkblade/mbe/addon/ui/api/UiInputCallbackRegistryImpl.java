package dev.darkblade.mbe.addon.ui.api;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public final class UiInputCallbackRegistryImpl implements UiInputCallbackRegistry {

    private final Map<String, UiInputCallback> callbacks = new ConcurrentHashMap<>();

    @Override
    public void registerCallback(String callbackKey, UiInputCallback callback) {
        Objects.requireNonNull(callbackKey, "callbackKey");
        Objects.requireNonNull(callback, "callback");
        callbacks.put(callbackKey.toLowerCase(java.util.Locale.ROOT), callback);
    }

    @Override
    public void unregisterCallback(String callbackKey) {
        if (callbackKey != null) {
            callbacks.remove(callbackKey.toLowerCase(java.util.Locale.ROOT));
        }
    }

    @Override
    public void triggerCallback(String callbackKey, Player player, ItemStack item, Map<String, Object> variables) {
        if (callbackKey == null || player == null) return;
        UiInputCallback cb = callbacks.get(callbackKey.toLowerCase(java.util.Locale.ROOT));
        if (cb != null) {
            cb.handle(player, callbackKey, item, variables);
        }
    }
}
