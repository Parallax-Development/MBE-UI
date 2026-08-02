package dev.darkblade.mbe.addon.ui.api;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

@FunctionalInterface
public interface UiInputCallback {
    void handle(Player player, String callbackKey, ItemStack item, Map<String, Object> variables);
}
