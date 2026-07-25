# Bindings and Dynamic Variables

The greatest power of `mbe-ui` lies in its ability to render the engine's real-time state. When a panel is bound to a Multiblock instance in the world, the menu gains access to that instance's internal variables.

## Variable Placeholders

Inside your panel configurations (in attributes like `name` or `lore`), you can use the `{{variable}}` syntax to inject multiblock data directly into the GUI.

For example, if your `mbe-electrics` addon saves the `energy` and `max_energy` variables in the instance, you can declare them like this:

```yaml
items:
  status:
    material: LAVA_BUCKET
    name: '&cStatus'
    lore:
      - '&7Current energy: &e{{energy}} RF'
      - '&7Capacity: &6{{max_energy}} RF'
```
When a player opens the panel, the engine will pass the variables to `UiTextFormatter`, which will process the placeholders and display values like `Current energy: 500 RF`.

## How to bind a Panel (`global-bindings.yml`)

For the server to know which panel corresponds to each multiblock, `mbe-ui` provides a `global-bindings.yml` file.

### File Structure

```yaml
mbe-electrics:coal_generator:
  enabled: true
  panel: "coal_generator"
  trigger: "click"
```

The engine will read this configuration and automatically subscribe to the multiblock creation event. When it detects the formation of `mbe-electrics:coal_generator`, it will bind it on disk with the `coal_generator.yml` file from the `panels/` folder. Likewise, if the `trigger` is `"click"`, the player will open the menu simply by right-clicking on the machine's controller.

> **Note for Developers:** Addons can also call `PanelBindingLinkService.linkPanelToBlock(panelId, block, trigger)` directly from their Java code to register these bindings without user intervention.
