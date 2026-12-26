package ruiseki.okcore.event.handler;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelVillager;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.entity.RenderGiantZombie;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.RenderSkeleton;
import net.minecraft.client.renderer.entity.RenderVillager;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import ruiseki.okcore.client.renderer.entity.layers.LayerCustomHead;
import ruiseki.okcore.client.renderer.entity.layers.LayerHeldItem;
import ruiseki.okcore.event.client.render.AttackLayerRendererEvent;

public class EntityLayerRendererHandler {

    public static final EntityLayerRendererHandler INSTANCE = new EntityLayerRendererHandler();

    public EntityLayerRendererHandler() {}

    @SubscribeEvent
    public void onAttachLayerBiped(AttackLayerRendererEvent<RenderBiped> event) {
        event.addLayer(new LayerHeldItem(event.getRenderer()));
        event.addLayer(new LayerCustomHead(event.getRenderer().modelBipedMain.bipedHead));
    }

    @SubscribeEvent
    public void onAttachLayerPlayer(AttackLayerRendererEvent<RenderPlayer> event) {
        event.addLayer(new LayerHeldItem(event.getRenderer()));
        event.addLayer(new LayerCustomHead(((ModelBiped) event.getRenderer().mainModel).bipedHead));
    }

    @SubscribeEvent
    public void onAttachLayerVillager(AttackLayerRendererEvent<RenderVillager> event) {
        event.addLayer(new LayerCustomHead(((ModelVillager) event.getRenderer().mainModel).villagerHead));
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
