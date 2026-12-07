package ruiseki.okcore.block.state;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableTable;

import ruiseki.okcore.block.state.property.IListedProperty;
import ruiseki.okcore.block.state.property.IProperty;
import ruiseki.okcore.block.state.property.IUnlistedProperty;
import ruiseki.okcore.datastructure.BlockPos;

public interface IBlockState {

    // Listed Properties

    <T extends Comparable<T>> T getValue(IListedProperty<T> property);

    <T extends Comparable<T>, V extends T> IBlockState withProperty(IListedProperty<T> property, V value);

    // Unlisted Properties

    Collection<IUnlistedProperty<?>> getUnlistedNames();

    <T> T getValue(IUnlistedProperty<T> property);

    <T> IBlockState withProperty(IUnlistedProperty<T> property, T value);

    ImmutableMap<IUnlistedProperty<?>, Optional<?>> getUnlistedProperties();

    IBlockState getClean();

    IBlockState resolveUnlistedProperties(IBlockAccess world, BlockPos pos);

    IBlockState resolveUnlistedProperties(ItemStack stack, @Nullable World world,
        @Nullable EntityLivingBase livingBase);

    // Property Definitions

    ImmutableMap<IListedProperty<?>, Comparable<?>> getProperties();

    ImmutableTable<IListedProperty<?>, Comparable<?>, IBlockState> getPropertyValueTable();

    Collection<IProperty<?>> getPropertyKeys();

    // Block Information
    boolean equals(Object obj);

    int hashCode();

    String toString();

    @NotNull
    Block getBlock();

    Map<String, String> toMap();

    NBTTagCompound serialize();

    IBlockState deserialize(NBTTagCompound nbt);
}
