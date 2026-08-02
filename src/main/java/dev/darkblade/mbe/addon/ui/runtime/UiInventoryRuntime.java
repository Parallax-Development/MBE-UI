package dev.darkblade.mbe.addon.ui.runtime;

import dev.darkblade.mbe.addon.ui.model.UiPanelModel;
import dev.darkblade.mbe.addon.ui.runtime.UiPanelModelResolver;
import dev.darkblade.mbe.api.compat.InventoryCompatService;
import dev.darkblade.mbe.api.ui.runtime.PanelOpenService;
import dev.darkblade.mbe.core.domain.MultiblockInstance;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class UiInventoryRuntime implements Listener, PanelOpenService {
    private static final org.bukkit.NamespacedKey PDC_IS_PLACEHOLDER = new org.bukkit.NamespacedKey("mbe-ui", "is_placeholder");

    private final UiPanelModelResolver modelResolver;
    private final UiActionExecutor actions;
    private final InventoryCompatService inventoryCompatService;
    private final UiTextFormatter formatter;
    private final UiAddonConfig config;
    private final dev.darkblade.mbe.api.logging.EngineLogger log;
    private final dev.darkblade.mbe.addon.ui.api.UiInputCallbackRegistry callbackRegistry;
    private final Map<UUID, OpenSession> sessionsByPlayer = new ConcurrentHashMap<>();
    private long currentTick = 0;

    public UiInventoryRuntime(UiPanelModelResolver modelResolver, UiActionExecutor actions, InventoryCompatService inventoryCompatService, UiTextFormatter formatter, UiAddonConfig config, dev.darkblade.mbe.api.logging.EngineLogger log, dev.darkblade.mbe.addon.ui.api.UiInputCallbackRegistry callbackRegistry) {
        this.modelResolver = Objects.requireNonNull(modelResolver, "modelResolver");
        this.actions = Objects.requireNonNull(actions, "actions");
        this.inventoryCompatService = Objects.requireNonNull(inventoryCompatService, "inventoryCompatService");
        this.formatter = Objects.requireNonNull(formatter, "formatter");
        this.config = Objects.requireNonNull(config, "config");
        this.log = Objects.requireNonNull(log, "log");
        this.callbackRegistry = callbackRegistry == null ? new dev.darkblade.mbe.addon.ui.api.UiInputCallbackRegistryImpl() : callbackRegistry;
    }

    public UiInventoryRuntime(UiPanelModelResolver modelResolver, UiActionExecutor actions, InventoryCompatService inventoryCompatService, UiTextFormatter formatter, UiAddonConfig config, dev.darkblade.mbe.api.logging.EngineLogger log) {
        this(modelResolver, actions, inventoryCompatService, formatter, config, log, new dev.darkblade.mbe.addon.ui.api.UiInputCallbackRegistryImpl());
    }

    public dev.darkblade.mbe.addon.ui.api.UiInputCallbackRegistry getCallbackRegistry() {
        return callbackRegistry;
    }

    @Override
    public boolean openPanel(Player player, String panelId) {
        return open(player, panelId, null, java.util.Map.of());
    }

    public synchronized boolean open(Player player, String panelId, MultiblockInstance instance, Map<String, Object> variables) {
        log.log(dev.darkblade.mbe.api.logging.LogLevel.TRACE, "[MBE-UI DEBUG] UiInventoryRuntime.open called for panelId: " + panelId, null);
        Optional<UiPanelModel.PanelDefinition> found = modelResolver.get(panelId);
        log.log(dev.darkblade.mbe.api.logging.LogLevel.TRACE, "[MBE-UI DEBUG] modelResolver.get returned empty? " + found.isEmpty(), null);
        if (found.isEmpty()) {
            log.log(dev.darkblade.mbe.api.logging.LogLevel.TRACE, "[MBE-UI DEBUG] Reason for empty: either not in registry, or extractModel failed.", null);
            return false;
        }
        UiPanelModel.PanelDefinition raw = found.get();
        if (!(raw instanceof UiPanelModel.InventoryPanelDefinition panel)) {
            actions.execute(raw.openAction(), player, instance, variables == null ? Map.of() : variables);
            player.sendMessage(formatter.toLegacy(Component.text("Panel " + panelId + " cargado (" + raw.panelType().name().toLowerCase(Locale.ROOT) + "), sin renderer interactivo en esta implementación.", NamedTextColor.YELLOW)));
            return true;
        }

        int size = Math.max(9, panel.rows() * 9);
        String title = panel.title() == null ? "Menu" : panel.title();
        Locale locale = null;
        Inventory inventory = Bukkit.createInventory(player, size, formatter.toLegacy(formatter.parse(title, locale, variables)));

        Map<String, ItemStack> prepared = new HashMap<>();
        for (Map.Entry<String, UiPanelModel.ItemDefinition> entry : panel.items().entrySet()) {
            prepared.put(entry.getKey(), buildItem(entry.getValue(), locale, variables));
        }

        Map<Integer, String> slotMapping = new LinkedHashMap<>();
        applyFill(panel, inventory, prepared, slotMapping);
        applyIndexed(panel, inventory, prepared, slotMapping);

        synchronized (this) {
            sessionsByPlayer.put(player.getUniqueId(), new OpenSession(panelId, panel, inventory, slotMapping, instance, variables == null ? Map.of() : Map.copyOf(variables)));
        }
        player.openInventory(inventory);
        actions.execute(panel.openAction(), player, instance, variables == null ? Map.of() : variables);
        return true;
    }

    public synchronized void clear() {
        sessionsByPlayer.clear();
    }

    public void tick() {
        currentTick++;
        for (Map.Entry<UUID, OpenSession> entry : sessionsByPlayer.entrySet()) {
            UUID playerId = entry.getKey();
            OpenSession session = entry.getValue();
            int delay = session.panel().updateDelay();
            if (delay <= 0) {
                delay = config.defaultUpdateDelay();
            }
            if (delay > 0 && currentTick % delay == 0) {
                repaint(playerId, session);
            }
        }
    }

    private void repaint(UUID playerId, OpenSession session) {
        Player player = Bukkit.getPlayer(playerId);
        if (player == null || !player.isOnline()) {
            return;
        }
        if (session.instance() != null) {
            Map<String, Object> freshVars = new HashMap<>(session.instance().getVariables());
            freshVars.put("state", session.instance().state().name());
            
            Map<String, ItemStack> prepared = new HashMap<>();
            for (Map.Entry<String, UiPanelModel.ItemDefinition> entry : session.panel().items().entrySet()) {
                prepared.put(entry.getKey(), buildItem(entry.getValue(), null, freshVars));
            }
            
            for (Map.Entry<Integer, String> mapping : session.slotMapping().entrySet()) {
                int slot = mapping.getKey();
                String itemKey = mapping.getValue();
                UiPanelModel.ItemDefinition def = session.panel().items().get(itemKey);
                if (def != null && def.isInputSlot()) {
                    continue;
                }
                ItemStack freshItem = prepared.get(itemKey);
                if (freshItem != null) {
                    session.inventory().setItem(slot, freshItem.clone());
                }
            }
        }
    }

    private void applyFill(UiPanelModel.InventoryPanelDefinition panel, Inventory inventory, Map<String, ItemStack> prepared, Map<Integer, String> slotMapping) {
        if (panel.layout().fill().isEmpty()) {
            return;
        }
        String key = firstExisting(panel.layout().fill(), prepared);
        if (key == null) {
            return;
        }
        ItemStack stack = prepared.get(key);
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (inventory.getItem(slot) == null) {
                inventory.setItem(slot, stack.clone());
                slotMapping.put(slot, key);
            }
        }
    }

    private void applyIndexed(UiPanelModel.InventoryPanelDefinition panel, Inventory inventory, Map<String, ItemStack> prepared, Map<Integer, String> slotMapping) {
        for (Map.Entry<Integer, List<String>> entry : panel.layout().indexed().entrySet()) {
            int slot = entry.getKey();
            if (slot < 0 || slot >= inventory.getSize()) {
                continue;
            }
            String key = firstExisting(entry.getValue(), prepared);
            if (key == null) {
                continue;
            }
            inventory.setItem(slot, prepared.get(key).clone());
            slotMapping.put(slot, key);
        }
    }

    private String firstExisting(List<String> candidates, Map<String, ItemStack> prepared) {
        for (String candidate : candidates) {
            if (prepared.containsKey(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private ItemStack buildItem(UiPanelModel.ItemDefinition definition, Locale locale, Map<String, Object> variables) {
        Material material = UiMaterialResolver.resolve(definition.material()).orElse(null);
        if (material == null) {
            material = Material.BARRIER;
        }
        int amount = Math.max(1, Math.min(64, definition.stack()));
        ItemStack stack = new ItemStack(material, amount);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            if (definition.name() != null && !definition.name().isBlank()) {
                meta.setDisplayName(formatter.toLegacy(formatter.parse(definition.name(), locale, variables)));
            }
            if (!definition.lore().isEmpty()) {
                List<String> lore = new ArrayList<>();
                for (String line : definition.lore()) {
                    lore.add(formatter.toLegacy(formatter.parse(line, locale, variables)));
                }
                meta.setLore(lore);
            }
            if (!definition.attributes()) {
                meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            }
            if (definition.isInputSlot()) {
                meta.getPersistentDataContainer().set(PDC_IS_PLACEHOLDER, PersistentDataType.BYTE, (byte) 1);
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private boolean isPlaceholderItem(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return false;
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return false;
        Byte val = meta.getPersistentDataContainer().get(PDC_IS_PLACEHOLDER, PersistentDataType.BYTE);
        return val != null && val == (byte) 1;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        OpenSession session;
        synchronized (this) {
            session = sessionsByPlayer.get(player.getUniqueId());
        }
        if (session == null) {
            return;
        }
        Inventory topInventory = inventoryCompatService == null ? event.getInventory() : inventoryCompatService.topInventory(event);
        if (!session.inventory().equals(topInventory)) {
            return;
        }
        event.setCancelled(session.panel().inventoryLock());

        if (event.getClickedInventory() == null) {
            actions.execute(session.panel().outsideAction(), player, session.instance(), session.variables());
            return;
        }

        // Handle Shift-Click from player inventory into panel input slots
        if (!event.getClickedInventory().equals(session.inventory())) {
            if (event.isShiftClick()) {
                ItemStack shiftedItem = event.getCurrentItem();
                if (shiftedItem != null && !shiftedItem.getType().isAir()) {
                    for (Map.Entry<Integer, String> entry : session.slotMapping().entrySet()) {
                        int inputSlot = entry.getKey();
                        UiPanelModel.ItemDefinition inputDef = session.panel().items().get(entry.getValue());
                        if (inputDef != null && inputDef.isInputSlot()) {
                            String typeName = shiftedItem.getType().name();
                            if (inputDef.allowedMaterials().isEmpty() || inputDef.allowedMaterials().contains(typeName)) {
                                ItemStack slotItem = session.inventory().getItem(inputSlot);
                                if (slotItem == null || slotItem.getType().isAir() || isPlaceholderItem(slotItem)) {
                                    event.setCancelled(true);
                                    session.inventory().setItem(inputSlot, shiftedItem.clone());
                                    event.setCurrentItem(null);
                                    sendSuccessMessage(player, inputDef, shiftedItem, session);
                                    callbackRegistry.triggerCallback("on-success", player, shiftedItem, session.variables());
                                    if (inputDef.onDeposit() != null) {
                                        actions.execute(inputDef.onDeposit(), player, session.instance(), session.variables());
                                    }
                                    return;
                                }
                            }
                        }
                    }
                }
            }
            return;
        }

        int slot = event.getSlot();
        String itemKey = session.slotMapping().get(slot);
        if (itemKey == null) {
            return;
        }
        UiPanelModel.ItemDefinition def = session.panel().items().get(itemKey);
        if (def == null) {
            return;
        }

        if (def.isInputSlot()) {
            ItemStack cursorItem = event.getCursor();
            ItemStack currentSlotItem = session.inventory().getItem(slot);

            // Placing item into input slot
            if (cursorItem != null && !cursorItem.getType().isAir()) {
                String typeName = cursorItem.getType().name();
                if (!def.allowedMaterials().isEmpty() && !def.allowedMaterials().contains(typeName)) {
                    event.setCancelled(true);
                    sendFailMessage(player, def, session);
                    callbackRegistry.triggerCallback("on-fail", player, cursorItem, session.variables());
                    return;
                }

                // Material is allowed! Clear placeholder if present and place item
                if (isPlaceholderItem(currentSlotItem)) {
                    session.inventory().setItem(slot, null);
                }
                event.setCancelled(false);
                sendSuccessMessage(player, def, cursorItem, session);
                callbackRegistry.triggerCallback("on-success", player, cursorItem, session.variables());
                if (def.onDeposit() != null) {
                    actions.execute(def.onDeposit(), player, session.instance(), session.variables());
                }
                return;
            }

            // Withdrawing deposited item from slot
            if (currentSlotItem != null && !currentSlotItem.getType().isAir() && !isPlaceholderItem(currentSlotItem)) {
                if (def.onWithdraw() != null) {
                    actions.execute(def.onWithdraw(), player, session.instance(), session.variables());
                }
                event.setCancelled(false);
                return;
            }

            event.setCancelled(false);
            return;
        }

        String clickKey = mapClick(event.getClick());
        UiPanelModel.ActionDefinition action = def.clickActions().get(clickKey);
        if (action == null) {
            action = def.clickActions().get("actions");
        }
        actions.execute(action, player, session.instance(), session.variables());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        OpenSession removed;
        synchronized (this) {
            removed = sessionsByPlayer.remove(player.getUniqueId());
        }
        if (removed == null) {
            return;
        }
        if (!removed.inventory().equals(event.getInventory())) {
            return;
        }

        for (Map.Entry<Integer, String> entry : removed.slotMapping().entrySet()) {
            int slot = entry.getKey();
            String itemKey = entry.getValue();
            UiPanelModel.ItemDefinition def = removed.panel().items().get(itemKey);
            if (def != null && def.isInputSlot()) {
                ItemStack deposited = removed.inventory().getItem(slot);
                if (deposited != null && !deposited.getType().isAir()) {
                    if (isPlaceholderItem(deposited)) {
                        continue;
                    }
                    removed.inventory().setItem(slot, null);
                    Map<Integer, ItemStack> leftover = player.getInventory().addItem(deposited);
                    for (ItemStack item : leftover.values()) {
                        player.getWorld().dropItemNaturally(player.getLocation(), item);
                    }
                }
            }
        }

        actions.execute(removed.panel().closeAction(), player, removed.instance(), removed.variables());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        OpenSession session;
        synchronized (this) {
            session = sessionsByPlayer.get(player.getUniqueId());
        }
        if (session == null) {
            return;
        }
        Inventory topInventory = inventoryCompatService == null ? event.getInventory() : inventoryCompatService.topInventory(event);
        if (!session.inventory().equals(topInventory)) {
            return;
        }

        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot < session.inventory().getSize()) {
                String itemKey = session.slotMapping().get(rawSlot);
                UiPanelModel.ItemDefinition def = itemKey == null ? null : session.panel().items().get(itemKey);
                if (def == null || !def.isInputSlot()) {
                    if (session.panel().inventoryLock()) {
                        event.setCancelled(true);
                        return;
                    }
                } else {
                    ItemStack dragged = event.getOldCursor();
                    if (dragged != null && !dragged.getType().isAir() && !def.allowedMaterials().isEmpty()) {
                        if (!def.allowedMaterials().contains(dragged.getType().name())) {
                            event.setCancelled(true);
                            sendFailMessage(player, def, session);
                            callbackRegistry.triggerCallback("on-fail", player, dragged, session.variables());
                            return;
                        }
                    }
                    ItemStack slotItem = session.inventory().getItem(rawSlot);
                    if (isPlaceholderItem(slotItem)) {
                        session.inventory().setItem(rawSlot, null);
                    }
                    sendSuccessMessage(player, def, dragged, session);
                    callbackRegistry.triggerCallback("on-success", player, dragged, session.variables());
                }
            }
        }
    }

    private void sendSuccessMessage(Player player, UiPanelModel.ItemDefinition def, ItemStack item, OpenSession session) {
        if (def != null && def.messages() != null && def.messages().onSuccess() != null && !def.messages().onSuccess().isBlank()) {
            Map<String, Object> vars = new HashMap<>(session.variables());
            if (item != null) {
                vars.put("item_material", item.getType().name());
                vars.put("item_amount", item.getAmount());
                if (item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
                    vars.put("item_name", item.getItemMeta().getDisplayName());
                } else {
                    vars.put("item_name", item.getType().name());
                }
            }
            player.sendMessage(formatter.toLegacy(formatter.parse(def.messages().onSuccess(), null, vars)));
        }
    }

    private void sendFailMessage(Player player, UiPanelModel.ItemDefinition def, OpenSession session) {
        if (def != null && def.messages() != null && def.messages().onFail() != null && !def.messages().onFail().isBlank()) {
            player.sendMessage(formatter.toLegacy(formatter.parse(def.messages().onFail(), null, session.variables())));
        }
    }

    private String mapClick(ClickType clickType) {
        if (clickType == null) {
            return "left-click";
        }
        if (clickType.isLeftClick()) {
            return "left-click";
        }
        if (clickType.isRightClick()) {
            return "right-click";
        }
        if (clickType == ClickType.MIDDLE) {
            return "middle-click";
        }
        if (clickType == ClickType.DROP || clickType == ClickType.CONTROL_DROP) {
            return "drop";
        }
        if (clickType.name().toLowerCase(Locale.ROOT).contains("shift")) {
            return "shift";
        }
        return "left-click";
    }

    private record OpenSession(
        String panelId,
        UiPanelModel.InventoryPanelDefinition panel,
        Inventory inventory,
        Map<Integer, String> slotMapping,
        MultiblockInstance instance,
        Map<String, Object> variables
    ) {
    }
}
