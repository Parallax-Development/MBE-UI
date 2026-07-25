# MultiBlockEngine UI (mbe-ui)

Welcome to the official `mbe-ui` documentation. This addon provides a dynamic and interactive graphical system configured entirely via YAML files.

Its design is completely decoupled from domain logic (panels contain zero machine business logic). This allows server owners to configure visual menus using pure configuration, dynamic placeholders, and a user-friendly format.

## Panel Types

The UI engine supports 3 main panel types, each tailored to different needs:

1. **Inventory**: A traditional Minecraft inventory with an interactive item grid. Ideal for displaying machine states, progress, or collecting outputs.
2. **Dialog**: Panels focused on chat or text interactions. (*Requires base engine support*).
3. **Floodgate**: Specific forms for Bedrock clients (Geyser/Floodgate).

## Documentation Structure

We have divided the documentation into specific modules to make reading and panel creation easier:

* [**Layouts (`layout.md`)**](./format/layout.md): Learn how to use the indexed position and auto-fill system to place your items in the visual grid.
* [**Items (`items.md`)**](./format/items.md): Comprehensive documentation on item properties (material, lore, enchantments, stack, model data, tooltip, etc).
* [**Actions (`actions.md`)**](./format/actions.md): Define what happens when a player opens, closes, or clicks items (executing commands, checking requirements, if/else actions).
* [**Bindings and Variables (`bindings_and_variables.md`)**](./format/bindings_and_variables.md): Discover how to inject real-time multiblock state variables directly into your item names or lore (e.g., `{{energy}}`, `{{smelt_progress}}`).

## Where to place your Panels

The panel YAML configuration files must be located in the following folder:
`plugins/MultiBlockEngine/addons/mbe-ui/panels/`

Once added, you can reload them in-game using:
`/mbeui reload`
