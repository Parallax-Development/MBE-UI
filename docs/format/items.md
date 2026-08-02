# Items and Components

The `items` section defines the dictionary of buttons, visual indicators, and deposit input slots that you can use in your layout. Each key is an internal identifier.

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
List of Bukkit enchantments (e.g., `sharpness:5`, `unbreaking:3`).

### Other Visual Rendering Properties
* `attributes` (Boolean): Shows or hides the item's base modifiers (e.g., +7 Damage). Default is `false` (hidden).
* `tooltip` (Boolean): Defines if the tooltip is rendered. Default: `true`.
* `damage` (Integer): Item damage/durability. Default: `0`.
* `leather-color` (String): Color if it's leather armor.
* `armor-trim` (String): Armor trim item setting.
* `potion` / `potion-color` (String): Potion effect or color.
* `banner` (List): Banner pattern configurations.

---

## Item Deposit Slots (`type: input`)

Items can also be configured as **unlocked deposit slots** where players can place or withdraw items while `inventory-lock: true` remains active for the rest of the GUI.

### Input Properties

* `type`: Set to `input` to mark this item key as a deposit slot.
* `allowed-materials`: (Optional) List of allowed Bukkit material names for insertion.
* `placeholder`: (Optional) Background item definition rendered when the slot is empty.
* `on-deposit`: (Optional) Action block executed when a player places an item into the slot.
* `on-withdraw`: (Optional) Action block executed when a player removes an item from the slot.

```yaml
items:
  fuel_slot:
    type: input
    material: BARRIER
    name: "&cColoca Carbón Aquí"
    allowed-materials:
      - COAL
      - CHARCOAL
    on-deposit:
      commands:
        - "[msg] &aCombustible colocado!"
    on-withdraw:
      commands:
        - "[msg] &cCombustible retirado!"
```

*Note: When a player closes the GUI, any items remaining in deposit slots are automatically returned to their inventory or dropped on the ground if their inventory is full.*

---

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
