package ruiseki.okcore.block.state.property;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import org.jetbrains.annotations.Nullable;

import ruiseki.okcore.datastructure.BlockPos;

public interface IUnlistedProperty<T> extends IProperty<T> {

    // Block context
    T getValue(IBlockAccess world, BlockPos pos);

    void setValue(World world, BlockPos pos, T value);

    // Item context
    T getValue(ItemStack stack, @Nullable IBlockAccess world, @Nullable EntityLivingBase livingBase);

    void setValue(ItemStack stack, @Nullable World world, @Nullable EntityLivingBase livingBase, T value);
}
