# Capabilities

OKCore attaches typed capability handlers to item stacks, entities, tile entities, and chunks. Objects expose them through `ICapabilityProvider`; `CapabilityDispatcher` combines providers attached by OKCore and other mods.

## Contents

- [Lifecycle](#lifecycle)
- [Define and register a capability](#define-and-register-a-capability)
- [Inject a capability reference](#inject-a-capability-reference)
- [Provide a capability](#provide-a-capability)
- [Attach through events](#attach-through-events)
- [Query a capability](#query-a-capability)
- [CapabilityCache and resolvers](#capabilitycache-and-resolvers)
- [Persistence](#persistence)
- [ItemStack-specific providers](#itemstack-specific-providers)
- [Invalidation and common mistakes](#invalidation-and-common-mistakes)
- [Related source](#related-source)

## Lifecycle

1. Define the capability interface and register it with `CapabilityManager.INSTANCE`.
2. Obtain its `Capability<T>` handle through `@CapabilityInject`.
3. Implement an `ICapabilityProvider` and attach it to supported objects.
4. Query it through `CapabilityHelpers` or `ICapabilityProvider`.
5. Serialize persistent state and invalidate cached optionals when the object is removed.

OKCore adds capability interfaces to `ItemStack`, `Entity`, `TileEntity`, and `Chunk` through early mixins. Entity, tile entity, and item stack providers support serialization. Chunk data is persisted through chunk NBT hooks.

## Define and register a capability

Define the behavior exposed to consumers:

```java
public interface IEnergyStore {
    int getEnergy();
    void setEnergy(int energy);
}
```

Register the interface during mod initialization:

```java
CapabilityManager.INSTANCE.register(IEnergyStore.class);
```

## Inject a capability reference

Annotate a static field with `@CapabilityInject`. OKCore processes injection during pre-initialization.

```java
public final class ModCapabilities {
    @CapabilityInject(IEnergyStore.class)
    public static Capability<IEnergyStore> ENERGY = null;
}
```

The field must be static. Register the interface so the manager can supply its handle. Use `Capability.addListener(...)` if setup must wait for registration.

## Provide a capability

Implement `ICapabilityProvider` and return an optional for the requested capability:

```java
public final class EnergyProvider implements ICapabilityProvider {
    private final EnergyStore store = new EnergyStore();
    private final LazyOptional<IEnergyStore> energy = LazyOptional.of(() -> store);

    @Override
    public <T> LazyOptional<T> okcore$getCapability(Capability<T> capability,
            @Nullable ForgeDirection side) {
        return ModCapabilities.ENERGY.orEmpty(capability, energy);
    }
}
```

Return `LazyOptional.empty()` when the provider does not support the requested capability or side. Invalidate cached optionals when their backing handler is no longer usable.

## Attach through events

Subscribe to `AttachCapabilitiesEvent<?>` on the Forge event bus. Use a unique key under your mod ID. The event can be fired for many objects, so keep the handler inexpensive.

```java
public final class CapabilityEvents {
    private static final ResourceLocation ENERGY_KEY =
        new ResourceLocation("mymod", "energy");

    @SubscribeEvent
    public void attachToTile(AttachCapabilitiesEvent<?> event) {
        if (event.getObject() instanceof MyMachineTile) {
            EnergyProvider provider = new EnergyProvider();
            event.addCapability(ENERGY_KEY, provider);
            event.addListener(provider::invalidate);
        }
    }
}
```

Register the listener once with `MinecraftForge.EVENT_BUS.register(new CapabilityEvents())`. The invalidation callback lets providers release their cached optionals. Duplicate keys in one event throw `IllegalStateException`.

## Query a capability

Use `CapabilityHelpers` to query supported vanilla objects:

```java
LazyOptional<IEnergyStore> result =
    CapabilityHelpers.getCapability(tile, ModCapabilities.ENERGY);

result.ifPresent(store -> store.setEnergy(store.getEnergy() + 10));
```

Pass a side for a sided lookup:

```java
LazyOptional<IEnergyStore> result = CapabilityHelpers.getCapability(
    tile, ModCapabilities.ENERGY, ForgeDirection.NORTH);
```

Helpers are available for `ItemStack`, `Entity`, `TileEntity`, `Chunk`, and world/block-position lookup. Always handle an empty optional, and do not keep using a cached optional after invalidation.

## CapabilityCache and resolvers

`CapabilityCache` is a provider-side registry that connects capability handles to one or more `ICapabilityResolver` instances. Add resolvers when the provider is constructed:

```java
private final CapabilityCache capabilities = new CapabilityCache();

public MachineCapabilities(MyMachineTile tile) {
    capabilities.addCapabilityResolver(
        BasicCapabilityResolver.constant(ModCapabilities.ENERGY, energyStore));
    capabilities.addCapabilityResolver(
        SidedCapabilityResolver.create(ModCapabilities.ITEM_HANDLER, this::createItemHandler));
}

public <T> LazyOptional<T> getCapability(Capability<T> capability,
        @Nullable ForgeDirection side) {
    return capabilities.getCapability(capability, side);
}

public void invalidate() {
    capabilities.invalidateAll();
}
```

On lookup, the cache checks whether the capability is disabled and has resolvers, then asks matching resolvers in registration order until one returns a present optional. If none resolve it, the result is empty. A resolver may support more than one capability; the cache tracks unique resolver instances so `invalidateAll()` only invalidates each once.

`addDisabledCapabilities(...)` marks handles as always unavailable. `addSemiDisabledCapability(capability, checker)` adds a dynamic disable check; if any checker returns true, the cache returns empty for that capability. The current `isCapabilityDisabled` implementation does not use its side parameter, so these disable rules apply regardless of side.

To invalidate a single capability/side, call `invalidate(capability, side)`. To invalidate all resolver state when the owning tile/entity is invalidated, call `invalidateAll()`. `CapabilityCache` itself does not attach to an object or serialize data; the owning provider handles attachment and persistence.

### Built-in resolvers

- `BasicCapabilityResolver.create(capability, supplier)` lazily resolves and caches one optional. It may recreate the value after invalidation.
- `BasicCapabilityResolver.persistent(capability, supplier)` wraps the supplier in a strong lazy cache so the supplied value is reused after cache invalidation.
- `BasicCapabilityResolver.constant(capability, value)` exposes a fixed value.
- `SidedCapabilityResolver.create(capability, function)` resolves and caches a value per non-null `ForgeDirection`.

Use `SidedCapabilityResolver` when the exposed handler depends on the queried face:

```java
SidedCapabilityResolver<IItemHandler> resolver = SidedCapabilityResolver.create(
    CapabilityItemHandler.ITEM_HANDLER,
    this::createHandlerForSide);
```

It caches a handler for each non-null `ForgeDirection`. A null side means an unsided/self query and returns empty. Use a basic resolver for side-independent handlers. Implement `ICapabilityResolver` for custom resolution/caching rules; each resolver must report supported capabilities and implement targeted and full invalidation. Resolver manager interfaces are available in `capabilities.resolver.manager`.

## Persistence

Implement `ICapabilitySerializable` when the provider owns serializable state. It extends `ICapabilityProvider` and `INBTSerializable`:

```java
public final class EnergyProvider implements ICapabilitySerializable {
    // Implement okcore$getCapability(...), serializeNBT(), and deserializeNBT(...).
}
```

OKCore's dispatcher serializes attached providers. Entity, tile entity, and item stack capability data uses the `OKCaps` key. ItemStack serialization preserves capability data through copying and lazy initialization. Chunk capability data is stored by the chunk loader hooks, also under `OKCaps`.

Use `NBTPersist` and `ruiseki.okcore.persist.nbt` for provider-owned object data. Keep serialized keys stable if existing worlds must remain compatible.

## ItemStack-specific providers

An item can implement `IItemCapability` and create a provider for each stack:

```java
public class EnergyCellItem extends Item implements IItemCapability {
    @Override
    public ICapabilityProvider okcore$initCapabilities(ItemStack stack,
            @Nullable NBTTagCompound nbt) {
        return new EnergyProvider(nbt);
    }
}
```

Initialization is lazy and may receive null NBT for a new stack. Restore state from NBT when present. `CapabilityHelpers.getCapNBT(stack)` can retrieve preserved raw capability NBT when available.

## Invalidation and common mistakes

- Invalidate a provider's `LazyOptional` instances when its backing object becomes invalid.
- Use a unique, mod-namespaced key for each attachment.
- Check the event object's runtime type before attaching a provider.
- Avoid expensive allocation and scans in attachment handlers.
- Keep gameplay state server-authoritative; synchronize client-visible changes separately.
- Register the capability before relying on its injected handle.
- Handle `side == null`; `SidedCapabilityResolver` returns empty for null sides.
- Test ItemStack copying and NBT reload for mutable capability data.

## Related source

- [Capability API](../src/main/java/ruiseki/okcore/capabilities)
- [CapabilityCache](../src/main/java/ruiseki/okcore/capabilities/CapabilityCache.java)
- [Capability resolvers](../src/main/java/ruiseki/okcore/capabilities/resolver)
- [Capability attachment event](../src/main/java/ruiseki/okcore/event/capabilities/AttachCapabilitiesEvent.java)
- [Capability event factory](../src/main/java/ruiseki/okcore/event/OKEventFactory.java)
- [Capability helpers](../src/main/java/ruiseki/okcore/helper/CapabilityHelpers.java)
- [Capability mixins](../src/main/java/ruiseki/okcore/mixins/early/capabilities)
