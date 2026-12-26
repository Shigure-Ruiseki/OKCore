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

import ruiseki.okcore.block.state.property.IListedProperty;
import ruiseki.okcore.block.state.property.IProperty;
import ruiseki.okcore.block.state.property.IUnlistedProperty;
import ruiseki.okcore.datastructure.BlockPos;

public interface IBlockState extends IStateBehaviors, IStateProperties {

    // Listed Properties

    <T extends Comparable<T>> T getValue(IListedProperty<T> property);

    <T extends Comparable<T>, V extends T> IBlockState withProperty(IListedProperty<T> property, V value);

    <T extends Comparable<T>> IBlockState cycleProperty(IListedProperty<T> property);

    // Unlisted Properties

    Collection<IUnlistedProperty<?>> getUnlistedNames();

    <T> T getValue(IUnlistedProperty<T> property);

    <T> IBlockState withProperty(IUnlistedProperty<T> property, T value);

    ImmutableMap<IUnlistedProperty<?>, Optional<?>> getUnlistedProperties();

    IBlockState getClean();

    /**
     * Returns the FastMap value index for a listed property.
     */
    int getFastMapValueIndex(int propertyIndex);

    /**
     * Returns this state's FastMap state index.
     */
    int getFastMapIndex();

    /**
     * Returns the FastMap partial index for a property/value pair.
     */
    int getFastMapPartialIndex(int propertyIndex, int valueIndex);

    /**
     * Returns this state with its listed-property values replaced by the supplied FastMap index.
     * Unlisted properties and the clean-state relationship are preserved.
     */
    IBlockState withSavedValueMapIndex(int mapIndex);

    /** Returns whether this state container defines any listed properties. */
    boolean hasListedProperties();

    /** Returns whether all listed properties currently have their default values. */
    boolean hasDefaultListedProperties();

    IBlockState resolveUnlistedProperties(IBlockAccess world, BlockPos pos);

    IBlockState resolveUnlistedProperties(ItemStack stack, @Nullable World world,
        @Nullable EntityLivingBase livingBase);

    // Property Definitions

    ImmutableMap<IListedProperty<?>, Comparable<?>> getProperties();

    Collection<IProperty<?>> getPropertyKeys();

    // Block Information
    @Override
    boolean equals(Object obj);

    @Override
    int hashCode();

    @Override
    String toString();

    @NotNull
    Block getBlock();

    Map<String, String> toMap();

    NBTTagCompound serialize();

    IBlockState deserialize(@Nullable NBTTagCompound nbt);
}
