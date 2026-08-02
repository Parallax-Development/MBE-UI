package dev.darkblade.mbe.addon.ui.parser;

import dev.darkblade.mbe.addon.ui.model.UiPanelModel;
import dev.darkblade.mbe.addon.ui.runtime.UiMaterialResolver;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class UiPanelYamlParser {

    public UiPanelModel.PanelDefinition parse(String panelId, YamlConfiguration yaml) {
        Objects.requireNonNull(panelId, "panelId");
        Objects.requireNonNull(yaml, "yaml");
        List<UiPanelModel.ValidationIssue> issues = new ArrayList<>();

        String rawType = readString(yaml, "type", false, issues);
        UiPanelModel.PanelType type = UiPanelModel.PanelType.fromString(rawType);
        if (type == null) {
            issues.add(new UiPanelModel.ValidationIssue("type", "Valor inválido. Valores soportados: inventory, dialog, floodgate"));
        }

        String title = readString(yaml, "title", false, issues);
        String conditions = readString(yaml, "conditions", true, issues);
        String command = readString(yaml, "command", true, issues);
        List<String> aliases = readStringList(yaml, "aliases", true, issues);

        ConfigurationSection commands = yaml.getConfigurationSection("commands");
        UiPanelModel.ActionDefinition openAction = readAction(commands, "open", "commands.open", issues);
        UiPanelModel.ActionDefinition closeAction = readAction(commands, "close", "commands.close", issues);
        UiPanelModel.ActionDefinition outsideAction = readAction(commands, "outside", "commands.outside", issues);

        int updateDelay = readInt(yaml, "update-delay", 0, true, issues);
        if (updateDelay < 0) {
            issues.add(new UiPanelModel.ValidationIssue("update-delay", "Debe ser mayor o igual que 0"));
        }

        ConfigurationSection layoutSection = yaml.getConfigurationSection("layout");
        UiPanelModel.LayoutDefinition layout = readLayout(layoutSection, "layout", issues);

        UiPanelModel.PanelDefinition parsed = null;
        if (type == UiPanelModel.PanelType.INVENTORY) {
            parsed = parseInventory(panelId, title, conditions, command, aliases, openAction, closeAction, outsideAction, updateDelay, yaml, layout, issues);
        } else if (type == UiPanelModel.PanelType.DIALOG) {
            parsed = parseDialog(panelId, title, conditions, command, aliases, openAction, closeAction, outsideAction, updateDelay, yaml, layout, issues);
        } else if (type == UiPanelModel.PanelType.FLOODGATE) {
            parsed = parseFloodgate(panelId, title, conditions, command, aliases, openAction, closeAction, outsideAction, updateDelay, yaml, layout, issues);
        }

        if (!issues.isEmpty()) {
            throw new UiPanelParserException(panelId, issues);
        }
        return parsed;
    }

    private UiPanelModel.InventoryPanelDefinition parseInventory(
        String panelId,
        String title,
        String conditions,
        String command,
        List<String> aliases,
        UiPanelModel.ActionDefinition openAction,
        UiPanelModel.ActionDefinition closeAction,
        UiPanelModel.ActionDefinition outsideAction,
        int updateDelay,
        YamlConfiguration yaml,
        UiPanelModel.LayoutDefinition layout,
        List<UiPanelModel.ValidationIssue> issues
    ) {
        int rows = readInt(yaml, "rows", 1, true, issues);
        if (rows < 1 || rows > 6) {
            issues.add(new UiPanelModel.ValidationIssue("rows", "Debe estar entre 1 y 6"));
        }
        boolean inventoryLock = readBoolean(yaml, "inventory-lock", false, issues);
        String floodgate = readString(yaml, "floodgate", true, issues);
        Map<String, UiPanelModel.ItemDefinition> items = readItems(yaml.getConfigurationSection("items"), issues);
        validateLayoutReferences(layout, items.keySet(), "layout", issues);

        return new UiPanelModel.InventoryPanelDefinition(
            panelId,
            title,
            conditions,
            command,
            aliases,
            openAction,
            closeAction,
            outsideAction,
            updateDelay,
            rows,
            inventoryLock,
            floodgate,
            layout,
            items
        );
    }

    private UiPanelModel.DialogPanelDefinition parseDialog(
        String panelId,
        String title,
        String conditions,
        String command,
        List<String> aliases,
        UiPanelModel.ActionDefinition openAction,
        UiPanelModel.ActionDefinition closeAction,
        UiPanelModel.ActionDefinition outsideAction,
        int updateDelay,
        YamlConfiguration yaml,
        UiPanelModel.LayoutDefinition layout,
        List<UiPanelModel.ValidationIssue> issues
    ) {
        boolean hasExitButton = readBoolean(yaml, "has-exit-button", false, issues);
        boolean escapable = readBoolean(yaml, "escapable", true, issues);
        int columns = readInt(yaml, "columns", 1, true, issues);
        if (columns < 1) {
            issues.add(new UiPanelModel.ValidationIssue("columns", "Debe ser mayor o igual que 1"));
        }
        String floodgate = readString(yaml, "floodgate", true, issues);
        Map<String, UiPanelModel.ComponentDefinition> items = readComponents(yaml.getConfigurationSection("items"), issues);
        validateLayoutReferences(layout, items.keySet(), "layout", issues);

        return new UiPanelModel.DialogPanelDefinition(
            panelId,
            title,
            conditions,
            command,
            aliases,
            openAction,
            closeAction,
            outsideAction,
            updateDelay,
            hasExitButton,
            escapable,
            columns,
            floodgate,
            layout,
            items
        );
    }

    private UiPanelModel.FloodgatePanelDefinition parseFloodgate(
        String panelId,
        String title,
        String conditions,
        String command,
        List<String> aliases,
        UiPanelModel.ActionDefinition openAction,
        UiPanelModel.ActionDefinition closeAction,
        UiPanelModel.ActionDefinition outsideAction,
        int updateDelay,
        YamlConfiguration yaml,
        UiPanelModel.LayoutDefinition layout,
        List<UiPanelModel.ValidationIssue> issues
    ) {
        String floodgateType = readString(yaml, "floodgate-type", false, issues);
        if (floodgateType != null) {
            String normalized = floodgateType.toLowerCase(Locale.ROOT);
            if (!normalized.equals("simple") && !normalized.equals("custom")) {
                issues.add(new UiPanelModel.ValidationIssue("floodgate-type", "Debe ser simple o custom"));
            }
        }
        Map<String, UiPanelModel.ComponentDefinition> items = readComponents(yaml.getConfigurationSection("items"), issues);
        validateLayoutReferences(layout, items.keySet(), "layout", issues);

        return new UiPanelModel.FloodgatePanelDefinition(
            panelId,
            title,
            conditions,
            command,
            aliases,
            openAction,
            closeAction,
            outsideAction,
            updateDelay,
            floodgateType,
            layout,
            items
        );
    }

    private Map<String, UiPanelModel.ItemDefinition> readItems(ConfigurationSection items, List<UiPanelModel.ValidationIssue> issues) {
        if (items == null) {
            issues.add(new UiPanelModel.ValidationIssue("items", "Sección obligatoria ausente"));
            return Map.of();
        }
        Map<String, UiPanelModel.ItemDefinition> out = new LinkedHashMap<>();
        for (String key : items.getKeys(false)) {
            ConfigurationSection section = items.getConfigurationSection(key);
            if (section == null) {
                issues.add(new UiPanelModel.ValidationIssue("items." + key, "Debe ser un objeto YAML"));
                continue;
            }
            out.put(key, readItem(section, "items." + key, issues));
        }
        return out;
    }

    private UiPanelModel.ItemDefinition readItem(ConfigurationSection item, String path, List<UiPanelModel.ValidationIssue> issues) {
        String material = readMaterialExpression(item, path, issues);
        if (material != null && !isValidMaterial(material)) {
            issues.add(new UiPanelModel.ValidationIssue(path + ".material", "Material inválido o no reconocido"));
        }
        String name = readString(item, "name", true, issues, path);
        boolean attributes = readBoolean(item, "attributes", false, issues, path);
        boolean tooltip = readBoolean(item, "tooltip", true, issues, path);
        String tooltipStyle = readString(item, "tooltip-style", true, issues, path);
        int stack = readInt(item, "stack", 1, true, issues, path);
        if (stack < 1) {
            issues.add(new UiPanelModel.ValidationIssue(path + ".stack", "Debe ser mayor o igual que 1"));
        }
        List<String> enchantments = readStringList(item, "enchantments", true, issues, path);
        String animate = readString(item, "animate", true, issues, path);
        String itemModel = readString(item, "item-model", true, issues, path);
        int customModelData = readInt(item, "custom-model-data", 0, true, issues, path);
        int damage = readInt(item, "damage", 0, true, issues, path);
        String leatherColor = readString(item, "leather-color", true, issues, path);
        String armorTrim = readString(item, "armor-trim", true, issues, path);
        String potion = readString(item, "potion", true, issues, path);
        String potionColor = readString(item, "potion-color", true, issues, path);
        List<String> banner = readStringList(item, "banner", true, issues, path);
        List<String> lore = readStringList(item, "lore", true, issues, path);

        String itemType = readString(item, "type", true, issues, path);
        List<String> allowedMaterials = readStringList(item, "allowed-materials", true, issues, path);
        UiPanelModel.ItemDefinition placeholder = null;
        if (item.contains("placeholder")) {
            ConfigurationSection pSec = item.getConfigurationSection("placeholder");
            if (pSec != null) {
                placeholder = readItem(pSec, path + ".placeholder", issues);
            }
        }
        UiPanelModel.ActionDefinition onDeposit = readAction(item, "on-deposit", path + ".on-deposit", issues);
        UiPanelModel.ActionDefinition onWithdraw = readAction(item, "on-withdraw", path + ".on-withdraw", issues);

        UiPanelModel.InputMessagesDefinition messages = null;
        if (item.contains("messages")) {
            ConfigurationSection mSec = item.getConfigurationSection("messages");
            if (mSec != null) {
                String onSuccess = readString(mSec, "on-success", true, issues, path + ".messages");
                String onFail = readString(mSec, "on-fail", true, issues, path + ".messages");
                Map<String, String> customMsgs = new LinkedHashMap<>();
                for (String mKey : mSec.getKeys(false)) {
                    if (!mKey.equals("on-success") && !mKey.equals("on-fail")) {
                        customMsgs.put(mKey, mSec.getString(mKey));
                    }
                }
                messages = new UiPanelModel.InputMessagesDefinition(onSuccess, onFail, customMsgs);
            }
        }

        Map<String, UiPanelModel.ActionDefinition> clickActions = new LinkedHashMap<>();
        for (String key : item.getKeys(false)) {
            String lower = key.toLowerCase(Locale.ROOT);
            if (lower.equals("actions") || lower.endsWith("-click") || lower.equals("drop") || lower.equals("shift")) {
                ConfigurationSection actionSec = item.getConfigurationSection(key);
                if (actionSec == null) {
                    issues.add(new UiPanelModel.ValidationIssue(path + "." + key, "Debe ser un objeto YAML con commands/requirements/fail"));
                    continue;
                }
                clickActions.put(lower, readAction(actionSec, path + "." + key, issues));
            }
        }

        return new UiPanelModel.ItemDefinition(
            material,
            name,
            attributes,
            tooltip,
            tooltipStyle,
            stack,
            enchantments,
            animate,
            itemModel,
            customModelData,
            damage,
            leatherColor,
            armorTrim,
            potion,
            potionColor,
            banner,
            lore,
            clickActions,
            itemType,
            allowedMaterials,
            placeholder,
            onDeposit,
            onWithdraw,
            messages
        );
    }

    private String readMaterialExpression(ConfigurationSection item, String path, List<UiPanelModel.ValidationIssue> issues) {
        String material = readString(item, "material", true, issues, path);
        if (material != null && !material.isBlank()) {
            return material;
        }
        material = readString(item, "item_type", true, issues, path);
        if (material != null && !material.isBlank()) {
            return material;
        }
        material = readString(item, "item-type", true, issues, path);
        if (material != null && !material.isBlank()) {
            return material;
        }
        issues.add(new UiPanelModel.ValidationIssue(path + ".material", "Campo obligatorio ausente (material | item_type | item-type)"));
        return null;
    }

    private Map<String, UiPanelModel.ComponentDefinition> readComponents(ConfigurationSection items, List<UiPanelModel.ValidationIssue> issues) {
        if (items == null) {
            issues.add(new UiPanelModel.ValidationIssue("items", "Sección obligatoria ausente"));
            return Map.of();
        }
        Map<String, UiPanelModel.ComponentDefinition> out = new LinkedHashMap<>();
        for (String key : items.getKeys(false)) {
            ConfigurationSection section = items.getConfigurationSection(key);
            if (section == null) {
                issues.add(new UiPanelModel.ValidationIssue("items." + key, "Debe ser un objeto YAML"));
                continue;
            }
            out.put(key, readComponent(section, "items." + key, issues));
        }
        return out;
    }

    private UiPanelModel.ComponentDefinition readComponent(ConfigurationSection component, String path, List<UiPanelModel.ValidationIssue> issues) {
        String type = readString(component, "type", false, issues, path);
        String name = readString(component, "name", true, issues, path);
        int width = readInt(component, "width", 1, true, issues, path);
        if (width < 1) {
            issues.add(new UiPanelModel.ValidationIssue(path + ".width", "Debe ser mayor o igual que 1"));
        }
        String url = readString(component, "url", true, issues, path);
        String clipboard = readString(component, "clipboard", true, issues, path);
        String tooltip = readString(component, "tooltip", true, issues, path);
        UiPanelModel.ActionDefinition actions = readAction(component, "actions", path + ".actions", issues);

        Map<String, Object> properties = new LinkedHashMap<>();
        for (String key : component.getKeys(false)) {
            if (key.equals("type") || key.equals("name") || key.equals("width") || key.equals("url")
                || key.equals("clipboard") || key.equals("tooltip") || key.equals("actions")) {
                continue;
            }
            properties.put(key, component.get(key));
        }

        return new UiPanelModel.ComponentDefinition(type, name, width, url, clipboard, tooltip, actions, properties);
    }

    private UiPanelModel.LayoutDefinition readLayout(ConfigurationSection section, String path, List<UiPanelModel.ValidationIssue> issues) {
        if (section == null) {
            issues.add(new UiPanelModel.ValidationIssue(path, "Sección obligatoria ausente"));
            return new UiPanelModel.LayoutDefinition(Map.of(), List.of());
        }

        Map<Integer, List<String>> indexed = new LinkedHashMap<>();
        List<String> fill = List.of();
        for (String key : section.getKeys(false)) {
            List<String> values = readStringList(section, key, false, issues, path);
            if ("fill".equalsIgnoreCase(key)) {
                fill = values;
                continue;
            }
            try {
                int slot = Integer.parseInt(key);
                indexed.put(slot, values);
            } catch (NumberFormatException ex) {
                issues.add(new UiPanelModel.ValidationIssue(path + "." + key, "Clave inválida. Debe ser entero o 'fill'"));
            }
        }
        return new UiPanelModel.LayoutDefinition(indexed, fill);
    }

    private void validateLayoutReferences(
        UiPanelModel.LayoutDefinition layout,
        java.util.Set<String> allowedIds,
        String path,
        List<UiPanelModel.ValidationIssue> issues
    ) {
        for (String value : layout.fill()) {
            if (!allowedIds.contains(value)) {
                issues.add(new UiPanelModel.ValidationIssue(path + ".fill", "Referencia desconocida: " + value));
            }
        }
        for (Map.Entry<Integer, List<String>> entry : layout.indexed().entrySet()) {
            for (String value : entry.getValue()) {
                if (!allowedIds.contains(value)) {
                    issues.add(new UiPanelModel.ValidationIssue(path + "." + entry.getKey(), "Referencia desconocida: " + value));
                }
            }
        }
    }

    private UiPanelModel.ActionDefinition readAction(ConfigurationSection parent, String childKey, String path, List<UiPanelModel.ValidationIssue> issues) {
        if (parent == null || !parent.contains(childKey)) {
            return null;
        }
        ConfigurationSection section = parent.getConfigurationSection(childKey);
        if (section == null) {
            issues.add(new UiPanelModel.ValidationIssue(path, "Debe ser un objeto YAML"));
            return null;
        }
        return readAction(section, path, issues);
    }

    private UiPanelModel.ActionDefinition readAction(ConfigurationSection section, String path, List<UiPanelModel.ValidationIssue> issues) {
        List<String> requirements = readStringList(section, "requirements", true, issues, path);
        List<String> commands = readStringList(section, "commands", true, issues, path);
        List<String> fail = readStringList(section, "fail", true, issues, path);
        
        UiPanelModel.PromptDefinition prompt = null;
        if (section.contains("prompt")) {
            ConfigurationSection pSec = section.getConfigurationSection("prompt");
            if (pSec != null) {
                String msg = readString(pSec, "message", true, issues, path + ".prompt");
                int timeout = readInt(pSec, "timeout", 30, true, issues, path + ".prompt");
                String var = readString(pSec, "variable", true, issues, path + ".prompt");
                UiPanelModel.ActionDefinition onSubmit = readAction(pSec, "on-submit", path + ".prompt.on-submit", issues);
                UiPanelModel.ActionDefinition onCancel = readAction(pSec, "on-cancel", path + ".prompt.on-cancel", issues);
                prompt = new UiPanelModel.PromptDefinition(msg, timeout, var, onSubmit, onCancel);
            }
        }

        return new UiPanelModel.ActionDefinition(requirements, commands, fail, prompt);
    }

    private String readString(ConfigurationSection section, String key, boolean optional, List<UiPanelModel.ValidationIssue> issues) {
        return readString(section, key, optional, issues, "");
    }

    private String readString(ConfigurationSection section, String key, boolean optional, List<UiPanelModel.ValidationIssue> issues, String prefix) {
        String path = prefix == null || prefix.isBlank() ? key : prefix + "." + key;
        Object value = section.get(key);
        if (value == null) {
            if (!optional) {
                issues.add(new UiPanelModel.ValidationIssue(path, "Campo obligatorio ausente"));
            }
            return null;
        }
        if (!(value instanceof String s)) {
            issues.add(new UiPanelModel.ValidationIssue(path, "Debe ser texto"));
            return null;
        }
        if (!optional && s.isBlank()) {
            issues.add(new UiPanelModel.ValidationIssue(path, "No puede estar vacío"));
        }
        return s;
    }

    private int readInt(ConfigurationSection section, String key, int defaultValue, boolean optional, List<UiPanelModel.ValidationIssue> issues) {
        return readInt(section, key, defaultValue, optional, issues, "");
    }

    private int readInt(ConfigurationSection section, String key, int defaultValue, boolean optional, List<UiPanelModel.ValidationIssue> issues, String prefix) {
        String path = prefix == null || prefix.isBlank() ? key : prefix + "." + key;
        Object value = section.get(key);
        if (value == null) {
            if (!optional) {
                issues.add(new UiPanelModel.ValidationIssue(path, "Campo obligatorio ausente"));
            }
            return defaultValue;
        }
        if (value instanceof Number n) {
            return n.intValue();
        }
        issues.add(new UiPanelModel.ValidationIssue(path, "Debe ser numérico"));
        return defaultValue;
    }

    private boolean readBoolean(ConfigurationSection section, String key, boolean defaultValue, List<UiPanelModel.ValidationIssue> issues) {
        return readBoolean(section, key, defaultValue, issues, "");
    }

    private boolean readBoolean(ConfigurationSection section, String key, boolean defaultValue, List<UiPanelModel.ValidationIssue> issues, String prefix) {
        String path = prefix == null || prefix.isBlank() ? key : prefix + "." + key;
        Object value = section.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Boolean b) {
            return b;
        }
        issues.add(new UiPanelModel.ValidationIssue(path, "Debe ser booleano"));
        return defaultValue;
    }

    private List<String> readStringList(ConfigurationSection section, String key, boolean optional, List<UiPanelModel.ValidationIssue> issues) {
        return readStringList(section, key, optional, issues, "");
    }

    @SuppressWarnings("unchecked")
    private List<String> readStringList(ConfigurationSection section, String key, boolean optional, List<UiPanelModel.ValidationIssue> issues, String prefix) {
        String path = prefix == null || prefix.isBlank() ? key : prefix + "." + key;
        Object value = section.get(key);
        if (value == null) {
            if (!optional) {
                issues.add(new UiPanelModel.ValidationIssue(path, "Campo obligatorio ausente"));
            }
            return List.of();
        }
        if (value instanceof String s) {
            return List.of(s);
        }
        if (value instanceof List<?> list) {
            List<String> out = new ArrayList<>();
            for (int i = 0; i < list.size(); i++) {
                Object entry = list.get(i);
                if (!(entry instanceof String s)) {
                    issues.add(new UiPanelModel.ValidationIssue(path + "[" + i + "]", "Debe ser texto"));
                    continue;
                }
                out.add(s);
            }
            return out;
        }
        if (value instanceof ConfigurationSection nested) {
            List<String> out = new ArrayList<>();
            for (String nestedKey : nested.getKeys(false)) {
                Object nestedValue = nested.get(nestedKey);
                if (nestedValue instanceof String s) {
                    out.add(s);
                } else if (nestedValue instanceof List<?> inner) {
                    for (Object entry : inner) {
                        if (entry instanceof String s2) {
                            out.add(s2);
                        }
                    }
                }
            }
            return out;
        }
        issues.add(new UiPanelModel.ValidationIssue(path, "Debe ser lista de texto"));
        return List.of();
    }

    private boolean isValidMaterial(String value) {
        return UiMaterialResolver.isValid(value);
    }
}
