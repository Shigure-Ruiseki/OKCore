package ruiseki.okcore.block.state;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.Constants;

import org.jetbrains.annotations.Nullable;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLServerAboutToStartEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import ruiseki.okcore.init.ModBase;
import ruiseki.okcore.persist.nbt.INBTSerializable;
import ruiseki.okcore.persist.nbt.NBTPersist;
import ruiseki.okcore.persist.world.WorldStorage;

/**
 * World-scoped, append-only numbering table for native blockstate properties and values.
 *
 * <p>
 * Existing entries are never reordered or removed. New properties and values are appended so
 * the meaning of a number already written to a chunk remains stable.
 * </p>
 */
public final class SavedValueTable extends WorldStorage {

    private static SavedValueTable INSTANCE;

    @NBTPersist
    private Map<String, List<TableProperty>> propertiesByBlock = new LinkedHashMap<>();
    private boolean loaded;

    SavedValueTable(ModBase mod) {
        super(mod);
        setDirtyTrackingEnabled(true);
    }

    public static synchronized SavedValueTable getInstance(ModBase mod) {
        if (INSTANCE == null) {
            INSTANCE = new SavedValueTable(mod);
        }
        return INSTANCE;
    }

    public static @Nullable String getRegistryName(Block block) {
        GameRegistry.UniqueIdentifier id = GameRegistry.findUniqueIdentifierFor(block);
        return id == null ? null : id.modId + ":" + id.name;
    }

    synchronized boolean merge(String blockName, Map<String, List<String>> valueNamesByProperty) {
        List<TableProperty> properties = propertiesByBlock.computeIfAbsent(blockName, ignored -> new ArrayList<>());
        boolean grew = false;
        for (Map.Entry<String, List<String>> entry : valueNamesByProperty.entrySet()) {
            TableProperty property = findProperty(properties, entry.getKey());
            if (property == null) {
                property = new TableProperty(entry.getKey());
                properties.add(property);
                grew = true;
            }
            Set<String> knownValues = new HashSet<>(property.valueNames);
            for (String valueName : entry.getValue()) {
                if (knownValues.add(valueName)) {
                    property.valueNames.add(valueName);
                    grew = true;
                }
            }
        }
        if (grew) markDirty();
        return grew;
    }

    synchronized List<TableProperty> getProperties(String blockName) {
        List<TableProperty> properties = propertiesByBlock.get(blockName);
        return properties == null ? List.of() : List.copyOf(properties);
    }

    private static @Nullable TableProperty findProperty(List<TableProperty> properties, String name) {
        for (TableProperty property : properties) {
            if (property.name.equals(name)) return property;
        }
        return null;
    }

    @Override
    public synchronized void reset() {
        propertiesByBlock.clear();
        loaded = false;
        SavedValueNumbers.unloadWorld();
    }

    @Override
    public synchronized void onAboutToStartEvent(FMLServerAboutToStartEvent event) {
        super.onAboutToStartEvent(event);
    }

    @Override
    public synchronized void onStartedEvent(FMLServerStartedEvent event) {
        if (!loaded) super.onStartedEvent(event);
    }

    @Override
    public synchronized void afterLoad() {
        loaded = true;
        SavedValueNumbers.loadWorld(this);
    }

    public synchronized boolean ensureWorldLoaded() {
        if (loaded) return true;
        MinecraftServer server = FMLCommonHandler.instance()
            .getMinecraftServerInstance();
        if (server == null || server.worldServers == null || server.worldServers.length == 0) return false;
        WorldServer overworld = server.worldServers[0];
        if (overworld == null) return false;

        String dataId = this.mod.getModId() + "_" + getDataId();
        NBTDataHolder holder = (NBTDataHolder) overworld.loadItemData(NBTDataHolder.class, dataId);
        if (holder == null) {
            holder = new NBTDataHolder(dataId);
            overworld.setItemData(dataId, holder);
        }
        holder.setParentStorage(this);
        NBTTagCompound pending = holder.getTempTagAndReset();
        if (pending != null) readFromNBT(pending);
        loaded = true;
        SavedValueNumbers.loadWorld(this);
        return true;
    }

    @Override
    public synchronized void readFromNBT(NBTTagCompound tag) {
        if (tag != null && tag.hasKey("blocks", Constants.NBT.TAG_LIST) && !tag.hasKey("propertiesByBlock")) {
            readLegacyTable(tag);
        } else {
            super.readFromNBT(tag);
        }
        loaded = true;
    }

    private void readLegacyTable(NBTTagCompound tag) {
        propertiesByBlock.clear();
        NBTTagList blockTags = tag.getTagList("blocks", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < blockTags.tagCount(); i++) {
            NBTTagCompound blockTag = blockTags.getCompoundTagAt(i);
            String blockName = blockTag.getString("id");
            if (blockName.isEmpty() || !blockTag.hasKey("properties", Constants.NBT.TAG_LIST)) continue;

            List<TableProperty> properties = new ArrayList<>();
            NBTTagList propertyTags = blockTag.getTagList("properties", Constants.NBT.TAG_COMPOUND);
            for (int j = 0; j < propertyTags.tagCount(); j++) {
                NBTTagCompound propertyTag = propertyTags.getCompoundTagAt(j);
                String propertyName = propertyTag.getString("name");
                if (propertyName.isEmpty() || !propertyTag.hasKey("values", Constants.NBT.TAG_LIST)) continue;

                TableProperty property = new TableProperty(propertyName);
                NBTTagList valueTags = propertyTag.getTagList("values", Constants.NBT.TAG_STRING);
                for (int k = 0; k < valueTags.tagCount(); k++) {
                    property.valueNames.add(valueTags.getStringTagAt(k));
                }
                properties.add(property);
            }
            propertiesByBlock.put(blockName, properties);
        }
    }

    @Override
    protected String getDataId() {
        return "SavedValueTable";
    }

    /**
     * A property and its append-only value names, serialized as an NBT object so the
     * WorldStorage field persistence can handle nested maps and lists.
     */
    public static final class TableProperty implements INBTSerializable {

        private String name = "";
        private List<String> valueNames = new ArrayList<>();

        public TableProperty() {}

        private TableProperty(String name) {
            this.name = name;
        }

        String getName() {
            return name;
        }

        List<String> getValueNames() {
            return List.copyOf(valueNames);
        }

        @Override
        public NBTTagCompound serializeNBT() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setString("name", name);
            NBTTagList values = new NBTTagList();
            for (String valueName : valueNames) {
                values.appendTag(new NBTTagString(valueName));
            }
            tag.setTag("values", values);
            return tag;
        }

        @Override
        public void deserializeNBT(NBTTagCompound tag) {
            name = tag.getString("name");
            valueNames = new ArrayList<>();
            if (!tag.hasKey("values", Constants.NBT.TAG_LIST)) return;
            NBTTagList values = tag.getTagList("values", Constants.NBT.TAG_STRING);
            for (int i = 0; i < values.tagCount(); i++) {
                valueNames.add(values.getStringTagAt(i));
            }
        }
    }
}
