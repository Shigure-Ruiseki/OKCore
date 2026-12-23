package ruiseki.okcore.modcompat.backhand.event;

import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import ruiseki.okcore.client.renderer.block.model.ItemModelRenderer;
import ruiseki.okcore.event.client.render.AttackLayerRendererEvent;
import ruiseki.okcore.helper.ItemHelpers;
import ruiseki.okcore.modcompat.backhand.client.renderer.entity.layers.LayerOffhandItem;
import ruiseki.okcore.modcompat.backhand.helpers.BackhandHelpers;

public class BackhandEventHandler {

    private BackhandEventHandler() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new BackhandEventHandler());
    }

    @SubscribeEvent
    public void onRenderOffHandItemRender(RenderOffhandItemEvent.Pre event) {
        ItemStack offhand = BackhandHelpers.getOffhandItem(event.getPlayer());
        if (ItemHelpers.isEmpty(offhand)) return;

        IItemRenderer renderer = MinecraftForgeClient.getItemRenderer(offhand, IItemRenderer.ItemRenderType.EQUIPPED);
        if (!(renderer instanceof ItemModelRenderer)) return;

        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onAttachLayerPlayer(AttackLayerRendererEvent<RenderPlayer> event) {
        event.addLayer(new LayerOffhandItem(event.getRenderer()));
    }
}
