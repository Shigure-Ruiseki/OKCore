# OKCore Documentation

## About

Standalone core mod/library for Minecraft 1.7.10. OKCore is designed to be reused by other mods and modpacks without being tied to a specific mod ecosystem.

## Requirements

- Minecraft `1.7.10`
- Forge `10.13.4.1614`
- [GTNHLib](https://github.com/GTNewHorizons/GTNHLib) `>= 0.12.32`

Optional integrations include Controlling, Waila, NEI, ModularUI, Baubles-Expanded, EnderIO, Botania, TConstruct, ThermalFoundation, MineFactory Reloaded, Mekanism, Big Reactors, Actually Additions, and Draconic Evolution.

## Features

### Datapacks, recipes, and tags

- Load data from world datapacks and mod jars.
- Shaped, shapeless, smelting, custom-output, conditional, NBT, tag, and ore-dictionary recipe support.
- Typed recipe manager, matcher, database, serializers, `ResourceKey`, and `TagKey` APIs.
- Server-to-client recipe and tag synchronization.
- Datapack list, enable, disable, and reload commands.

See [Datapacks, Recipes, and Tags](docs/datapack-recipes-tags.md) for the full guide.

### Events

- Datapack/reload and recipe registration/update events.
- Generic capability attachment events.
- Player interaction, entity, climbing, ghast targeting, XP, and level events.
- GUI, slot, tooltip, item-render, keyboard, mouse, and resource-reload events.
- `OKHooks` and `OKEventFactory` for event dispatch and capability gathering.

See [Events](docs/events.md) for the full guide.

### Capabilities

- Capability injection for entities, item stacks, chunks, and tile entities.
- Basic and side-aware capability resolvers.
- Capability constructor/provider registration for mod compatibility.

See [Capabilities](docs/capabilities.md) for the full guide.

### NBT and persistence

- `NBTPersist` serialization for objects and components.
- NBT providers for tile entities and world saved data.
- World storage, global counters, dirty tracking, and tile-entity storage helpers.

See [NBT and Persistence](docs/nbt-persistence.md) for the full guide.

### Networking

- `PacketBase`, `PacketHandler`, `PacketCodec`, and `ExtendedBuffer`.
- Typed/field-based serialization.
- Packets for config, recipe/tag sync, GUI, permissions, cooldowns, sounds, and item/entity interaction.

### Configuration

- Forge config handler and property framework.
- Extended configuration for blocks, items, fluids, entities, mobs, potions, recipes, GUIs, and capabilities.
- Property callbacks and Forge config GUI support.

### Registries and block states

- Deferred Forge registration with `DeferredRegister`, `RegistryObject`, and `RegistryBuilder`.
- Central registry management through `ForgeRegistryManager`.
- Block-state definitions and property access through GTNHLib's public `api.blockstate` API.
- Metadata-backed and contextual properties using GTNHLib `BlockStates`, `BlockState`, and `ContextualState`.
- Block-state model selection using GTNHLib state values.

OKCore's block base classes implement GTNHLib's `IBlockWithProperties`. Define block properties by overriding `defineProperties(PropertyDefinition.Builder)` and adding `MetaProperty`, `SavedProperty`, or `ContextualProperty` instances. Read and update world states with `BlockStates.getState`, `BlockStates.getValue`, and `BlockStates.setValue`; model code receives `ContextualState` so world-dependent values are available during selection.

`SavedProperty` requires a GTNHLib storage provider (Palettized). OKCore no longer uses ChunkAPI and does not register its own saved-property storage. Blocks that only use metadata-backed or contextual properties do not need that provider. GTNHLib also supplies the `/blockstate` inspection/edit command.

Block placement customization is exposed through `IBlockStatePlacement#getStateForPlacement`. The method returns GTNHLib's `BlockState`; `ItemBlockMetadata` applies it with `BlockStates.setState` before invoking the normal placement callbacks. Override the method on a block to construct a placement state with `BlockState#with`.

GTNHLib owns block model loading and state-to-model selection through `BlockModels` and its model registry. OKCore retains a separate `ItemModelRegistry` only for its custom item-definition pipeline.

### GUI, client, and items

- ModularUI components, slots, and synchronized item/fluid values.
- Item transfer, fluid containers, buckets, cooldowns, and weighted stacks.
- Particles, renderers, model properties, textures, tooltips, and resource reload helpers.
- Living-entity renderer layer API through `ILayerRenderer` and `IRenderLivingBase`, including automatic registration through `AttackLayerRendererEvent`. `RenderLayerEvent` is posted before each layer invocation and can be canceled to skip that layer for the current render; vanilla equipped-item rendering is suppressed only when an OKCore replacement layer is installed for the corresponding equipment slot.
- Optional NEI/Waila/client compatibility.

See [Living Entity Layer Rendering](docs/layer-rendering.md) for implementing layers, registering them through the renderer event, attaching/removing them directly, render parameters, and brightness handling.

### World generation and JSON

- Retro-generation registry.
- Extended minable and gas-pocket generators.
- JSON readers/writers for block, item, and fluid materials.

### Commands and utilities

- Brigadier command base through `CommandMod`.
- `/okcore datapack ...` management commands.
- `/blockstate get [property]` and `/blockstate set <property> <value>` through GTNHLib.
- Helpers for crafting, smelting, inventory, language, Minecraft, NBT, and world operations.

## Package overview

```text
ruiseki.okcore/
├── capabilities/  client/       command/       config/
├── data/          event/        helper/        init/
├── item/          json/         mixins/        modcompat/
├── network/       persist/      recipe/        registries/
├── tag/           tileentity/   tracking/      world/
```

## Related files

- [README](README.md)
- [Events guide](docs/events.md)
- [Datapacks, Recipes, and Tags guide](docs/datapack-recipes-tags.md)
- [Capabilities guide](docs/capabilities.md)
- [NBT and Persistence guide](docs/nbt-persistence.md)
- [Living Entity Layer Rendering guide](docs/layer-rendering.md)
- [License](LICENSE)
