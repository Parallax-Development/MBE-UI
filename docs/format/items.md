# Items and Components

The `items` section defines the dictionary of buttons and visual indicators that you can use in your layout. Each key is an internal identifier.

## Main Item Properties

Below are all the fields supported by `UiPanelYamlParser` for creating an item:

### `material` (Required)
The Bukkit/Minecraft material of the item. You can also use `item_type` or `item-type`.  
*Example:* `material: DIAMOND_SWORD`

### `name` (Optional)
The item's Display Name. Supports color codes (e.g., `&c`) and multiblock variables.  
*Example:* `name: "&aStart Button"`

### `lore` (Optional)
A list of text for the item's description. Supports multiblock variables.  
*Example:*
```yaml
lore:
  - "&7Click to start"
  - "&7Progress: {{smelt_progress}}%"
```

### `stack` (Optional)
Item quantity, between 1 and 64.  
*Default:* `1`

### `custom-model-data` (Optional)
Integer value for Resource Pack integrations.  
*Default:* `0`

### `enchantments` (Optional)
List of Bukkit enchantments. (*Requires internal formatter support*).

### Other Visual Rendering Properties
* `attributes` (Boolean): Shows or hides the item's base modifiers (e.g., +7 Damage). Default is `false` (hidden).
* `tooltip` (Boolean): Defines if the tooltip is rendered. Default: `true`.
* `damage` (Integer): Item damage/durability. Default: `0`.
* `leather-color` (String): Color if it's leather armor.
* `armor-trim` (String): Armor trim item setting.
* `potion` / `potion-color` (String): Potion effect or color.
* `banner` (List): Banner pattern configurations.

## Interactive Actions

Items aren't just visual. You can assign actions to them when clicked in the inventory. Any secondary key inside an item that is named `actions`, ends in `-click`, or is named `shift` or `drop`, will be interpreted as a Click Action.

```yaml
items:
  my_button:
    material: STONE
    name: "&aClick me"
    left-click:
      commands:
        - "[console] say Hello World"
    shift-click:
      commands:
        - "[player] spawn"
```

To learn the full syntax of these actions, check out the [Actions (`actions.md`)](actions.md) section.
