# MultiBlockEngine UI (mbe-ui)

Welcome to the official `mbe-ui` documentation. This addon provides a dynamic, interactive, and extensible graphical UI system configured entirely via YAML files.

Its design is completely decoupled from domain logic (panels contain zero machine business logic). This allows server owners to configure visual menus using pure configuration, dynamic placeholders, input slots, chat prompts, and user-friendly tools.

## Panel Types & Features

The UI engine supports 3 main panel types and advanced interaction tools:

1. **Inventory**: A traditional Minecraft inventory with an interactive item grid. Ideal for displaying machine states, progress, or collecting outputs.
2. **Dialog**: Panels focused on chat or text interactions.
3. **Floodgate**: Specific forms for Bedrock clients (Geyser/Floodgate).
4. **In-Game Panel Exporter**: Allows admins to design container inventories in-game (chests, double chests, barrels) and export them directly into YAML configuration files using `/mbeui exportpanel <panel_id>`.
5. **Advanced Input System**: Supports item deposit slots (`type: input`), interactive Chat Prompts, and NMS-free PacketEvents Anvil & Sign GUIs.

## Documentation Structure

We have divided the documentation into specific modules to make reading and panel creation easier:

* [**Layouts (`layout.md`)**](./format/layout.md): Learn how to use the indexed position and auto-fill system to place your items in the visual grid.
* [**Items & Input Slots (`items.md`)**](./format/items.md): Comprehensive documentation on item properties and deposit input slots (`type: input`, `allowed-materials`, `placeholder`).
* [**Actions & Prompts (`actions.md`)**](./format/actions.md): Define what happens when a player opens, closes, or clicks items, including `prompt:` chat/GUI input definitions.
* [**Advanced Inputs & Exporter (`inputs.md`)**](./format/inputs.md): Detailed guide on deposit slots, chat prompts, PacketEvents Anvil/Sign GUIs, and in-game panel export commands.
* [**Bindings and Variables (`bindings_and_variables.md`)**](./format/bindings_and_variables.md): Discover how to inject real-time multiblock state variables directly into your item names or lore (e.g., `{{energy}}`, `{{smelt_progress}}`).

## Where to place your Panels

The panel YAML configuration files must be located in the following folder:
`plugins/MultiBlockEngine/addons/mbe-ui/panels/`

Exported panels generated via command end up in:
`plugins/MultiBlockEngine/addons/mbe-ui/exports/`

Once added or exported, you can reload them in-game using:
`/mbeui reload`
