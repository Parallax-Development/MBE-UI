# Panel and Item Actions

The UI engine is not coupled with the internal multiblock logic. To make changes in the game, `mbe-ui` uses an `ActionDefinition` system.

These definitions allow checking requirements (conditions) and executing delegated commands.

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

## `ActionDefinition` Structure

An action consists of three optional lists:

```yaml
left-click:
  requirements:
    - "condition_1"
  commands:
    - "[console] say Command executed by server"
    - "[player] me Command executed by user"
    - "[close]"
  fail:
    - "[message] &cYou do not meet the requirements!"
```

### `requirements` (Conditions)
A list of logical checks. If *all* are true, the `commands` block is executed. If *any* is false, it interrupts and executes the `fail` block.

### `commands` (Success Commands)
A list of commands to execute if the requirements are met (or if there are no requirements).
The internal Action Executor (`UiActionExecutor`) formats the strings using the player's and multiblock's context, and resolves tags in brackets like `[console]`, `[player]`, `[message]`, `[close]` (to close the menu), etc.

### `fail` (Failure Commands)
A list of commands (usually error `[message]`s) to execute if the `requirements` were not met.
