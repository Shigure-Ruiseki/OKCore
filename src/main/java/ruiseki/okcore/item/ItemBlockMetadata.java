package ruiseki.okcore.item;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.api.blockstate.BlockState;
import com.gtnewhorizon.gtnhlib.api.blockstate.BlockStates;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ruiseki.okcore.block.IBlockRarityProvider;
import ruiseki.okcore.block.IBlockStatePlacement;
import ruiseki.okcore.capabilities.IItemCapability;
import ruiseki.okcore.client.gui.tooltip.TooltipBuilder;
import ruiseki.okcore.datastructure.BlockPos;
import ruiseki.okcore.helper.LangHelpers;

/**
 * An extended {@link net.minecraft.item.ItemBlock} that will automatically add information to the blockState
 * item if that blockState implements {@link IInformationProvider}.
 *
 * @author rubensworks
 *
 */
public class ItemBlockMetadata extends ItemBlock implements IItemCapability, IItemSharedTag, IItemTooltip {

    private final TooltipBuilder tooltipBuilder = new TooltipBuilder();
    protected InformationProviderComponent informationProvider;
    protected IBlockRarityProvider rarity = null;

    /**
     * Make a new instance.
     *
     * @param block The blockState instance.
     */
    public ItemBlockMetadata(Block block) {
        super(block);
        this.setHasSubtypes(true);
        informationProvider = new InformationProviderComponent(block);
        if (block instanceof IBlockRarityProvider iBlockRarityProvider) {
            rarity = iBlockRarityProvider;
        }
    }

    @Override
    public TooltipBuilder getTooltipBuilder() {
        return tooltipBuilder;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> list, boolean advanced) {
        super.addInformation(stack, player, list, advanced);
        LangHelpers.addOptionalInfo(list, this.getUnlocalizedName(stack));
        informationProvider.addInformation(stack, player, list, advanced);
        TooltipBuilder builder = this.getTooltipBuilder()
            .copy();
        this.addTooltip(builder);
        builder.build(stack, player, list, advanced);
    }

    @Override
    public EnumRarity getRarity(ItemStack itemStack) {
        if (rarity != null) return rarity.getRarity(itemStack);
        return super.getRarity(itemStack);
    }

    @Override
    public int getMetadata(int damage) {
        return damage;
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ, int metadata) {
        if (!(this.field_150939_a instanceof IBlockStatePlacement placement)) {
            return super.placeBlockAt(stack, player, world, x, y, z, side, hitX, hitY, hitZ, metadata);
        }

        BlockPos pos = new BlockPos(x, y, z);
        ForgeDirection facing = ForgeDirection.getOrientation(metadata);
        BlockState state = placement.getStateForPlacement(world, pos, facing, hitX, hitY, hitZ, metadata, player);
        if (state == null || !BlockStates.setState(world, x, y, z, state, 3)) return false;

        if (BlockStates.getState(world, x, y, z)
            .getBlock() == this.field_150939_a) {
            this.field_150939_a.onBlockPlacedBy(world, x, y, z, player, stack);
            this.field_150939_a.onPostBlockPlaced(world, x, y, z, metadata);
        }
        return true;
    }

}
