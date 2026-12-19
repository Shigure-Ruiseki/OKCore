package ruiseki.okcore.block.state;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

import javax.annotation.Nonnull;

import net.minecraft.block.Block;
import net.minecraftforge.common.MinecraftForge;

import com.google.common.collect.ImmutableCollection;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.ImmutableSortedMap;
import com.google.common.collect.Lists;
import com.google.common.collect.UnmodifiableIterator;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import ruiseki.okcore.block.state.property.IListedProperty;
import ruiseki.okcore.block.state.property.IProperty;
import ruiseki.okcore.block.state.property.IUnlistedProperty;
import ruiseki.okcore.datastructure.fastmap.FastMap;
import ruiseki.okcore.event.blockstate.BlockStateContainerEvent;

public class BlockStateContainer {

    private static final Pattern NAME_PATTERN = Pattern.compile("^[a-z0-9_]+$");

    private final Block block;
    private final ImmutableSortedMap<String, IListedProperty<?>> properties;
    private final ImmutableList<IBlockState> validStates;
    private final ImmutableSet<IUnlistedProperty<?>> unlistedProperties;

    public BlockStateContainer(@Nonnull Block block, IListedProperty<?>[] properties,
        IUnlistedProperty<?>[] unlistedProperties) {
        this(block, properties, buildUnlistedMap(unlistedProperties));
    }

    public static ImmutableMap<IUnlistedProperty<?>, Optional<?>> buildUnlistedMap(
        IUnlistedProperty<?>[] unlistedProperties) {
        ImmutableMap.Builder<IUnlistedProperty<?>, Optional<?>> builder = ImmutableMap.builder();
        for (IUnlistedProperty<?> property : unlistedProperties) {
            builder.put(property, Optional.ofNullable(property.getDefaultValue()));
        }
        return builder.build();
    }

    public BlockStateContainer(Block blockIn, IListedProperty<?>[] properties,
        ImmutableMap<IUnlistedProperty<?>, Optional<?>> unlistedProperties) {
        this.block = blockIn;

        Map<String, IListedProperty<?>> propertyMap = new Object2ObjectOpenHashMap<>();
        for (IListedProperty<?> property : properties) {
            validateProperty(blockIn, property);
            propertyMap.put(property.getName(), property);
        }
        this.properties = ImmutableSortedMap.copyOf(propertyMap);

        long stateCount = 1;
        for (IListedProperty<?> property : this.properties.values()) {
            stateCount *= property.getAllowedValues()
                .size();
            if (stateCount > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("Too many block states: " + stateCount);
            }
        }

        List<BlockState> states = new ArrayList<>((int) stateCount);
        List<IListedProperty<?>> propertyList = new ArrayList<>(this.properties.values());
        for (int stateIndex = 0; stateIndex < stateCount; stateIndex++) {
            states.add(new BlockState(blockIn, unlistedProperties));
        }

        this.validStates = ImmutableList.copyOf(states);
        FastMap<BlockState> fastMap = new FastMap<>(propertyList, states, false);
        for (int i = 0; i < states.size(); i++) {
            states.get(i)
                .initializeFastMap(fastMap, fastMap.getInputStateIndex(i));
        }

        ImmutableSet.Builder<IUnlistedProperty<?>> unlistedBuilder = ImmutableSet.builder();
        unlistedBuilder.addAll(unlistedProperties.keySet());
        this.unlistedProperties = unlistedBuilder.build();
    }

    public static <T extends Comparable<T>> String validateProperty(Block block, IListedProperty<T> property) {
        String name = property.getName();
        if (!NAME_PATTERN.matcher(name)
            .matches()) {
            throw new IllegalArgumentException("Block: " + block.getClass() + " has invalidly named property: " + name);
        }
        for (T value : property.getAllowedValues()) {
            String valueName = property.getName(value);
            if (!NAME_PATTERN.matcher(valueName)
                .matches()) {
                throw new IllegalArgumentException(
                    "Block: " + block
                        .getClass() + " has property: " + name + " with invalidly named value: " + valueName);
            }
        }
        return name;
    }

    public ImmutableList<IBlockState> getValidStates() {
        return validStates;
    }

    public List<Iterable<Comparable<?>>> getAllowedValues() {
        List<Iterable<Comparable<?>>> values = Lists.newArrayList();
        ImmutableCollection<IListedProperty<?>> listedProperties = properties.values();
        UnmodifiableIterator<IListedProperty<?>> iterator = listedProperties.iterator();
        while (iterator.hasNext()) {
            IListedProperty<?> property = iterator.next();
            values.add((Iterable<Comparable<?>>) property.getAllowedValues());
        }
        return values;
    }

    public IBlockState getBaseState() {
        return this.validStates.getFirst();
    }

    public Block getBlock() {
        return this.block;
    }

    public Collection<IListedProperty<?>> getProperties() {
        return this.properties.values();
    }

    public Collection<IUnlistedProperty<?>> getUnlistedProperties() {
        return this.unlistedProperties;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof BlockStateContainer other)) return false;
        return this.block.equals(other.block) && this.properties.equals(other.properties)
            && this.unlistedProperties.equals(other.unlistedProperties);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.block, this.properties, this.unlistedProperties);
    }

    @Override
    public String toString() {
        return "BlockStateContainer{" + "block="
            + this.block
            + ", properties="
            + this.properties.keySet()
            + ", validStates="
            + this.validStates.size()
            + '}';
    }

    public static class Builder {

        private final Block block;
        private final List<IListedProperty<?>> listedProperties = new ArrayList<>();
        private final List<IUnlistedProperty<?>> unlistedProperties = new ArrayList<>();

        public Builder(Block block) {
            if (block == null) throw new IllegalArgumentException("Block cannot be null");
            this.block = block;
        }

        public Builder add(IListedProperty<?> property) {
            if (property == null) throw new IllegalArgumentException("Property cannot be null");
            this.listedProperties.add(property);
            return this;
        }

        public Builder add(IListedProperty<?>[] properties) {
            if (properties == null) throw new IllegalArgumentException("Properties cannot be null");
            for (IListedProperty<?> property : properties) this.add(property);
            return this;
        }

        public Builder add(IUnlistedProperty<?> property) {
            if (property == null) throw new IllegalArgumentException("Property cannot be null");
            this.unlistedProperties.add(property);
            return this;
        }

        public Builder add(IUnlistedProperty<?>[] properties) {
            if (properties == null) throw new IllegalArgumentException("Properties cannot be null");
            for (IUnlistedProperty<?> property : properties) add(property);
            return this;
        }

        public Builder add(IProperty<?>... properties) {
            if (properties == null) throw new IllegalArgumentException("Properties cannot be null");
            for (IProperty<?> property : properties) {
                if (property instanceof IUnlistedProperty<?>unlisted) {
                    add(unlisted);
                } else if (property instanceof IListedProperty<?>listed) {
                    add(listed);
                } else {
                    throw new IllegalArgumentException(
                        "Unsupported property type: " + property.getClass()
                            .getName());
                }
            }
            return this;
        }

        public BlockStateContainer build() {
            MinecraftForge.EVENT_BUS.post(new BlockStateContainerEvent.Build(this.block, this));
            return new BlockStateContainer(
                this.block,
                this.listedProperties.toArray(new IListedProperty<?>[0]),
                this.unlistedProperties.toArray(new IUnlistedProperty<?>[0]));
        }
    }
}
