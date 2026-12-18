package ruiseki.okcore.block.state.property.unlisted;

import java.util.Optional;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.gtnewhorizon.gtnhlib.blockstate.core.BlockProperty;
import com.gtnewhorizon.gtnhlib.blockstate.core.BlockPropertyTrait;

import ruiseki.okcore.block.state.property.IUnlistedProperty;
import ruiseki.okcore.datastructure.BlockPos;

public final class MetaProperty implements IUnlistedProperty<Integer>, BlockProperty<Integer> {

    public static final MetaProperty INSTANCE = new MetaProperty();

    private static final String NAME = "meta";
    private static final Integer DEFAULT_VALUE = 0;

    private MetaProperty() {}

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public Class<Integer> getType() {
        return Integer.class;
    }

    @Override
    public boolean isValid(Integer value) {
        return value != null;
    }

    @Override
    public Integer getDefaultValue() {
        return DEFAULT_VALUE;
    }

    @Override
    public Optional<Integer> parseValue(String value) {
        try {
            return Optional.of(Integer.parseInt(value));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    @Override
    public String valueToString(Integer value) {
        return Integer.toString(value);
    }

    @Override
    public String stringify(Integer value) {
        return this.valueToString(value);
    }

    @Override
    public Integer parse(String value) {
        return this.parseValue(value)
            .orElseThrow(
                () -> new IllegalArgumentException("Invalid value '" + value + "' for property '" + NAME + "'"));
    }

    @Override
    public boolean hasTrait(BlockPropertyTrait trait) {
        return switch (trait) {
            case SupportsWorld, WorldMutable, SupportsStacks -> true;
            default -> false;
        };
    }

    @Override
    public Integer getValue(IBlockAccess world, BlockPos pos) {
        return pos.getBlockMetadata(world);
    }

    @Override
    public void setValue(World world, BlockPos pos, Integer value) {
        pos.setBlockMetadata(world, value, 2);
    }

    @Override
    public Integer getValue(ItemStack stack, IBlockAccess world, EntityLivingBase livingBase) {
        return stack.getItemDamage();
    }

    @Override
    public void setValue(ItemStack stack, World world, EntityLivingBase livingBase, Integer value) {
        stack.setItemDamage(value);
    }

    @Override
    public Integer getValue(IBlockAccess world, int x, int y, int z) {
        return this.getValue(world, new BlockPos(x, y, z));
    }

    @Override
    public void setValue(World world, int x, int y, int z, Integer value) {
        this.setValue(world, new BlockPos(x, y, z), value);
    }

    @Override
    public Integer getValue(ItemStack stack) {
        return this.getValue(stack, null, null);
    }

    @Override
    public String toString() {
        return NAME;
    }
}
