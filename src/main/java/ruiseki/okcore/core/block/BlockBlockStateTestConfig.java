package ruiseki.okcore.core.block;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import ruiseki.okcore.OKCore;
import ruiseki.okcore.config.extendedconfig.BlockConfig;
import ruiseki.okcore.inventory.EntityEquipmentSlot;
import ruiseki.okcore.item.IItemModelInfo;
import ruiseki.okcore.item.ItemBlockMetadata;

public class BlockBlockStateTestConfig extends BlockConfig {

    /**
     * The unique instance.
     */
    public static BlockBlockStateTestConfig _instance;

    /**
     * Make a new instance.
     */
    public BlockBlockStateTestConfig() {
        super(OKCore._instance, true, "blockstate_test", null, itemConfig -> new BlockBlockStateTest());
    }

    @Override
    public Class<? extends Item> getItemBlockClass() {
        return ItemBlockState.class;
    }

    public static class ItemBlockState extends ItemBlockMetadata implements IItemModelInfo {

        public ItemBlockState(Block block) {
            super(block);
        }

        @Override
        public boolean isValidArmor(ItemStack stack, int armorType, Entity entity) {
            return EntityEquipmentSlot.HEAD.getIndex() == armorType;
        }
    }
}
