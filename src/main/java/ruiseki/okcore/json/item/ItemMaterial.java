package ruiseki.okcore.json.item;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.oredict.OreDictionary;

import com.google.gson.JsonObject;

import cpw.mods.fml.common.registry.GameData;
import ruiseki.okcore.helper.GsonHelpers;
import ruiseki.okcore.helper.ItemHelpers;
import ruiseki.okcore.helper.TagHelpers;
import ruiseki.okcore.network.ExtendedBuffer;
import ruiseki.okcore.tag.Registries;
import ruiseki.okcore.tag.TagKey;

public class ItemMaterial extends IngredientMaterial {

    private Item item;
    private String name;
    private String tag;
    private int amount = 1;
    private int meta = 0;
    private NBTTagCompound nbt;

    private transient TagKey<Item> cachedTagKey;

    @Override
    public void read(JsonObject json) {
        this.name = getString(json, "item", null);
        this.item = null;
        this.cachedTagKey = null;

        String tagName = getString(json, "tag", null);
        if (tagName == null || tagName.isEmpty()) tagName = getString(json, "ore", null);
        this.tag = (tagName != null && !tagName.isEmpty()) ? tagName : null;

        this.amount = getInt(json, "amount", 1);
        this.meta = getInt(json, "meta", 0);
        this.nbt = json.has("nbt") && json.get("nbt")
            .isJsonObject() ? GsonHelpers.jsonToNBT(json.getAsJsonObject("nbt")) : null;

        captureUnknownProperties(json, "item", "tag", "ore", "amount", "meta", "nbt");
    }

    @Override
    public void write(JsonObject json) {
        Item currentItem = getItem();
        if (currentItem != null) {
            json.addProperty(
                "item",
                GameData.getItemRegistry()
                    .getNameForObject(currentItem));
        } else if (this.name != null) {
            json.addProperty("item", this.name);
        }
        if (this.tag != null) json.addProperty("tag", this.tag);
        json.addProperty("amount", this.amount);
        json.addProperty("meta", this.meta);
        if (this.nbt != null && !this.nbt.hasNoTags()) {
            json.add("nbt", GsonHelpers.nbtToJSON(this.nbt));
        }
        writeUnknownProperties(json);
    }

    @Override
    public boolean validate() {
        if ((this.name == null || this.name.isEmpty()) && (this.tag == null || this.tag.isEmpty())) {
            logValidationError("ItemMaterial item or tag cannot be empty!");
            return false;
        }
        return true;
    }

    public Item getItem() {
        if (this.item == null && this.name != null) {
            this.item = GameData.getItemRegistry()
                .getObject(this.name);
        }
        return item;
    }

    public int getAmount() {
        return amount;
    }

    public int getMeta() {
        return meta;
    }

    public NBTTagCompound getNbt() {
        return nbt;
    }

    public String getTag() {
        return tag;
    }

    @Deprecated
    public String getOre() {
        return getTag();
    }

    public void fromStack(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            this.item = null;
            this.name = null;
            this.tag = null;
            this.amount = 0;
            this.meta = 0;
            this.nbt = null;
            this.cachedTagKey = null;
            this.unknownProperties.clear();
            return;
        }

        this.item = ItemHelpers.getItem(stack);
        this.name = GameData.getItemRegistry()
            .getNameForObject(this.item);
        this.amount = ItemHelpers.getCount(stack);
        this.meta = stack.getItemDamage();
        this.nbt = ItemHelpers.hasTagCompound(stack) ? (NBTTagCompound) ItemHelpers.getTagCompound(stack)
            .copy() : null;
        this.tag = null;
        this.cachedTagKey = null;
        this.unknownProperties.clear();
    }

    public ItemStack toStack() {
        int count = this.amount > 0 ? this.amount : 1;

        if (this.tag != null && !this.tag.isEmpty()) {
            if (isRegistryTag(this.tag)) {
                String tagIdentifier = this.tag.startsWith("#") ? this.tag.substring(1) : this.tag;
                return resolveFromTag(tagIdentifier, count, this.nbt);
            } else {
                return resolveFromOre(this.tag, count, this.nbt);
            }
        }

        Item item = getItem();
        if (item == null) return null;
        try {
            ItemStack stack = new ItemStack(item, count, this.meta);

            if (this.nbt != null) {
                stack.setTagCompound((NBTTagCompound) this.nbt.copy());
            }

            return stack;
        } catch (Throwable t) {
            return null;
        }
    }

    private static ItemStack resolveFromTag(String tagStr, int count, NBTTagCompound nbt) {
        if (tagStr == null || tagStr.isEmpty()) return null;

        try {
            TagKey<Item> key = TagKey.create(Registries.ITEM, new ResourceLocation(tagStr));
            List<ItemStack> candidates = TagHelpers.toItemStacks(key);
            if (candidates.isEmpty()) return null;

            // The tag is a set: its first member is not guaranteed to be stable.
            for (ItemStack candidate : candidates) {
                if (candidate == null || candidate.getItem() == null) continue;
                ItemStack result = candidate.copy();
                ItemHelpers.setCount(result, count);
                if (nbt != null) result.setTagCompound((NBTTagCompound) nbt.copy());
                return result;
            }
        } catch (RuntimeException ignored) {
            // Invalid tag identifier or registry resolution failure.
        }
        return null;
    }

    private TagKey<Item> getTagKey() {
        if (this.cachedTagKey == null && isRegistryTag(this.tag)) {
            String id = this.tag.startsWith("#") ? this.tag.substring(1) : this.tag;
            this.cachedTagKey = TagKey.create(Registries.ITEM, new ResourceLocation(id));
        }
        return this.cachedTagKey;
    }

    private static boolean isRegistryTag(String value) {
        return value != null && !value.isEmpty() && (value.startsWith("#") || value.indexOf(':') >= 0);
    }

    private static ItemStack resolveFromOre(String ore, int count, NBTTagCompound nbt) {
        if (ore == null || ore.isEmpty()) return null;
        try {
            List<ItemStack> list = OreDictionary.getOres(ore);
            if (list == null || list.isEmpty()) return null;

            ItemStack base = list.getFirst();
            if (base == null) return null;

            ItemStack result = base.copy();
            ItemHelpers.setCount(result, count);
            if (nbt != null) {
                result.setTagCompound((NBTTagCompound) nbt.copy());
            }

            return result;
        } catch (Throwable t) {
            return null;
        }
    }

    public static ItemMaterial parseItemStack(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return null;
        }

        ItemMaterial material = new ItemMaterial();
        material.item = stack.getItem();
        material.name = GameData.getItemRegistry()
            .getNameForObject(stack.getItem());
        material.amount = ItemHelpers.getCount(stack);
        material.meta = stack.getItemDamage();
        if (ItemHelpers.hasTagCompound(stack)) {
            material.nbt = (NBTTagCompound) ItemHelpers.getTagCompound(stack)
                .copy();
        } else {
            material.nbt = null;
        }

        material.tag = null;
        return material;
    }

    @Override
    @SuppressWarnings("EqualsGetClass") // Material equality is restricted to the same concrete material type.
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        ItemMaterial that = (ItemMaterial) o;

        if (amount != that.amount) return false;
        if (meta != that.meta) return false;
        if (!Objects.equals(getItem(), that.getItem())) return false;
        return Objects.equals(tag, that.tag) && Objects.equals(nbt, that.nbt);
    }

    @Override
    public int hashCode() {
        int result = getItem() != null ? getItem().hashCode() : 0;
        result = 31 * result + (tag != null ? tag.hashCode() : 0);
        result = 31 * result + amount;
        result = 31 * result + meta;
        result = 31 * result + (nbt != null ? nbt.hashCode() : 0);
        return result;
    }

    @Override
    public String toString() {
        if (tag != null && !tag.isEmpty()) {
            if (tag.startsWith("#") || tag.contains(":")) {
                String cleanTag = tag.startsWith("#") ? tag.substring(1) : tag;
                return "ItemMaterial[Tag=" + cleanTag + " x" + amount + "]";
            }
            return "ItemMaterial[Ore=" + tag + " x" + amount + "]";
        }
        return "ItemMaterial[Item=" + item + ":" + meta + " x" + amount + (nbt != null ? " (Has NBT)" : "") + "]";
    }

    @Override
    public boolean test(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return false;
        }

        if (this.tag != null && !this.tag.isEmpty()) {
            if (isRegistryTag(this.tag)) {
                try {
                    return TagHelpers.hasTag(stack, getTagKey());
                } catch (RuntimeException ignored) {
                    return false;
                }
            }

            List<ItemStack> ores = OreDictionary.getOres(this.tag);
            if (ores != null) {
                for (ItemStack oreStack : ores) {
                    if (OreDictionary.itemMatches(oreStack, stack, false)) {
                        return true;
                    }
                }
            }
            return false;
        }

        Item targetItem = getItem();
        if (targetItem == null || stack.getItem() != targetItem) {
            return false;
        }

        if (this.meta != OreDictionary.WILDCARD_VALUE && this.meta != stack.getItemDamage()) {
            return false;
        }

        return this.nbt == null || this.nbt.equals(ItemHelpers.getTagCompound(stack));
    }

    @Override
    public void toNetwork(ExtendedBuffer buffer) throws IOException {
        int mode = 0;
        if (this.tag != null && !this.tag.isEmpty()) {
            mode = isRegistryTag(this.tag) ? 2 : 1;
        }

        buffer.writeInt(mode);

        if (mode == 2 || mode == 1) {
            buffer.writeString(this.tag);
        } else {
            String registryName = this.name;
            if (registryName == null && getItem() != null) {
                registryName = GameData.getItemRegistry()
                    .getNameForObject(this.item);
            }
            buffer.writeString(registryName != null ? registryName : "");
            buffer.writeInt(this.meta);
        }

        buffer.writeInt(this.amount);

        boolean hasNbt = (this.nbt != null && !this.nbt.hasNoTags());
        buffer.writeBoolean(hasNbt);
        if (hasNbt) {
            buffer.writeNBTTagCompoundToBuffer(this.nbt);
        }
    }

    @Override
    public void fromNetwork(ExtendedBuffer buffer) throws IOException {
        this.item = null;
        this.cachedTagKey = null;
        this.meta = 0;
        this.unknownProperties.clear();

        int mode = buffer.readInt();
        if (mode == 2 || mode == 1) {
            this.tag = buffer.readString();
            this.name = null;
        } else if (mode == 0) {
            this.name = buffer.readString();
            if (this.name.isEmpty()) this.name = null;
            this.meta = buffer.readInt();
            this.tag = null;
        } else {
            throw new IOException("Unknown ItemMaterial mode: " + mode);
        }

        this.amount = buffer.readInt();

        boolean hasNbt = buffer.readBoolean();
        if (hasNbt) {
            this.nbt = buffer.readNBTTagCompoundFromBuffer();
        } else {
            this.nbt = null;
        }
    }
}
