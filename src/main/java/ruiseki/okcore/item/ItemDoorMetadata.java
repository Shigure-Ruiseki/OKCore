package ruiseki.okcore.item;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemDoor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ruiseki.okcore.block.BlockDoorBase;
import ruiseki.okcore.block.IBlockRarityProvider;
import ruiseki.okcore.client.gui.tooltip.TooltipBuilder;
import ruiseki.okcore.helper.LangHelpers;

/**
 * Item form for a native-state door block.
 */
public class ItemDoorMetadata extends ItemDoor implements IItemTooltip {

    private final TooltipBuilder tooltipBuilder = new TooltipBuilder();
    protected InformationProviderComponent informationProvider;
    protected IBlockRarityProvider rarity = null;

    protected final BlockDoorBase block;

    public ItemDoorMetadata(Block block) {
        super(block.getMaterial());
        this.block = (BlockDoorBase) block;
        this.block.item = this;
        informationProvider = new InformationProviderComponent(block);
        if (block instanceof IBlockRarityProvider provider) {
            rarity = provider;
        }
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return block.getUnlocalizedName();
    }

    @Override
    public String getUnlocalizedName() {
        return block.getUnlocalizedName();
    }

    @Override
    public CreativeTabs getCreativeTab() {
        return block.getCreativeTabToDisplayOn();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> list, boolean advanced) {
        super.addInformation(stack, player, list, advanced);
        LangHelpers.addOptionalInfo(list, this.getUnlocalizedName(stack));
        informationProvider.addInformation(stack, player, list, advanced);
        TooltipBuilder builder = this.getTooltipBuilder().copy();
        this.addTooltip(builder);
        builder.build(stack, player, list, advanced);
    }

    @Override
    public EnumRarity getRarity(ItemStack itemStack) {
        if (rarity != null) return rarity.getRarity(itemStack);
        return super.getRarity(itemStack);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (side != 1) return false;

        // ItemDoor first uses the clicked block if it is replaceable; otherwise
        // it offsets one block upward because doors can only be placed on top faces.
        if (!world.getBlock(x, y, z).isReplaceable(world, x, y, z)) {
            y++;
        }

        if (!player.canPlayerEdit(x, y, z, side, stack) || !block.canPlaceBlockAt(world, x, y, z)) {
            return false;
        }

        int quadrant = MathHelper.floor_double(player.rotationYaw / 90.0F + 0.5F) & 3;
        ForgeDirection facing = switch (quadrant) {
            case 0 -> ForgeDirection.SOUTH;
            case 1 -> ForgeDirection.WEST;
            case 2 -> ForgeDirection.NORTH;
            default -> ForgeDirection.EAST;
        };

        int offsetX = facing.offsetX;
        int offsetZ = facing.offsetZ;
        boolean rightHinge = offsetX < 0 && hitZ < 0.5F
            || offsetX > 0 && hitZ > 0.5F
            || offsetZ < 0 && hitX > 0.5F
            || offsetZ > 0 && hitX < 0.5F;

        block.placeDoor(world, x, y, z, facing, rightHinge);
        if (!player.capabilities.isCreativeMode) stack.stackSize--;
        return true;
    }

    @Override
    public TooltipBuilder getTooltipBuilder() {
        return tooltipBuilder;
    }
}
