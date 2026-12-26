package ruiseki.okcore.client.renderer.block.model.color;

import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.google.common.collect.Maps;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ruiseki.okcore.helper.ItemHelpers;

@SideOnly(Side.CLIENT)
public class ItemColors {

    private static final Map<Item, IItemColor> itemColorMap = Maps.newHashMap();

    public static int colorMultiplier(ItemStack stack, int tintIndex) {
        if (ItemHelpers.isEmpty(stack)) return -1;
        if (stack.getItem() instanceof IItemColor color) return color.colorMultiplier(stack, tintIndex);
        IItemColor iitemcolor = itemColorMap.get(stack.getItem());
        return iitemcolor == null ? -1 : iitemcolor.colorMultiplier(stack, tintIndex);
    }

    public static void registerItemColorHandler(IItemColor itemColor, Item... itemsIn) {
        for (Item item : itemsIn) {
            if (item == null)
                throw new IllegalArgumentException("Item registered to item color handler cannot be null!");
            itemColorMap.put(item, itemColor);
        }
    }
}
