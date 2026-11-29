package ruiseki.okcore.block.state.property.unlisted;

import java.util.Objects;
import java.util.function.Predicate;

import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.gtnewhorizon.gtnhlib.blockstate.core.BlockProperty;
import com.gtnewhorizon.gtnhlib.blockstate.core.BlockPropertyTrait;

import ruiseki.okcore.block.state.property.IUnlistedProperty;
import ruiseki.okcore.datastructure.BlockPos;

public abstract class AbstractUnlistedProperty<T extends Comparable<T>>
    implements IUnlistedProperty<T>, BlockProperty<T> {

    private final String name;
    private final Class<T> type;
    private final Predicate<T> validator;
    private final T defaultValue;

    protected AbstractUnlistedProperty(String name, Class<T> type, T defaultValue) {
        this(name, type, value -> true, defaultValue);
    }

    protected AbstractUnlistedProperty(String name, Class<T> type, Predicate<T> validator, T defaultValue) {
        this.name = Objects.requireNonNull(name);
        this.type = Objects.requireNonNull(type);
        this.validator = Objects.requireNonNull(validator);

        if (defaultValue != null && !isValid(defaultValue)) {
            throw new IllegalArgumentException("Invalid default value: " + defaultValue);
        }

        this.defaultValue = defaultValue;
    }

    @Override
    public T getDefaultValue() {
        return this.defaultValue;
    }

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public Class<T> getType() {
        return this.type;
    }

    @Override
    public boolean isValid(T value) {
        return this.type.isInstance(value) && this.validator.test(value);
    }

    @Override
    public String toString() {
        return this.name;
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
        return this.getValue(world, new BlockPos(x, y, z));
    }

    @Override
    public void setValue(World world, int x, int y, int z, T value) {
        this.setValue(world, new BlockPos(x, y, z), value);
    }

    @Override
    public T getValue(ItemStack stack) {
        return this.getValue(stack, null, null);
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
}
