
package ruiseki.okcore.block.state;

import java.util.Collection;
import java.util.Collections;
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

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableTable;
import com.google.common.collect.Maps;
import com.google.common.collect.Table;

import ruiseki.okcore.block.state.property.IListedProperty;
import ruiseki.okcore.block.state.property.IProperty;
import ruiseki.okcore.block.state.property.IUnlistedProperty;
import ruiseki.okcore.datastructure.BlockPos;
import ruiseki.okcore.helper.Helpers;

public class BlockState implements IBlockState {

    private final Block block;
    private final ImmutableMap<IListedProperty<?>, Comparable<?>> properties;
    protected ImmutableTable<IListedProperty<?>, Comparable<?>, IBlockState> propertyValueTable;
    private final ImmutableMap<IUnlistedProperty<?>, Optional<?>> unlistedProperties;
    private final IBlockState cleanState;

    protected BlockState(Block blockIn, ImmutableMap<IListedProperty<?>, Comparable<?>> propertiesIn,
        ImmutableMap<IUnlistedProperty<?>, Optional<?>> unlistedProperties) {
        this(blockIn, propertiesIn, unlistedProperties, null, null);
    }

    protected BlockState(Block blockIn, ImmutableMap<IListedProperty<?>, Comparable<?>> propertiesIn,
        ImmutableMap<IUnlistedProperty<?>, Optional<?>> unlistedProperties,
        ImmutableTable<IListedProperty<?>, Comparable<?>, IBlockState> propertyValueTable, IBlockState clean) {
        this.block = blockIn;
        this.properties = propertiesIn;
        this.propertyValueTable = propertyValueTable;
        this.unlistedProperties = unlistedProperties;
        this.cleanState = clean == null ? this : clean;
    }

    @Override
    public Collection<IProperty<?>> getPropertyKeys() {
        return Collections.unmodifiableCollection(this.properties.keySet());
    }

    @Override
    public <T extends Comparable<T>> T getValue(IListedProperty<T> property) {
        Comparable<?> comparable = this.properties.get(property);
        if (comparable == null) {
            throw new IllegalArgumentException(
                "Cannot get property " + property + " as it does not exist in " + this.block);
        } else {
            return property.getType()
                .cast(comparable);
        }
    }

    @Override
    public <T extends Comparable<T>, V extends T> IBlockState withProperty(IListedProperty<T> property, V value) {
        Comparable<?> comparable = this.properties.get(property);
        IBlockState clean = null;
        if (comparable == null) {
            throw new IllegalArgumentException(
                "Cannot set property " + property + " as it does not exist in " + this.block);
        } else if (comparable == value) {
            clean = this;
        } else {
            IBlockState iblockstate = this.propertyValueTable.get(property, value);
            if (iblockstate == null) {
                throw new IllegalArgumentException(
                    "Cannot set property " + property
                        + " to "
                        + value
                        + " on block "
                        + Helpers.getLocation(this.block)
                        + ", it is not an allowed value");
            } else {
                clean = iblockstate;
            }
        }

        if (clean == this.cleanState) {
            return this;
        }

        if (this == this.cleanState) { // no dynamic properties present, looking up in the normal table
            return clean;
        }

        return new BlockState(
            getBlock(),
            clean.getProperties(),
            unlistedProperties,
            clean.getPropertyValueTable(),
            this.cleanState);
    }

    @Override
    public ImmutableMap<IListedProperty<?>, Comparable<?>> getProperties() {
        return properties;
    }

    @Override
    public ImmutableTable<IListedProperty<?>, Comparable<?>, IBlockState> getPropertyValueTable() {
        return propertyValueTable;
    }

    @Override
    public @NotNull Block getBlock() {
        return this.block;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof BlockState other)) return false;
        return Objects.equals(this.block, other.block) && Objects.equals(this.properties, other.properties)
            && Objects.equals(this.unlistedProperties, other.unlistedProperties);
    }

    @Override
    public int hashCode() {
        return this.properties.hashCode();
    }

    public void buildPropertyValueTable(Map<Map<IListedProperty<?>, Comparable<?>>, BlockState> map) {
        if (this.propertyValueTable != null) {
            throw new IllegalStateException();
        } else {
            Table<IListedProperty<?>, Comparable<?>, IBlockState> table = HashBasedTable.create();
            for (Map.Entry<IListedProperty<?>, Comparable<?>> iListedPropertyComparableEntry : this.properties
                .entrySet()) {
                IListedProperty<?> iproperty = iListedPropertyComparableEntry.getKey();

                for (Comparable<?> comparable : iproperty.getAllowedValues()) {
                    if (comparable != iListedPropertyComparableEntry.getValue()) {
                        table.put(iproperty, comparable, map.get(this.getPropertiesWithValue(iproperty, comparable)));
                    }
                }
            }
            this.propertyValueTable = ImmutableTable.copyOf(table);
        }
    }

    private Map<IListedProperty<?>, Comparable<?>> getPropertiesWithValue(IListedProperty<?> property,
        Comparable<?> value) {
        Map<IListedProperty<?>, Comparable<?>> map = Maps.newHashMap(this.properties);
        map.put(property, value);
        return map;
    }

    @Override
    public <T> IBlockState withProperty(IUnlistedProperty<T> property, T value) {
        Optional<?> oldValue = unlistedProperties.get(property);
        if (oldValue == null) {
            throw new IllegalArgumentException(
                "Cannot set unlisted property " + property + " as it does not exist in " + this.block);
        }
        if (Objects.equals(oldValue.orElse(null), value)) {
            return this;
        }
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
        for (Map.Entry<IUnlistedProperty<?>, Optional<?>> entry : unlistedProperties.entrySet()) {
            IUnlistedProperty<?> key = entry.getKey();
            Optional<?> newValue = key.equals(property) ? Optional.ofNullable(value) : entry.getValue();
            if (newValue.isPresent()) clean = false;
            builder.put(key, newValue);
        }
        if (clean) { // no dynamic properties, lookup normal state
            return cleanState;
        }
        return new BlockState(getBlock(), getProperties(), builder.build(), propertyValueTable, this.cleanState);
    }

    @Override
    public Collection<IUnlistedProperty<?>> getUnlistedNames() {
        return unlistedProperties.keySet();
    }

    @Override
    public <T> T getValue(IUnlistedProperty<T> property) {
        Optional<?> value = unlistedProperties.get(property);
        if (value == null) {
            throw new IllegalArgumentException(
                "Cannot get unlisted property " + property + " as it does not exist in " + this.block);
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
        return unlistedProperties;
    }

    @Override
    public IBlockState getClean() {
        return cleanState;
    }

    @Override
    public Map<String, String> toMap() {
        Map<String, String> map = new LinkedHashMap<>();

        // Listed properties
        for (Map.Entry<IListedProperty<?>, Comparable<?>> entry : properties.entrySet()) {
            IListedProperty property = entry.getKey();
            map.put(property.getName(), property.getName(entry.getValue()));
        }

        // Unlisted properties
        for (Map.Entry<IUnlistedProperty<?>, Optional<?>> entry : unlistedProperties.entrySet()) {
            IUnlistedProperty property = entry.getKey();
            String value = entry.getValue()
                .map(Object::toString)
                .orElse("null");

            map.put(property.getName(), value);
        }

        return Collections.unmodifiableMap(map);
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        builder.append(Helpers.getLocation(this.block));

        if (!properties.isEmpty()) {
            builder.append('[');
            boolean first = true;

            for (Map.Entry<IListedProperty<?>, Comparable<?>> entry : properties.entrySet()) {
                if (!first) builder.append(',');
                first = false;

                builder.append(
                    entry.getKey()
                        .getName())
                    .append('=')
                    .append(((IListedProperty) entry.getKey()).getName(entry.getValue()));
            }

            builder.append(']');
        }

        if (!unlistedProperties.isEmpty()) {
            builder.append('{');
            boolean first = true;

            for (Map.Entry<IUnlistedProperty<?>, Optional<?>> entry : unlistedProperties.entrySet()) {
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
        T value = property.getValue(world, pos);
        return state.withProperty(property, value);
    }

    private static <T> IBlockState resolvePropertyCaptured(IBlockState state, IUnlistedProperty<T> property,
        ItemStack stack, World world, EntityLivingBase livingBase) {
        T value = property.getValue(stack, world, livingBase);
        return state.withProperty(property, value);
    }

    @Override
    public NBTTagCompound serialize() {
        NBTTagCompound nbt = new NBTTagCompound();

        for (Map.Entry<IListedProperty<?>, Comparable<?>> entry : properties.entrySet()) {
            IListedProperty<?> property = entry.getKey();
            Comparable<?> value = entry.getValue();

            nbt.setString(property.getName(), ((IListedProperty) property).valueToString(value));
        }

        return nbt;
    }

    @Override
    public IBlockState deserialize(NBTTagCompound nbt) {
        if (nbt == null) return this.getClean();

        IBlockState state = this.getClean();
        for (IListedProperty<?> property : properties.keySet()) {
            String name = property.getName();
            if (!nbt.hasKey(name, 8)) continue;

            Optional<?> parsedValue = property.parseValue(nbt.getString(name));
            if (parsedValue.isEmpty()) continue;

            state = state.withProperty((IListedProperty) property, (Comparable) parsedValue.get());
        }

        return state;
    }
}
