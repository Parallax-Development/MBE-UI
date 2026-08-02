# Advanced Inputs & In-Game Exporter

`mbe-ui` includes powerful tools for capturing player input and exporting physical container designs directly into panel YAML configurations.

---

## 1. In-Game Panel Exporter (`/mbeui exportpanel`)

The panel exporter allows admins to design GUIs in-game using chests or barrels and convert their contents directly into valid `mbe-ui` panel YAML definitions.

### Usage
```bash
/mbeui exportpanel <panel_id> [--overwrite | -f]
# Alias:
/mbe ui export <panel_id> [flags]
```

### Workflow
1. Execute `/mbeui exportpanel my_panel` in-game.
2. A 30-second export session is initiated for your player.
3. Right-click any block with an inventory (Single Chest, Double Chest, Barrel, etc.).
4. The engine intercepts the interaction, converts all non-air slots to item keys (`item_0`, `item_13`, etc.), extracts names, lores, stack sizes, enchantments, and custom model data.
5. The generated YAML file is saved asynchronously to:  
   `plugins/MultiBlockEngine/addons/mbe-ui/exports/<panel_id>.yml`

### Overwrite Protection
If `<panel_id>.yml` already exists in `exports/`, the command will abort to prevent accidental data loss. To explicitly replace an existing panel file, append `--overwrite` or `-f`:
```bash
/mbeui exportpanel my_panel --overwrite
```

---

## 2. Advanced Input Systems

`mbe-ui` supports three types of player input channels:

### A. Item Deposit Slots (`type: input`)
Deposit slots allow players to place physical items into specific slots within a locked inventory panel.

```yaml
items:
  coal_input:
    type: input
    material: BARRIER
    name: "&cDepositar Carbón"
    allowed-materials:
      - COAL
      - CHARCOAL
    on-deposit:
      commands:
        - "[msg] &aHas depositado %var_input.coal_input.amount% x %var_input.coal_input.material%"
    on-withdraw:
      commands:
        - "[msg] &cHas retirado el combustible"
```

* **Session Variables**: Upon deposit, session variables are populated automatically:
  - `{{input.<slot_id>.material}}`
  - `{{input.<slot_id>.amount}}`
  - `{{input.<slot_id>.name}}`
* **Safety Mechanism**: When a player closes the GUI, any items remaining in deposit slots are automatically returned to the player's inventory or dropped on the ground.

---

### B. Chat Prompts (`prompt:`)
Prompts temporarily suspend the GUI session and ask the player to enter text via Minecraft chat.

```yaml
items:
  rename_button:
    material: NAME_TAG
    name: "&eCambiar Nombre"
    left-click:
      prompt:
        message: "&aEscribe el nuevo nombre en el chat (o 'cancelar'):"
        timeout: 30
        variable: "structure_name"
        on-submit:
          commands:
            - "[msg] &aNuevo nombre asignado: %var_structure_name%"
        on-cancel:
          commands:
            - "[msg] &cOperación cancelada."
```

---

### C. PacketEvents Anvil & Sign GUIs
When **PacketEvents** is installed on the server, `mbe-ui` automatically leverages high-performance, NMS-free packet listeners to open virtual Anvil or Sign editor interfaces:

- **Anvil GUI**: Captures client rename packets (`WrapperPlayClientNameItem`).
- **Sign GUI**: Captures client sign text edits (`WrapperPlayClientUpdateSign`).
- **Fallback**: If PacketEvents is absent, `mbe-ui` gracefully falls back to Chat Prompts without throwing errors.
