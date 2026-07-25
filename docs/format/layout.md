# Layout and Distribution

The `layout` key is fundamental in `inventory` type panels. It defines exactly in which "slot" of the graphical interface each item declared in your `items` section will be placed.

The Minecraft slot system starts at `0` (top left) and advances horizontally. In a 3-row inventory, slots range from `0` to `26`.

## `layout` Node Structure

The `layout` node accepts a dictionary where keys can be:
* An integer representing the **Slot**.
* The reserved word `fill` to populate empty spaces.

The corresponding values must be a **list of strings** that reference the keys defined in the `items` section.

### The `fill` Parameter
If you use the word `fill`, the engine will evaluate the provided identifiers and use the first one that exists in your configuration to automatically fill all slots that are **not** explicitly defined by numerical positions.

### Numerical Positions (Slots)
The engine will interpret any numerical key as a Slot. It takes the first valid item from the provided list and places it exactly in that inventory position, overriding whatever was there (including the `fill`).

## Configuration Example

```yaml
type: inventory
title: '&6My Machine'
rows: 3
items:
  background:
    material: GRAY_STAINED_GLASS_PANE
    name: " "
  red:
    material: RED_STAINED_GLASS_PANE
    name: "&cError"
  info:
    material: PAPER
    name: "&eInformation"
layout:
  # Fills the entire inventory with the "background" item.
  fill:
    - background
  # Explicitly places the "info" item in the center slot of the first row (Slot 4).
  4:
    - info
  # Places "red" in the bottom corners (Slots 18 and 26 in a 3-row inventory).
  18:
    - red
  26:
    - red
```

## Conditional Evaluation
The fact that the value is a *list* (`- info`, `- fallback_item`) allows for dynamic systems where, if `info` was not generated (due to a future condition or parsing error), the layout will attempt to render `fallback_item`. Order matters: the first identifier that exists and is valid will be rendered.
