package ruiseki.okcore.block.state;

import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;

import ruiseki.okcore.block.state.property.IListedProperty;
import ruiseki.okcore.block.state.property.IProperty;
import ruiseki.okcore.block.state.property.IUnlistedProperty;
import ruiseki.okcore.datastructure.BlockPos;
import ruiseki.okcore.datastructure.fastmap.FastMap;
import ruiseki.okcore.helper.Helpers;

public class BlockState implements IBlockState {

    private final Block block;

    /*
     * Kept only as a lazily-created compatibility view for callers of
     * IBlockState#getProperties(). Normal state access reads directly from FastMap.
     */
    private volatile ImmutableMap<IListedProperty<?>, Comparable<?>> properties;
    private final ImmutableMap<IUnlistedProperty<?>, Optional<?>> unlistedProperties;

    private FastMap<BlockState> fastMap;
    private int fastMapIndex = -1;
    private final IBlockState cleanState;

    protected BlockState(Block blockIn, ImmutableMap<IUnlistedProperty<?>, Optional<?>> unlistedProperties) {
        this.block = blockIn;
        this.unlistedProperties = unlistedProperties;
        this.cleanState = this;
    }

    protected BlockState(Block blockIn, ImmutableMap<IListedProperty<?>, Comparable<?>> propertiesIn,
        ImmutableMap<IUnlistedProperty<?>, Optional<?>> unlistedProperties) {
        this.block = blockIn;
        this.properties = propertiesIn;
        this.unlistedProperties = unlistedProperties;
        this.cleanState = this;
    }

    public BlockState(Block blockIn, FastMap<BlockState> fastMap, int fastMapIndex,
        ImmutableMap<IUnlistedProperty<?>, Optional<?>> unlistedProperties, IBlockState clean) {
        this.block = blockIn;
        this.fastMap = fastMap;
        this.fastMapIndex = fastMapIndex;
        this.unlistedProperties = unlistedProperties;
        this.cleanState = clean == null ? this : clean;
    }

    public void initializeFastMap(FastMap<BlockState> fastMap, int index) {
        this.fastMap = fastMap;
        this.fastMapIndex = index;
    }

    @Override
    public int getFastMapValueIndex(int propertyIndex) {
        return this.fastMap.getValueIndex(this.fastMapIndex, propertyIndex);
    }

    @Override
    public int getFastMapIndex() {
        return this.fastMapIndex;
    }

    @Override
    public int getFastMapPartialIndex(int propertyIndex, int valueIndex) {
        return this.fastMap.getKey(propertyIndex)
            .getPartialMapIndex(valueIndex);
    }

    @Override
    public IBlockState withSavedValueMapIndex(int mapIndex) {
        BlockState target = this.fastMap.getValueAtIndex(mapIndex);
        if (target == null) return this;
        if (target.fastMapIndex == this.fastMapIndex) return this;
        if (this == this.cleanState) return target;
        return new BlockState(
            this.block,
            target.fastMap,
            target.fastMapIndex,
            this.unlistedProperties,
            this.cleanState);
    }

    @Override
    public boolean hasListedProperties() {
        return this.fastMap.getPropertyCount() != 0;
    }

    @Override
    public boolean hasDefaultListedProperties() {
        if (!(this.block instanceof IBlockStateNative nativeBlock)) return false;

        IBlockState defaultState = nativeBlock.okcore$getDefaultState();
        return defaultState instanceof BlockState defaultBlockState && this.fastMap == defaultBlockState.fastMap
            && this.fastMapIndex == defaultBlockState.fastMapIndex;
    }

    @Override
    public Collection<IProperty<?>> getPropertyKeys() {
        return ImmutableList.<IProperty<?>>copyOf(this.fastMap.getPropertyKeys());
    }

    @Override
    public <T extends Comparable<T>> T getValue(IListedProperty<T> property) {
        int propertyIndex = this.fastMap.getPropertyIndex(property);
        if (propertyIndex < 0) {
            throw new IllegalArgumentException(
                "Cannot get property " + property + " as it does not exist in " + this.block);
        }
        return property.getType()
            .cast(this.fastMap.getValue(this.fastMapIndex, propertyIndex));
    }

    @Override
    public <T extends Comparable<T>, V extends T> IBlockState withProperty(IListedProperty<T> property, V value) {
        BlockState neighbor = this.fastMap.with(this.fastMapIndex, property, value);
        if (neighbor == null) {
            if (this.fastMap.getPropertyIndex(property) < 0) {
                throw new IllegalArgumentException(
                    "Cannot set property " + property + " as it does not exist in " + this.block);
            }
            throw new IllegalArgumentException(
                "Cannot set property " + property
                    + " to "
                    + value
                    + " on block "
                    + Helpers.getLocation(this.block)
                    + ", it is not an allowed value");
        }

        if (neighbor == this.cleanState) return this;
        if (this == this.cleanState) return neighbor;

        return new BlockState(
            this.block,
            neighbor.fastMap,
            neighbor.fastMapIndex,
            this.unlistedProperties,
            this.cleanState);
    }

    @Override
    public <T extends Comparable<T>> IBlockState cycleProperty(IListedProperty<T> property) {
        return this.withProperty(property, cyclePropertyValue(property.getAllowedValues(), this.getValue(property)));
    }

    protected static <T> T cyclePropertyValue(Collection<T> values, T currentValue) {
        Iterator<T> iterator = values.iterator();

        while (iterator.hasNext()) {
            if (iterator.next()
                .equals(currentValue)) {
                if (iterator.hasNext()) {
                    return iterator.next();
                }

                return values.iterator()
                    .next();
            }
        }

        return iterator.next();
    }

    @Override
    public ImmutableMap<IListedProperty<?>, Comparable<?>> getProperties() {
        ImmutableMap<IListedProperty<?>, Comparable<?>> result = this.properties;
        if (result != null) return result;

        synchronized (this) {
            result = this.properties;
            if (result == null) {
                ImmutableMap.Builder<IListedProperty<?>, Comparable<?>> builder = ImmutableMap.builder();
                for (int i = 0; i < this.fastMap.getPropertyCount(); i++) {
                    builder.put(this.fastMap.getProperty(i), this.fastMap.getValue(this.fastMapIndex, i));
                }
                result = builder.build();
                this.properties = result;
            }
        }
        return result;
    }

    @Override
    public @NotNull Block getBlock() {
        return this.block;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof BlockState other)) return false;
        if (!Objects.equals(this.block, other.block)
            || this.fastMap.getPropertyCount() != other.fastMap.getPropertyCount()
            || !Objects.equals(this.unlistedProperties, other.unlistedProperties)) {
            return false;
        }
        for (int i = 0; i < this.fastMap.getPropertyCount(); i++) {
            IListedProperty<?> property = this.fastMap.getProperty(i);
            int otherIndex = other.fastMap.getPropertyIndex(property);
            if (otherIndex < 0 || !Objects.equals(
                this.fastMap.getValue(this.fastMapIndex, i),
                other.fastMap.getValue(other.fastMapIndex, otherIndex))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int hashCode() {
        int listedPropertiesHash = 0;
        for (int i = 0; i < this.fastMap.getPropertyCount(); i++) {
            IListedProperty<?> property = this.fastMap.getProperty(i);
            listedPropertiesHash += Objects.hashCode(property)
                ^ Objects.hashCode(this.fastMap.getValue(this.fastMapIndex, i));
        }
        return Objects.hash(this.block, listedPropertiesHash, this.unlistedProperties);
    }

    @Override
    public <T> IBlockState withProperty(IUnlistedProperty<T> property, T value) {
        Optional<?> oldValue = this.unlistedProperties.get(property);
        if (oldValue == null) {
            throw new IllegalArgumentException(
                "Cannot set unlisted property " + property + " as it does not exist in " + block);
        }
        if (Objects.equals(oldValue.orElse(null), value)) return this;
        if (!property.isValid(value)) {
            throw new IllegalArgumentException(
                "Cannot set unlisted property " + property
                    + " to "
                    + value
                    + " on block "
                    + Helpers.getLocation(this.block)
                    + ", it is not an allowed value");
        }

        boolean clean = true;
        ImmutableMap.Builder<IUnlistedProperty<?>, Optional<?>> builder = ImmutableMap.builder();
        for (Map.Entry<IUnlistedProperty<?>, Optional<?>> entry : this.unlistedProperties.entrySet()) {
            IUnlistedProperty<?> key = entry.getKey();
            Optional<?> newValue = key.equals(property) ? Optional.ofNullable(value) : entry.getValue();
            if (newValue.isPresent()) clean = false;
            builder.put(key, newValue);
        }
        if (clean) return this.cleanState;

        return new BlockState(this.block, this.fastMap, this.fastMapIndex, builder.build(), this.cleanState);
    }

    @Override
    public Collection<IUnlistedProperty<?>> getUnlistedNames() {
        return this.unlistedProperties.keySet();
    }

    @Override
    public <T> T getValue(IUnlistedProperty<T> property) {
        Optional<?> value = this.unlistedProperties.get(property);
        if (value == null) {
            throw new IllegalArgumentException(
                "Cannot get unlisted property " + property + " as it does not exist in " + block);
        }
        return value.map(property.getType()::cast)
            .orElseGet(property::getDefaultValue);
    }

    @Override
    public IBlockState resolveUnlistedProperties(IBlockAccess world, BlockPos pos) {
        IBlockState state = this;
        for (IUnlistedProperty<?> property : this.unlistedProperties.keySet()) {
            state = resolvePropertyCaptured(state, property, world, pos);
        }
        return state;
    }

    @Override
    public IBlockState resolveUnlistedProperties(ItemStack stack, @Nullable World world,
        @Nullable EntityLivingBase livingBase) {
        IBlockState state = this;
        for (IUnlistedProperty<?> property : this.unlistedProperties.keySet()) {
            state = resolvePropertyCaptured(state, property, stack, world, livingBase);
        }
        return state;
    }

    @Override
    public ImmutableMap<IUnlistedProperty<?>, Optional<?>> getUnlistedProperties() {
        return this.unlistedProperties;
    }

    @Override
    public IBlockState getClean() {
        return this.cleanState;
    }

    @Override
    public Map<String, String> toMap() {
        Map<String, String> map = new LinkedHashMap<>();

        for (int i = 0; i < this.fastMap.getPropertyCount(); i++) {
            IListedProperty property = this.fastMap.getProperty(i);
            Comparable<?> value = this.fastMap.getValue(this.fastMapIndex, i);
            map.put(property.getName(), property.getName(value));
        }

        for (Map.Entry<IUnlistedProperty<?>, Optional<?>> entry : this.unlistedProperties.entrySet()) {
            IUnlistedProperty property = entry.getKey();
            map.put(
                property.getName(),
                entry.getValue()
                    .map(Object::toString)
                    .orElse("null"));
        }
        return Collections.unmodifiableMap(map);
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        builder.append(Helpers.getLocation(this.block));

        if (this.fastMap.getPropertyCount() > 0) {
            builder.append('[');
            boolean first = true;
            for (int i = 0; i < this.fastMap.getPropertyCount(); i++) {
                if (!first) builder.append(',');
                first = false;
                IListedProperty property = this.fastMap.getProperty(i);
                builder.append(property.getName())
                    .append('=')
                    .append(property.getName(this.fastMap.getValue(this.fastMapIndex, i)));
            }
            builder.append(']');
        }

        if (!this.unlistedProperties.isEmpty()) {
            builder.append('{');
            boolean first = true;
            for (Map.Entry<IUnlistedProperty<?>, Optional<?>> entry : this.unlistedProperties.entrySet()) {
                if (!first) builder.append(',');
                first = false;
                builder.append(
                    entry.getKey()
                        .getName())
                    .append('=')
                    .append(
                        entry.getValue()
                            .map(Object::toString)
                            .orElse("null"));
            }
            builder.append('}');
        }
        return builder.toString();
    }

    private static <T> IBlockState resolvePropertyCaptured(IBlockState state, IUnlistedProperty<T> property,
        IBlockAccess world, BlockPos pos) {
        return state.withProperty(property, property.getValue(world, pos));
    }

    private static <T> IBlockState resolvePropertyCaptured(IBlockState state, IUnlistedProperty<T> property,
        ItemStack stack, World world, EntityLivingBase livingBase) {
        return state.withProperty(property, property.getValue(stack, world, livingBase));
    }

    @Override
    public NBTTagCompound serialize() {
        NBTTagCompound nbt = new NBTTagCompound();
        for (int i = 0; i < this.fastMap.getPropertyCount(); i++) {
            IListedProperty<?> property = this.fastMap.getProperty(i);
            nbt.setString(
                property.getName(),
                ((IListedProperty) property).valueToString(this.fastMap.getValue(this.fastMapIndex, i)));
        }
        return nbt;
    }

    @Override
    public IBlockState deserialize(NBTTagCompound nbt) {
        if (nbt == null) return this;

        IBlockState state = this;
        for (int i = 0; i < this.fastMap.getPropertyCount(); i++) {
            IListedProperty<?> property = this.fastMap.getProperty(i);
            String name = property.getName();
            if (!nbt.hasKey(name, 8)) continue;

            Optional<?> parsedValue = property.parseValue(nbt.getString(name));
            if (parsedValue.isPresent()) {
                state = state.withProperty((IListedProperty) property, (Comparable) parsedValue.get());
            }
        }
        return state;
    }
}
