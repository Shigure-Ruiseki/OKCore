# NBT and Persistence

OKCore provides NBT field persistence for `TileEntityOK`, serialization interfaces for reusable objects, and `WorldStorage` for world-level data.

## Contents

- [Choose a persistence mechanism](#choose-a-persistence-mechanism)
- [Persist tile fields](#persist-tile-fields)
- [Serialize a reusable object](#serialize-a-reusable-object)
- [Persist world data](#persist-world-data)
- [Dirty tracking and client updates](#dirty-tracking-and-client-updates)
- [Temporary tile data on block drops](#temporary-tile-data-on-block-drops)
- [Common mistakes](#common-mistakes)
- [Related source](#related-source)

## Choose a persistence mechanism

| Data lifetime | Mechanism |
|---|---|
| One tile entity | `TileEntityOK` with `@NBTPersist` |
| Nested object or capability data | `INBTSerializable` |
| Data shared by a world | `WorldStorage` / `WorldSavedData` |
| Temporary data carried through a tile block drop | `TileEntityNBTStorage` |

## Persist tile fields

Extend `TileEntityOK` and annotate fields. Its `writeToNBT` and `readFromNBT` call `NBTProviderComponent` to process annotated fields.

```java
public class MachineTile extends TileEntityOK {
    @NBTPersist
    private int energy = 0;

    @NBTPersist("mode")
    private String operationMode = "normal";
}
```

The annotation value overrides the NBT key; if omitted, the field name is used. `useDefaultValue` defaults to `true` and controls handling when the key is absent. Set it to `false` if a missing key should leave the current field value unchanged.

Available field types are defined by registered `NBTClassType` serializers. See `NBTProviderComponent` and `NBTClassType` for the types supported by this version.

Fields implementing `INBTSerializable` must be initialized to a non-null default instance. During read, OKCore creates a replacement using the field type's public no-argument constructor and calls `deserializeNBT` when the key exists.

## Serialize a reusable object

Implement `INBTSerializable` for an object with its own NBT representation:

```java
public final class EnergyState implements INBTSerializable {
    private int energy;

    public EnergyState() {}

    @Override
    public NBTTagCompound serializeNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("Energy", energy);
        return tag;
    }

    @Override
    public void deserializeNBT(NBTTagCompound tag) {
        energy = tag.getInteger("Energy");
    }
}
```

The interface is also used by serializable capabilities. Deserialization receives a non-null compound; provide sensible defaults for keys absent from older saves.

## Persist world data

Extend `WorldStorage` for data shared across the world and saved with Minecraft's `WorldSavedData`:

```java
public final class MyWorldData extends WorldStorage {
    @NBTPersist
    private int generatedStructureCount = 0;

    public MyWorldData(ModBase mod) {
        super(mod);
    }

    @Override
    public void reset() {
        generatedStructureCount = 0;
    }
}
```

Register the storage instance with the owning mod so it receives server lifecycle events. `WorldStorage` loads when the server starts and saves when it stops. Implement `reset()` to initialize the instance before loading data. Override `afterLoad()` or `beforeSave()` for additional lifecycle work. `GlobalCounters` is a concrete example.

## Native block state numbering

OKCore's native block-state chunk data uses a world-level SavedValueTable. The table assigns append-only numbers to each block registry name, listed property name, and serialized property value. A chunk section stores property-number/value-number pairs rather than repeating property and value strings. Existing numbers are never reordered; newly encountered properties and values are appended.

The previous states NBT list remains readable. Legacy entries are deserialized into native states and rewritten in the numbered state_ids format when the chunk is next saved. Entries that cannot be decoded are retained in their original representation instead of being silently discarded. Unlisted and contextual properties are not part of this persistent table; metadata-backed state is reconstructed from the vanilla chunk metadata.

Network synchronization uses a separate compact codec based on deterministic ordinals of each property's serialized allowed values. It does not send NBT compounds or property/value strings.

## Dirty tracking and client updates

Call `markDirty()` after changing persistent data so Minecraft queues it for saving. `WorldStorage` can enable dirty tracking with `setDirtyTrackingEnabled(true)`; use `markDirty()`, `clearDirty()`, and `isDirty()` to manage/check that state. Changes are not detected automatically.

For `TileEntityOK`, call `markDirty()` after changing saved fields. `setChangedAndDispatch()` marks the tile dirty and sends an update on the server. `sendUpdate()` queues a client update but does not mark persistent data dirty. The two actions serve different purposes.

`TileEntityOK` uses `writeToNBT`/`readFromNBT` for disk persistence and its description packet for client updates. For custom client-visible state, request an update and handle it in `onUpdateReceived()`.

## Temporary tile data on block drops

`TileEntityNBTStorage` holds temporary `TAG`, `NAME`, and `TILE` values while tile data is transferred to a dropped block item. It is transient flow storage, not durable or per-instance storage; consume/copy the values within that drop flow.

## Common mistakes

- Using `@NBTPersist` on a plain `TileEntity`; automatic field persistence is wired by `TileEntityOK`.
- Leaving an `INBTSerializable` field null or omitting its public no-argument constructor.
- Forgetting `markDirty()` after persistent state changes.
- Assuming `sendUpdate()` saves to disk or `markDirty()` immediately syncs clients.
- Renaming an NBT key without considering existing saves.
- Treating `TileEntityNBTStorage` as long-lived storage.

## Related source

- [NBT persistence package](../src/main/java/ruiseki/okcore/persist/nbt)
- [NBTProviderComponent](../src/main/java/ruiseki/okcore/persist/nbt/NBTProviderComponent.java)
- [WorldStorage](../src/main/java/ruiseki/okcore/persist/world/WorldStorage.java)
- [GlobalCounters](../src/main/java/ruiseki/okcore/persist/world/GlobalCounters.java)
- [TileEntityOK](../src/main/java/ruiseki/okcore/tileentity/TileEntityOK.java)
- [TileEntityNBTStorage](../src/main/java/ruiseki/okcore/tileentity/TileEntityNBTStorage.java)
