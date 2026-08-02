package dev.darkblade.mbe.addon.ui.model;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class UiPanelModel {

    private UiPanelModel() {
    }

    public enum PanelType {
        INVENTORY,
        DIALOG,
        FLOODGATE;

        public static PanelType fromString(String raw) {
            if (raw == null) {
                return null;
            }
            return switch (raw.trim().toLowerCase()) {
                case "inventory" -> INVENTORY;
                case "dialog" -> DIALOG;
                case "floodgate" -> FLOODGATE;
                default -> null;
            };
        }
    }

    public record PromptDefinition(
        String message,
        int timeout,
        String variable,
        ActionDefinition onSubmit,
        ActionDefinition onCancel
    ) {}

    public record ActionDefinition(
        List<String> requirements,
        List<String> commands,
        List<String> fail,
        PromptDefinition prompt
    ) {
        public ActionDefinition(List<String> requirements, List<String> commands, List<String> fail) {
            this(requirements, commands, fail, null);
        }

        public ActionDefinition {
            requirements = requirements == null ? List.of() : List.copyOf(requirements);
            commands = commands == null ? List.of() : List.copyOf(commands);
            fail = fail == null ? List.of() : List.copyOf(fail);
        }

        public boolean isEmpty() {
            return requirements.isEmpty() && commands.isEmpty() && fail.isEmpty() && prompt == null;
        }
    }

    public record LayoutDefinition(
        Map<Integer, List<String>> indexed,
        List<String> fill
    ) {
        public LayoutDefinition {
            indexed = indexed == null ? Map.of() : Map.copyOf(indexed);
            fill = fill == null ? List.of() : List.copyOf(fill);
        }
    }

    public interface PanelDefinition {
        String id();
        PanelType panelType();
        String title();
        String conditions();
        String command();
        List<String> aliases();
        ActionDefinition openAction();
        ActionDefinition closeAction();
        ActionDefinition outsideAction();
        int updateDelay();
    }

    public record InventoryPanelDefinition(
        String id,
        String title,
        String conditions,
        String command,
        List<String> aliases,
        ActionDefinition openAction,
        ActionDefinition closeAction,
        ActionDefinition outsideAction,
        int updateDelay,
        int rows,
        boolean inventoryLock,
        String floodgate,
        LayoutDefinition layout,
        Map<String, ItemDefinition> items
    ) implements PanelDefinition {
        @Override
        public PanelType panelType() {
            return PanelType.INVENTORY;
        }

        public InventoryPanelDefinition {
            aliases = aliases == null ? List.of() : List.copyOf(aliases);
            items = items == null ? Map.of() : Map.copyOf(items);
            Objects.requireNonNull(layout, "layout");
        }
    }

    public record DialogPanelDefinition(
        String id,
        String title,
        String conditions,
        String command,
        List<String> aliases,
        ActionDefinition openAction,
        ActionDefinition closeAction,
        ActionDefinition outsideAction,
        int updateDelay,
        boolean hasExitButton,
        boolean escapable,
        int columns,
        String floodgate,
        LayoutDefinition layout,
        Map<String, ComponentDefinition> items
    ) implements PanelDefinition {
        @Override
        public PanelType panelType() {
            return PanelType.DIALOG;
        }

        public DialogPanelDefinition {
            aliases = aliases == null ? List.of() : List.copyOf(aliases);
            items = items == null ? Map.of() : Map.copyOf(items);
            Objects.requireNonNull(layout, "layout");
        }
    }

    public record FloodgatePanelDefinition(
        String id,
        String title,
        String conditions,
        String command,
        List<String> aliases,
        ActionDefinition openAction,
        ActionDefinition closeAction,
        ActionDefinition outsideAction,
        int updateDelay,
        String floodgateType,
        LayoutDefinition layout,
        Map<String, ComponentDefinition> items
    ) implements PanelDefinition {
        @Override
        public PanelType panelType() {
            return PanelType.FLOODGATE;
        }

        public FloodgatePanelDefinition {
            aliases = aliases == null ? List.of() : List.copyOf(aliases);
            items = items == null ? Map.of() : Map.copyOf(items);
            Objects.requireNonNull(layout, "layout");
        }
    }

    public record InputMessagesDefinition(
        String onSuccess,
        String onFail,
        Map<String, String> customMessages
    ) {
        public InputMessagesDefinition {
            customMessages = customMessages == null ? Map.of() : Map.copyOf(customMessages);
        }
    }

    public record ItemDefinition(
        String material,
        String name,
        boolean attributes,
        boolean tooltip,
        String tooltipStyle,
        int stack,
        List<String> enchantments,
        String animate,
        String itemModel,
        int customModelData,
        int damage,
        String leatherColor,
        String armorTrim,
        String potion,
        String potionColor,
        List<String> banner,
        List<String> lore,
        Map<String, ActionDefinition> clickActions,
        String type,
        List<String> allowedMaterials,
        ItemDefinition placeholder,
        ActionDefinition onDeposit,
        ActionDefinition onWithdraw,
        InputMessagesDefinition messages
    ) {
        public ItemDefinition(
            String material,
            String name,
            boolean attributes,
            boolean tooltip,
            String tooltipStyle,
            int stack,
            List<String> enchantments,
            String animate,
            String itemModel,
            int customModelData,
            int damage,
            String leatherColor,
            String armorTrim,
            String potion,
            String potionColor,
            List<String> banner,
            List<String> lore,
            Map<String, ActionDefinition> clickActions,
            String type,
            List<String> allowedMaterials,
            ItemDefinition placeholder,
            ActionDefinition onDeposit,
            ActionDefinition onWithdraw
        ) {
            this(material, name, attributes, tooltip, tooltipStyle, stack, enchantments, animate, itemModel,
                 customModelData, damage, leatherColor, armorTrim, potion, potionColor, banner, lore,
                 clickActions, type, allowedMaterials, placeholder, onDeposit, onWithdraw, null);
        }

        public ItemDefinition(
            String material,
            String name,
            boolean attributes,
            boolean tooltip,
            String tooltipStyle,
            int stack,
            List<String> enchantments,
            String animate,
            String itemModel,
            int customModelData,
            int damage,
            String leatherColor,
            String armorTrim,
            String potion,
            String potionColor,
            List<String> banner,
            List<String> lore,
            Map<String, ActionDefinition> clickActions
        ) {
            this(material, name, attributes, tooltip, tooltipStyle, stack, enchantments, animate, itemModel,
                 customModelData, damage, leatherColor, armorTrim, potion, potionColor, banner, lore,
                 clickActions, null, List.of(), null, null, null, null);
        }

        public ItemDefinition {
            enchantments = enchantments == null ? List.of() : List.copyOf(enchantments);
            banner = banner == null ? List.of() : List.copyOf(banner);
            lore = lore == null ? List.of() : List.copyOf(lore);
            clickActions = clickActions == null ? Map.of() : Map.copyOf(clickActions);
            allowedMaterials = allowedMaterials == null ? List.of() : List.copyOf(allowedMaterials);
        }

        public boolean isInputSlot() {
            return "input".equalsIgnoreCase(type);
        }
    }

    public record ComponentDefinition(
        String type,
        String name,
        int width,
        String url,
        String clipboard,
        String tooltip,
        ActionDefinition actions,
        Map<String, Object> properties
    ) {
        public ComponentDefinition {
            properties = properties == null ? Map.of() : Map.copyOf(properties);
        }
    }

    public record ValidationIssue(
        String path,
        String message
    ) {
    }
}
