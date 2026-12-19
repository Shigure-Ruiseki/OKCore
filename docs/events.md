# Events

OKCore adds Forge event-bus events for data synchronization, recipes, capabilities, interactions, GUI, input, rendering, and resource reloads.

All events are in `ruiseki.okcore.event` and its subpackages. Unless noted otherwise, they are posted on `MinecraftForge.EVENT_BUS`.

## Contents

- [Quick reference](#quick-reference)
- [Data events](#data-events)
- [Recipe events](#recipe-events)
- [Capability events](#capability-events)
- [Player interaction events](#player-interaction-events)
- [Entity and experience events](#entity-and-experience-events)
- [GUI, rendering, and input events](#gui-rendering-and-input-events)
- [Resource events](#resource-events)
- [Generic events](#generic-events)
- [Event safety](#event-safety)

## Quick reference

| Event | Purpose | Side / phase |
|---|---|---|
| `OnDatapackSyncEvent` | Send custom datapack-derived data to clients | Server |
| `AddReloadListenerEvent` | Register a resource/data reload listener | Server/data reload |
| `RecipesRegisterEvent` | Contribute recipes during registration | Common |
| `RecipesUpdatedEvent` | Refresh caches after client recipe sync | Client |
| `AttachCapabilitiesEvent<T>` | Attach a capability provider to an object | Common |
| `PlayerInteractEvent.*` | Observe or control player interactions | Client and server hooks |
| `PlayerXpEvent.XpChange` | Observe or cancel XP changes | Gameplay side |
| `PlayerXpEvent.LevelChange` | Observe or cancel level changes | Gameplay side |
| `GhastTargetEvent` | Observe or change ghast targeting | Gameplay side |
| `LivingClimbEvent` | Control living-entity climbing | Gameplay side |
| `BlockStateContainerEvent.Build` | Observe block-state container creation | Common |
| `SlotClickEvent.Pre/Post` | Intercept or observe container clicks | Client and server |
| `SlotRenderEvent.Pre/Post` | Customize or observe slot rendering | Client |
| `ItemRenderEvent.*` | Customize item rendering | Client |
| `RenderTooltipEvent.*` | Customize tooltip rendering | Client |
| `KeyboardInputEvent.*` | Handle keyboard input phases | Client |
| `MouseInputEvent.*` | Handle mouse input phases | Client |
| `ResourceEvent.Pre/Post` | React to client resource reload | Client |

The listener method must have one event parameter and be annotated with `@SubscribeEvent`. Register the listener only once. For client-only events, register the listener from the client proxy or guard the registration with a client-side check.

## Data events

### `OnDatapackSyncEvent`

Fired on the server when datapack-related data should be synchronized to clients. It is fired when a player joins and when server data is reloaded.

Use `getPlayers()` to obtain the target players. A non-null `getPlayer()` means that the event targets one player; a null player means that the event targets all connected players.

```java
@SubscribeEvent
public void onDatapackSync(OnDatapackSyncEvent event) {
    for (EntityPlayerMP player : event.getPlayers()) {
        // Send custom datapack-derived data to player.
        sendCustomData(player);
    }
}
```

This event is not cancelable. Do not modify the list returned by `getPlayers()` when it represents the server's live player list.

### `AddReloadListenerEvent`

Allows a mod to add a resource/data reload listener. Use it to rebuild data derived from resources or datapacks instead of relying on a one-time initialization.

## Recipe events

### `RecipesRegisterEvent`

Fired while recipes are being registered. Use it when a mod needs to contribute recipes through the OKCore recipe system.

### `RecipesUpdatedEvent`

Fired after the client has received and synchronized recipes from the server. Use it to refresh client-side recipe caches or displays.

```java
@SubscribeEvent
public void onRecipesUpdated(RecipesUpdatedEvent event) {
    RecipeManager manager = event.getRecipeManager();
    refreshRecipeDisplay(manager.getRecipes());
}
```

## Capability events

### `AttachCapabilitiesEvent<T>`

Allows listeners to attach capabilities to an `ICapabilityProvider`. The event is generic and retains the runtime provider type through `GenericEvent<T>`.

```java
@SubscribeEvent
public void attachCapabilities(AttachCapabilitiesEvent<?> event) {
    if (event.getObject() instanceof MyProviderType) {
        event.addCapability(MY_KEY, new MyCapabilityProvider());
    }
}
```

Use the exact accessor and provider types exposed by the event class in the version you target. Capability attachment is normally performed through `OKEventFactory`, which posts the event and builds a `CapabilityDispatcher` from the collected providers.

## Player interaction events

`PlayerInteractEvent` contains events for:

- `EntityInteractSpecific` — right-click a specific point on an entity.
- `EntityInteract` — right-click an entity.
- `RightClickBlock` — right-click a block.
- `RightClickItem` — use the held item without targeting a block or entity.
- `RightClickEmpty` — right-click with no target.
- `LeftClickBlock` — left-click a block.
- `LeftClickEmpty` — left-click with no target.

Most interaction events are cancelable. Canceling `RightClickBlock` denies both block activation and item use. Where supported, use the event's `Result` fields to allow or deny only the block or item operation.

```java
@SubscribeEvent
public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
    if (isProtected(event.getPos())) {
        event.setCanceled(true);
    }
}
```

For code that dispatches an entity-at-position interaction itself, `OKHooks.onInteractEntityAt(...)` posts `EntityInteractSpecific` and returns its `InteractionResult` when the event is canceled.

## Entity and experience events

- `GhastTargetEvent` — observes or changes ghast targeting behavior.
- `LivingClimbEvent` — controls living-entity climbing behavior.
- `PlayerXpEvent.XpChange` — cancelable player experience changes.
- `PlayerXpEvent.LevelChange` — cancelable player level changes.

Use these events to change or deny the corresponding action. Keep server-side experience and level logic authoritative; do not apply gameplay changes only from a client event handler.

## GUI, rendering, and input events

These events are intended for client-side UI and rendering hooks:

- `GuiContainerEvent.DrawForeground`
- `BackgroundDrawnEvent`
- `SlotClickEvent.Pre` and `SlotClickEvent.Post`
- `SlotRenderEvent.Pre` and `SlotRenderEvent.Post`
- `ItemRenderEvent` variants for inventory, entity, and equipped rendering
- `RenderTooltipEvent.Pre`, `PostBackground`, `PostText`, and `Color`
- `PotionShiftEvent`
- `KeyboardInputEvent.Pre`, `Process`, and `Post`
- `MouseInputEvent.Pre`, `Process`, and `Post`

`SlotClickEvent.Pre` is cancelable. Canceling it prevents the original click operation; if a replacement stack is needed, set the result stack before canceling. `SlotClickEvent.Post` is for observing the completed operation and is not cancelable.

```java
@SubscribeEvent
public void onSlotClick(SlotClickEvent.Pre event) {
    if (shouldBlockClick(event.getPlayer(), event.getSlotId())) {
        event.setResultStack(null);
        event.setCanceled(true);
    }
}
```

Keyboard and mouse events have `Pre`, `Process`, and `Post` phases. Check the event's side restriction before referencing client-only classes.

## Resource events

`ResourceEvent.Pre` and `ResourceEvent.Post` are client-only events fired around resource reload handling. Use them to clear and rebuild client caches when textures, models, languages, or other resources are reloaded.

## Generic events

`GenericEvent<T>` and `IGenericEvent<T>` preserve the runtime type associated with an event. This is useful when Java generic type erasure would make a normal event listener too broad. `AttachCapabilitiesEvent<T>` is the main OKCore event using this mechanism.

## Event safety

- Check `@Cancelable` before calling `setCanceled(true)`.
- Treat server events as authoritative for gameplay, inventory, recipe, and capability state.
- Do not access client-only classes from common/server code.
- Register listeners once and unregister them if the listener has a shorter lifecycle.
- Read the event source before relying on a field's side, phase, or nullability; event behavior is intentionally specific to each class.

## Related source

- `src/main/java/ruiseki/okcore/event`
- `src/main/java/ruiseki/okcore/event/OKHooks.java`
- `src/main/java/ruiseki/okcore/event/OKEventFactory.java`
