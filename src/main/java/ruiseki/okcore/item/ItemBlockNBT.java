package ruiseki.okcore.item;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import ruiseki.okcore.block.BlockTile;
import ruiseki.okcore.helper.ItemHelpers;

/**
 * An extended {@link ItemBlockMetadata} that will add the NBT data that is stored inside
 * the item to the placed {@link TileEntity} for the blockState.
 * Subinstances of {@link BlockTile} will perform the inverse
 * operation, being
 * that broken blocks will save the NBT data inside the dropped {@link ItemBlock}.
 *
 * @author rubensworks
 *
 */
public class ItemBlockNBT extends ItemBlockMetadata {

    /**
     * Make a new instance.
     *
     * @param block The blockState instance.
     */
    public ItemBlockNBT(Block block) {
        super(block);
        this.setMaxStackSize(1);
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ, int metadata) {
        if (super.placeBlockAt(stack, player, world, x, y, z, side, hitX, hitY, hitZ, metadata)) {
            TileEntity tile = world.getTileEntity(x, y, z);
            NBTTagCompound itemTag = ItemHelpers.getTagCompound(stack);

            if (tile != null && itemTag != null) {
                // The item's tag goes over the tile entity's own one, because reading it alone would reset whatever it
                // does not contain. The position must always be the placed one: the item has none, or the original's if
                // the block was picked, and a tile entity saved with a wrong position makes the chunk fail to load.
                NBTTagCompound tag = new NBTTagCompound();
                tile.writeToNBT(tag);
                merge(tag, itemTag);
                tag.setInteger("x", x);
                tag.setInteger("y", y);
                tag.setInteger("z", z);
                tile.readFromNBT(tag);
                itemStackDataToTile(stack, tile);
            }

            return true;
        }

        return false;
    }

    private static void merge(NBTTagCompound target, NBTTagCompound source) {
        for (Object name : source.func_150296_c()) {
            String key = (String) name;
            NBTBase value = source.getTag(key);
            if (value instanceof NBTTagCompound compound && target.hasKey(key, 10)) {
                merge(target.getCompoundTag(key), compound);
            } else {
                target.setTag(key, value.copy());
            }
        }
    }

    /**
     * Read additional info about the item into the tile.
     *
     * @param tile      The tile that is being created.
     * @param itemStack The item that is placed.
     */
    protected void itemStackDataToTile(ItemStack itemStack, TileEntity tile) {

    }
}
