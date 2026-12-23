package ruiseki.okcore.client.renderer.item;

import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

import org.jetbrains.annotations.ApiStatus;

import ruiseki.okcore.enums.DisplayPosition;

public interface IItemRendererExtended extends IItemRenderer {

    void renderItem(DisplayPosition position, ItemStack item, Object... data);

    boolean handleRenderType(ItemStack item, DisplayPosition type);

    boolean shouldUseRenderHelper(DisplayPosition type, ItemStack item, ItemRendererHelper helper);

    @Override
    @ApiStatus.OverrideOnly
    @ApiStatus.NonExtendable
    default void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        DisplayPosition position = ItemRenderContext.INSTANCE.getPosition();
        if (position == null) position = DisplayPosition.fromRenderType(type);
        renderItem(position, item, data);
    }

    @Override
    @ApiStatus.OverrideOnly
    @ApiStatus.NonExtendable
    default boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return handleRenderType(item, DisplayPosition.fromRenderType(type));
    }

    @Override
    @ApiStatus.OverrideOnly
    @ApiStatus.NonExtendable
    default boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return shouldUseRenderHelper(DisplayPosition.fromRenderType(type), item, helper);
    }
}
