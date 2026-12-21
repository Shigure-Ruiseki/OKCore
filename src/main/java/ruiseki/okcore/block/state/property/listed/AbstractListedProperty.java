
package ruiseki.okcore.block.state.property.listed;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.google.common.collect.ImmutableSet;
import com.gtnewhorizon.gtnhlib.blockstate.core.BlockProperty;
import com.gtnewhorizon.gtnhlib.blockstate.core.BlockPropertyTrait;

import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.block.state.property.IListedProperty;
import ruiseki.okcore.helper.BlockStateHelpers;

public abstract class AbstractListedProperty<T extends Comparable<T>> implements IListedProperty<T>, BlockProperty<T> {

    private final Class<T> valueClass;
    private final String name;

    private final ImmutableSet<T> allowedValues;
    private final Map<String, T> nameToValue;

    protected AbstractListedProperty(String name, Class<T> valueClass, Collection<T> allowedValues,
        Function<T, String> nameProvider) {
        this.name = Objects.requireNonNull(name, "name");
        this.valueClass = Objects.requireNonNull(valueClass, "valueClass");

        if (name.isEmpty()) {
            throw new IllegalArgumentException("Property name cannot be empty");
        }

        Objects.requireNonNull(allowedValues, "allowedValues");
        Objects.requireNonNull(nameProvider, "nameProvider");

        this.allowedValues = ImmutableSet.copyOf(allowedValues);

        if (this.allowedValues.isEmpty()) {
            throw new IllegalArgumentException("Property must have at least one allowed value");
        }

        Map<String, T> values = new LinkedHashMap<>();

        for (T value : this.allowedValues) {
            Objects.requireNonNull(value, "Allowed value");

            if (!valueClass.isInstance(value)) {
                throw new IllegalArgumentException("Invalid value type");
            }

            String serializedName = Objects.requireNonNull(nameProvider.apply(value), "Serialized value name");

            if (values.containsKey(serializedName)) {
                throw new IllegalArgumentException("Multiple values have the same name '" + serializedName + "'");
            }

            values.put(serializedName, value);
        }

        this.nameToValue = Collections.unmodifiableMap(values);
    }

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public Class<T> getType() {
        return this.valueClass;
    }

    @Override
    public boolean isValid(T value) {
        return this.allowedValues.contains(value);
    }

    @Override
    public Collection<T> getAllowedValues() {
        return this.allowedValues;
    }

    @Override
    public Optional<T> parseValue(String value) {
        return Optional.ofNullable(this.nameToValue.get(value));
    }

    @Override
    public String getName(T value) {
        for (Map.Entry<String, T> entry : this.nameToValue.entrySet()) {
            if (entry.getValue()
                .equals(value)) {
                return entry.getKey();
            }
        }

        throw new IllegalArgumentException("Invalid value '" + value + "' for property '" + this.name + "'");
    }

    @Override
    public String valueToString(T value) {
        return this.getName(value);
    }

    @Override
    public T getDefaultValue() {
        return this.allowedValues.asList()
            .get(0);
    }

    @Override
    public String stringify(T value) {
        return this.valueToString(value);
    }

    @Override
    public T parse(String text) {
        return this.parseValue(text)
            .orElseThrow(
                () -> new IllegalArgumentException("Invalid value '" + text + "' for property '" + this.name + "'"));
    }

    @Override
    public String toString() {
        return this.name;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;
        if (!(object instanceof AbstractListedProperty<?>other)) return false;
        return this.valueClass.equals(other.valueClass) && this.name.equals(other.name);
    }

    @Override
    public int hashCode() {
        return 31 * this.valueClass.hashCode() + this.name.hashCode();
    }

    @Override
    public boolean hasTrait(BlockPropertyTrait trait) {
        return switch (trait) {
            case SupportsWorld, WorldMutable, SupportsStacks -> true;
            default -> false;
        };
    }

    @Override
    public T getValue(IBlockAccess world, int x, int y, int z) {
        IBlockState state = BlockStateHelpers.getBlockState(world, x, y, z);
        return state == null ? this.getDefaultValue() : state.getValue(this);
    }

    @Override
    public T getValue(ItemStack stack) {
        IBlockState state = BlockStateHelpers.getBlockState(stack);
        return state == null ? this.getDefaultValue() : state.getValue(this);
    }

    @Override
    public void setValue(World world, int x, int y, int z, T value) {
        IBlockState state = BlockStateHelpers.getBlockState(world, x, y, z);
        if (state == null) return;
        IBlockState newState = state.withProperty(this, value);
        BlockStateHelpers.setBlockState(world, x, y, z, newState);
    }
}
