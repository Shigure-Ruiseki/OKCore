# Datapacks, Recipes, and Tags

This guide explains how to provide data to OKCore through datapacks and how to read the loaded recipes and tags from Java code.

## Contents

- [Pack layout](#pack-layout)
- [Where packs are loaded from](#where-packs-are-loaded-from)
- [Datapack lifecycle](#datapack-lifecycle)
- [Datapack commands](#datapack-commands)
- [Recipe JSON](#recipe-json)
- [Recipe ingredients](#recipe-ingredients)
- [Conditional recipes](#conditional-recipes)
- [Reading recipes from Java](#reading-recipes-from-java)
- [Tag JSON](#tag-json)
- [Reading tags from Java](#reading-tags-from-java)
- [Custom reload listeners](#custom-reload-listeners)
- [Common mistakes](#common-mistakes)

## Pack layout

Every folder/zip datapack must contain `pack.mcmeta` and a `data` directory:

```text
my_pack/
├── pack.mcmeta
└── data/
    └── mymod/
        ├── recipes/
        │   └── example.json
        └── tags/
            └── item/
                └── example_items.json
```

The namespace is the directory directly below `data`. A recipe at `data/mymod/recipes/example.json` has the ID `mymod:example`.

Minimal `pack.mcmeta`:

```json
{
  "pack": {
    "pack_format": 64,
    "description": "My OKCore data pack"
  }
}
```

The same `data/<namespace>/...` layout can be packaged inside a mod jar. A mod jar datapack must include `pack.mcmeta`; OKCore skips a jar that has `data` but no `pack.mcmeta`.

## Where packs are loaded from

OKCore scans:

- `<world>/datapacks/` on a dedicated server.
- The single-player/LAN save datapack directory.
- The game-level `datapacks/` directory for single-player/LAN.
- `data/` inside loaded mod jars.

Only folders directly inside a scanned datapacks directory are treated as packs. A folder/zip pack must be enabled before its data is loaded. Mod-jar datapacks are always available and cannot be disabled with the command.

## Datapack lifecycle

When the server starts or `/okcore datapack reload` is executed, OKCore:

1. Scans mod jars and world datapack folders.
2. Loads tags.
3. Creates the recipe condition context from the loaded tags.
4. Loads recipes.
5. Runs registered external reload listeners.
6. Synchronizes recipe and tag data to clients.

Recipe and tag data is server-authoritative. Client code should refresh derived caches after synchronization instead of assuming that its old data is still valid.

## Datapack commands

All commands require permission level `2`:

```text
/okcore datapack list
/okcore datapack list enabled
/okcore datapack list available
/okcore datapack enable <name>
/okcore datapack disable <name>
/okcore datapack reload
```

`enable` and `disable` save the disabled-pack configuration. Enabling or disabling a pack may require `reload` before its content is applied.

## Recipe JSON

OKCore registers the standard crafting and furnace recipe types, including:

- `minecraft:crafting_shaped`
- `minecraft:crafting_shapeless`
- `minecraft:smelting`

### Shapeless crafting

```json
{
  "type": "minecraft:crafting_shapeless",
  "ingredients": [
    { "item": "minecraft:iron_ingot" },
    { "tag": "minecraft:planks" }
  ],
  "result": {
    "item": "mymod:iron_component",
    "count": 1
  }
}
```

### Shaped crafting

```json
{
  "type": "minecraft:crafting_shaped",
  "pattern": [
    "III",
    " P ",
    " P "
  ],
  "key": {
    "I": { "item": "minecraft:iron_ingot" },
    "P": { "tag": "minecraft:planks" }
  },
  "result": {
    "item": "mymod:iron_tool",
    "count": 1
  }
}
```

### Furnace cooking

```json
{
  "type": "minecraft:smelting",
  "ingredient": { "item": "mymod:raw_component" },
  "result": "mymod:component",
  "experience": 0.5,
  "cookingtime": 200
}
```

Recipe IDs are the resource path, not the filename alone. For example, `data/mymod/recipes/iron_tool.json` becomes `mymod:iron_tool`.

## Recipe ingredients

An ingredient can be:

```json
{ "item": "mymod:item" }
```

```json
{ "item": "mymod:item", "data": 2 }
```

```json
{ "tag": "mymod:items" }
```

```json
{ "ore": "ingotCopper" }
```

An ingredient array represents alternatives:

```json
[
  { "item": "mymod:item_a" },
  { "item": "mymod:item_b" }
]
```

OKCore also supports custom ingredient serializers registered through `RecipeRegistry`. Custom serializers must be available on both sides because ingredients are synchronized over the network.

## Conditional recipes

Recipes may contain Forge condition objects. A common example is loading a recipe only when another mod is present:

```json
{
  "conditions": [
    {
      "type": "forge:mod_loaded",
      "modid": "mymod"
    }
  ],
  "type": "minecraft:crafting_shapeless",
  "ingredients": [
    { "item": "okcore:bucket_xpjuice" }
  ],
  "result": {
    "item": "mymod:filled_bucket"
  }
}
```

If the conditions are not met, OKCore skips the recipe and logs that it was not loaded. Conditions are evaluated after tags have been loaded.

## Reading recipes from Java

Use the singleton recipe manager after data has been loaded:

```java
RecipeManager manager = RecipeManager.getManager();

Optional<? extends IRecipeOK<?>> recipe = manager.byKey(
    new ResourceLocation("mymod:iron_tool"));

Collection<IRecipeOK<?>> allRecipes = manager.getRecipes();
```

For a typed inventory lookup, use the recipe type and `getRecipeFor(...)`/`getRecipesFor(...)`. Do not cache recipe objects permanently across a datapack reload; rebuild caches when `RecipesUpdatedEvent` is received on the client.

## Tag JSON

An item tag is stored under `data/<namespace>/tags/item/`:

```json
{
  "values": [
    "mymod:item_a",
    "mymod:item_b",
    "minecraft:iron_ingot"
  ]
}
```

The file above creates `mymod:items` when saved as `data/mymod/tags/item/items.json`.

The same pattern is used for block tags:

```text
data/mymod/tags/block/machine_blocks.json
```

OKCore also supports metadata variants in its internal tag representation. Use the tag value syntax already used by the target project/mod when a specific metadata variant or wildcard is required; verify the result with the tag manager rather than assuming every vanilla 1.13+ tag feature exists on 1.7.10.

## Reading tags from Java

Create a typed key using the registry and tag resource location:

```java
TagKey<Item> tag = TagKey.create(
    Registries.ITEM,
    new ResourceLocation("mymod:items"));

TagManager manager = TagManager.getManager();
boolean contains = manager.hasTag(
    Registries.ITEM,
    new ResourceLocation("mymod:item_a"),
    0,
    tag);
```

Useful manager methods include:

- `getEntries(tag)` for the flattened string entries.
- `getPackedMembers(tag)` for packed item/block members.
- `getNamedMembers(tag)` for named registry members.
- `getTags(registry, id, meta)` for all matching tags of an entry.
- `replaceTags(...)` on the client when applying server synchronization.

Use a tag key with the matching registry. An item tag and a block tag with the same textual name are different tags.

## Custom reload listeners

Mods can participate in the OKCore reload pipeline by listening for `AddReloadListenerEvent` and adding a `PreparableReloadListener`:

```java
@SubscribeEvent
public void addReloadListener(AddReloadListenerEvent event) {
    event.addListener(new MyDataReloadListener());
}
```

The listener should prepare data asynchronously and publish its completed snapshot only after the reload future finishes. Keep server data separate from client-only state and handle reload failures without leaving a partially updated cache.

## Common mistakes

- Missing `pack.mcmeta`: the folder/jar is skipped.
- Wrong namespace/path: `data/mymod/recipes/x.json` is `mymod:x`, not `minecraft:x`.
- Wrong recipe `type`: no registered serializer means the recipe cannot load.
- Using a tag before tags have finished loading: load-dependent recipe logic runs after the tag phase.
- Forgetting client synchronization: server recipe/tag data is sent to clients after loading.
- Keeping stale caches after reload: listen for `RecipesUpdatedEvent` or rebuild on the relevant reload event.
- Using a tag from the wrong registry: item, block, and other registry keys are type-specific.

## Related source

- `src/main/java/ruiseki/okcore/data`
- `src/main/java/ruiseki/okcore/recipe`
- `src/main/java/ruiseki/okcore/tag`
- `src/main/resources/data`
- `src/main/resources/pack.mcmeta`
