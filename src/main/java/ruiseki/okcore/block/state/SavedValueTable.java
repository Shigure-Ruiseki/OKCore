package ruiseki.okcore.block.state;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

    private static final String ROOT = "blocks";
    private static final int STRING_TAG = Constants.NBT.TAG_STRING;
    private static final int COMPOUND_TAG = Constants.NBT.TAG_COMPOUND;

    private final Map<String, List<TableProperty>> propertiesByBlock = new LinkedHashMap<>();
    private boolean loaded;

    public SavedValueTable(ModBase mod) {
        super(mod);
        setDirtyTrackingEnabled(true);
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
            for (String valueName : entry.getValue()) {
                if (!property.valueNames.contains(valueName)) {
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
        propertiesByBlock.clear();
        loaded = true;
        if (tag == null || !tag.hasKey(ROOT, Constants.NBT.TAG_LIST)) return;

        NBTTagList blockTags = tag.getTagList(ROOT, COMPOUND_TAG);
        for (int i = 0; i < blockTags.tagCount(); i++) {
            NBTTagCompound blockTag = blockTags.getCompoundTagAt(i);
            String blockName = blockTag.getString("id");
            if (blockName.isEmpty() || !blockTag.hasKey("properties", Constants.NBT.TAG_LIST)) continue;

            List<TableProperty> properties = new ArrayList<>();
            NBTTagList propertyTags = blockTag.getTagList("properties", COMPOUND_TAG);
            for (int j = 0; j < propertyTags.tagCount(); j++) {
                NBTTagCompound propertyTag = propertyTags.getCompoundTagAt(j);
                String propertyName = propertyTag.getString("name");
                if (propertyName.isEmpty() || !propertyTag.hasKey("values", Constants.NBT.TAG_LIST)) continue;

                TableProperty property = new TableProperty(propertyName);
                NBTTagList valueTags = propertyTag.getTagList("values", STRING_TAG);
                for (int k = 0; k < valueTags.tagCount(); k++) {
                    property.valueNames.add(valueTags.getStringTagAt(k));
                }
                properties.add(property);
            }
            propertiesByBlock.put(blockName, properties);
        }
    }

    @Override
    public synchronized void writeToNBT(NBTTagCompound tag) {
        NBTTagList blockTags = new NBTTagList();
        for (Map.Entry<String, List<TableProperty>> blockEntry : propertiesByBlock.entrySet()) {
            NBTTagCompound blockTag = new NBTTagCompound();
            blockTag.setString("id", blockEntry.getKey());

            NBTTagList propertyTags = new NBTTagList();
            for (TableProperty property : blockEntry.getValue()) {
                NBTTagCompound propertyTag = new NBTTagCompound();
                propertyTag.setString("name", property.name);

                NBTTagList valueTags = new NBTTagList();
                for (String valueName : property.valueNames) {
                    valueTags.appendTag(new NBTTagString(valueName));
                }
                propertyTag.setTag("values", valueTags);
                propertyTags.appendTag(propertyTag);
            }
            blockTag.setTag("properties", propertyTags);
            blockTags.appendTag(blockTag);
        }
        tag.setTag(ROOT, blockTags);
    }

    @Override
    protected String getDataId() {
        return "SavedValueTable";
    }

    static final class TableProperty {

        private final String name;
        private final List<String> valueNames = new ArrayList<>();

        private TableProperty(String name) {
            this.name = name;
        }

        String getName() {
            return name;
        }

        List<String> getValueNames() {
            return List.copyOf(valueNames);
        }
    }
}
