# Panel and Item Actions

The UI engine is not coupled with internal multiblock logic. To make changes in the game, `mbe-ui` uses an `ActionDefinition` system.

These definitions allow checking requirements (conditions), executing delegated commands, and triggering interactive text prompts.

## Action Locations

Actions can be defined at the **Panel** level or at the **Item** level.

### Panel Level (Under the `commands` node)
* `open`: Executed when the player opens the menu.
* `close`: Executed when the player closes the inventory.
* `outside`: Executed if the player clicks outside the inventory.

### Item Level
Executed depending on the type of click the player performs:
* `left-click`: Normal left click.
* `right-click`: Normal right click.
* `shift-click`: Shift + Click (Left or Right).
* `drop`: Drop item button (Q).
* `actions`: Fallback (executed if the specific click is not defined).

---

## `ActionDefinition` Structure

An action consists of requirements, commands, failure commands, and optional prompts:

```yaml
left-click:
  requirements:
    - "perm:multiblockengine.admin"
  commands:
    - "[console] say Command executed by server"
    - "[player] me Command executed by user"
    - "[close]"
  fail:
    - "[message] &cYou do not meet the requirements!"
```

### `requirements` (Conditions)
A list of logical checks. If *all* are true, the `commands` block is executed. If *any* is false, it interrupts and executes the `fail` block. Supported checks:
- `perm:<permission>`: Checks player permission.
- `sneaking`: Checks if player is sneaking.
- `var:<key>=<value>`: Checks session/multiblock variable value.

### `commands` (Success Commands)
A list of commands to execute if requirements pass. Tags supported:
- `[console] <cmd>`: Dispatch console command.
- `[player] <cmd>`: Dispatch player command.
- `[msg] <text>` / `[message] <text>`: Send formatted message to player.
- `[actionbar] <text>`: Send actionbar text.
- `[title] <text>` / `[subtitle] <text>`: Send title text.
- `[sound] <SOUND_NAME>`: Play sound effect.

### `fail` (Failure Commands)
Commands executed if `requirements` fail.

---

## Interactive Prompts (`prompt:`)

An action can trigger an interactive text input session (via Chat Prompt or PacketEvents Anvil/Sign GUI):

```yaml
left-click:
  prompt:
    message: "&aEscribe el nuevo nombre en el chat (o 'cancelar'):"
    timeout: 30
    variable: "custom_name"
    on-submit:
      commands:
        - "[msg] &aNombre guardado: %var_custom_name%"
    on-cancel:
      commands:
        - "[msg] &cIngreso cancelado."
```

### Prompt Properties
- `message`: (Optional) Custom prompt instruction sent to the player.
- `timeout`: (Optional) Expiration time in seconds (Default: 30).
- `variable`: (Optional) Session variable name where the player's text response will be stored.
- `on-submit`: Action definition executed upon successful text submission.
- `on-cancel`: Action definition executed if the player types `cancel` or the timeout expires.
