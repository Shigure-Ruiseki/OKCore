package ruiseki.okcore.block.state;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.Constants;

import org.jetbrains.annotations.Nullable;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLServerAboutToStartEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import ruiseki.okcore.init.ModBase;
import ruiseki.okcore.persist.world.WorldStorage;

/**
 * World-scoped, append-only numbering for listed block property values.
 *
 * <p>
 * The number assigned to a value is never recomputed from the current
 * property declaration order. Existing entries are retained and new values
 * are appended, so adding or reordering values in a mod does not reinterpret
 * already-saved chunk data.
 * </p>
 */
public final class SavedValueTable extends WorldStorage {

    private static final String ROOT = "blocks";

    private final Map<String, LinkedHashMap<String, List<String>>> blocks = new LinkedHashMap<>();
    private boolean loaded;

    public SavedValueTable(ModBase mod) {
        super(mod);
        setDirtyTrackingEnabled(true);
    }

    public static @Nullable String getRegistryName(Block block) {
        GameRegistry.UniqueIdentifier id = GameRegistry.findUniqueIdentifierFor(block);
        return id == null ? null : id.modId + ":" + id.name;
    }

    /** Returns the stable property number, appending a new property when necessary. */
    public synchronized int getPropertyId(Block block, String propertyName) {
        if (!ensureLoaded()) throw new IllegalStateException("World SavedValueTable is not available yet");
        String blockName = getRegistryName(block);
        if (blockName == null) throw new IllegalStateException("Block is not registered: " + block);
        if (propertyName == null || propertyName.isEmpty()) {
            throw new IllegalArgumentException("Property name must be non-empty");
        }

        LinkedHashMap<String, List<String>> properties = blocks
            .computeIfAbsent(blockName, ignored -> new LinkedHashMap<>());
        int index = 0;
        for (String existing : properties.keySet()) {
            if (existing.equals(propertyName)) return index;
            index++;
        }
        properties.put(propertyName, new ArrayList<>());
        markDirty();
        return index;
    }

    /** Resolves a stable property number to its name. */
    public synchronized @Nullable String getPropertyName(Block block, int propertyId) {
        if (!ensureLoaded()) return null;
        String blockName = getRegistryName(block);
        if (blockName == null || propertyId < 0) return null;
        Map<String, List<String>> properties = blocks.get(blockName);
        if (properties == null || propertyId >= properties.size()) return null;
        int index = 0;
        for (String name : properties.keySet()) {
            if (index++ == propertyId) return name;
        }
        return null;
    }

    /**
     * Returns the persistent number for a value, appending it when first seen.
     */
    public synchronized int getValueId(Block block, String propertyName, String valueName) {
        getPropertyId(block, propertyName);
        String blockName = getRegistryName(block);
        if (blockName == null) throw new IllegalStateException("Block is not registered: " + block);
        if (valueName == null || valueName.isEmpty()) {
            throw new IllegalArgumentException("Value name must be non-empty");
        }

        LinkedHashMap<String, List<String>> properties = blocks
            .computeIfAbsent(blockName, ignored -> new LinkedHashMap<>());
        List<String> values = properties.computeIfAbsent(propertyName, ignored -> new ArrayList<>());
        int index = values.indexOf(valueName);
        if (index >= 0) return index;

        values.add(valueName);
        markDirty();
        return values.size() - 1;
    }

    /**
     * Resolves a persistent number to its serialized value name.
     * Returns null for an unknown block/property/number.
     */
    public synchronized @Nullable String getValueName(Block block, String propertyName, int valueId) {
        if (!ensureLoaded()) return null;
        String blockName = getRegistryName(block);
        if (blockName == null) return null;
        Map<String, List<String>> properties = blocks.get(blockName);
        if (properties == null) return null;
        List<String> values = properties.get(propertyName);
        if (values == null || valueId < 0 || valueId >= values.size()) return null;
        return values.get(valueId);
    }

    public synchronized int getValueCount(Block block, String propertyName) {
        if (!ensureLoaded()) return 0;
        String blockName = getRegistryName(block);
        if (blockName == null) return 0;
        Map<String, List<String>> properties = blocks.get(blockName);
        if (properties == null) return 0;
        List<String> values = properties.get(propertyName);
        return values == null ? 0 : values.size();
    }

    @Override
    public synchronized void reset() {
        blocks.clear();
        loaded = false;
    }

    @Override
    public synchronized void onAboutToStartEvent(FMLServerAboutToStartEvent event) {
        super.onAboutToStartEvent(event);
    }

    @Override
    public synchronized void onStartedEvent(FMLServerStartedEvent event) {
        // A chunk may have caused a lazy load before the lifecycle callback.
        // In that case the WorldSavedData holder already owns this instance.
        if (!loaded) super.onStartedEvent(event);
    }

    private boolean ensureLoaded() {
        if (loaded) return true;
        MinecraftServer server = FMLCommonHandler.instance()
            .getMinecraftServerInstance();
        if (server == null || server.worldServers == null || server.worldServers.length == 0) return false;
        WorldServer overworld = server.worldServers[0];
        if (overworld == null) return false;

        String dataId = this.mod.getModId() + "_" + getDataId();
        WorldStorage.NBTDataHolder holder = (WorldStorage.NBTDataHolder) overworld
            .loadItemData(WorldStorage.NBTDataHolder.class, dataId);
        if (holder == null) {
            holder = new WorldStorage.NBTDataHolder(dataId);
            overworld.setItemData(dataId, holder);
        }
        holder.setParentStorage(this);
        NBTTagCompound pending = holder.getTempTagAndReset();
        if (pending != null) readFromNBT(pending);
        loaded = true;
        return true;
    }

    @Override
    public synchronized void readFromNBT(NBTTagCompound tag) {
        blocks.clear();
        loaded = true;
        if (tag == null || !tag.hasKey(ROOT, Constants.NBT.TAG_LIST)) return;

        NBTTagList blockList = tag.getTagList(ROOT, Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < blockList.tagCount(); i++) {
            NBTTagCompound blockTag = blockList.getCompoundTagAt(i);
            String blockName = blockTag.getString("id");
            if (blockName.isEmpty() || !blockTag.hasKey("properties", Constants.NBT.TAG_LIST)) continue;

            LinkedHashMap<String, List<String>> properties = new LinkedHashMap<>();
            NBTTagList propertyList = blockTag.getTagList("properties", Constants.NBT.TAG_COMPOUND);
            for (int j = 0; j < propertyList.tagCount(); j++) {
                NBTTagCompound propertyTag = propertyList.getCompoundTagAt(j);
                String propertyName = propertyTag.getString("name");
                if (propertyName.isEmpty() || !propertyTag.hasKey("values", Constants.NBT.TAG_LIST)) continue;

                List<String> values = new ArrayList<>();
                NBTTagList valueList = propertyTag.getTagList("values", Constants.NBT.TAG_STRING);
                for (int k = 0; k < valueList.tagCount(); k++) {
                    String value = valueList.getStringTagAt(k);
                    values.add(value);
                }
                properties.put(propertyName, values);
            }
            blocks.put(blockName, properties);
        }
    }

    @Override
    public synchronized void writeToNBT(NBTTagCompound tag) {
        NBTTagList blockList = new NBTTagList();
        for (Map.Entry<String, LinkedHashMap<String, List<String>>> blockEntry : blocks.entrySet()) {
            NBTTagCompound blockTag = new NBTTagCompound();
            blockTag.setString("id", blockEntry.getKey());

            NBTTagList propertyList = new NBTTagList();
            for (Map.Entry<String, List<String>> propertyEntry : blockEntry.getValue()
                .entrySet()) {
                NBTTagCompound propertyTag = new NBTTagCompound();
                propertyTag.setString("name", propertyEntry.getKey());

                NBTTagList valueList = new NBTTagList();
                for (String value : propertyEntry.getValue())
                    valueList.appendTag(new net.minecraft.nbt.NBTTagString(value));
                propertyTag.setTag("values", valueList);
                propertyList.appendTag(propertyTag);
            }
            blockTag.setTag("properties", propertyList);
            blockList.appendTag(blockTag);
        }
        tag.setTag(ROOT, blockList);
    }

    @Override
    protected String getDataId() {
        return "SavedValueTable";
    }
}
