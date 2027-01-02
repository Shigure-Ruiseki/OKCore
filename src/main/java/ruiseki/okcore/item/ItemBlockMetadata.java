package ruiseki.okcore.item;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ruiseki.okcore.block.IBlockRarityProvider;
import ruiseki.okcore.capabilities.IItemCapability;
import ruiseki.okcore.client.gui.tooltip.TooltipBuilder;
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
}
