package ruiseki.okcore.event.handler;

import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.entity.RenderGiantZombie;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.RenderSkeleton;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import ruiseki.okcore.client.renderer.entity.layers.LayerHeldItem;
import ruiseki.okcore.event.client.render.AttackLayerRendererEvent;

public class EntityLayerRendererHandler {

    public static final EntityLayerRendererHandler INSTANCE = new EntityLayerRendererHandler();

    public EntityLayerRendererHandler() {}

    @SubscribeEvent
    public void onAttachLayerBiped(AttackLayerRendererEvent<RenderBiped> event) {
        event.addLayer(new LayerHeldItem(event.getRenderer()));
    }

    @SubscribeEvent
    public void onAttachLayerPlayer(AttackLayerRendererEvent<RenderPlayer> event) {
        event.addLayer(new LayerHeldItem(event.getRenderer()));
    }

    @SubscribeEvent
    public void onAttachLayerSkeleton(AttackLayerRendererEvent<RenderSkeleton> event) {
        event.addLayer(new LayerHeldItem(event.getRenderer()));
    }

    @SubscribeEvent
    public void onAttachLayerGiant(AttackLayerRendererEvent<RenderGiantZombie> event) {
        event.addLayer(new LayerHeldItem(event.getRenderer()));
    }
}
