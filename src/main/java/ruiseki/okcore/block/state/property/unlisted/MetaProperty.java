package ruiseki.okcore.block.state.property.unlisted;

import java.util.Optional;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import org.jetbrains.annotations.Nullable;

import ruiseki.okcore.block.state.property.IUnlistedProperty;
import ruiseki.okcore.datastructure.BlockPos;

public final class MetaProperty implements IUnlistedProperty<Integer> {

    private static final String NAME = "meta";
    private static final Integer DEFAULT_VALUE = 0;

    private MetaProperty() {}

    public static MetaProperty create() {
        return new MetaProperty();
    }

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
    public Integer getValue(IBlockAccess world, BlockPos pos) {
        return pos.getBlockMetadata(world);
    }

    @Override
    public void setValue(World world, BlockPos pos, Integer value) {
        pos.setBlockMetadata(world, value, 2);
    }

    @Override
    public Integer getValue(ItemStack stack, @Nullable IBlockAccess world, @Nullable EntityLivingBase livingBase) {
        return stack.getItemDamage();
    }

    @Override
    public void setValue(ItemStack stack, @Nullable World world, @Nullable EntityLivingBase livingBase, Integer value) {
        stack.setItemDamage(value);
    }

    @Override
    public String toString() {
        return NAME;
    }
}
