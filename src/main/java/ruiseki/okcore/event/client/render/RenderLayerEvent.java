package ruiseki.okcore.event.client.render;

import net.minecraft.entity.EntityLivingBase;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;
import ruiseki.okcore.client.renderer.entity.layers.ILayerRenderer;

/*
 * Fired immediately before an OKCore entity render layer is invoked.
 * Cancel this event to skip only the current layer invocation.
 */
@Cancelable
public class RenderLayerEvent extends Event {

    private final ILayerRenderer<?> layer;
    private final EntityLivingBase entity;
    private final float limbSwing;
    private final float limbSwingAmount;
    private final float partialTicks;
    private final float ageInTicks;
    private final float netHeadYaw;
    private final float headPitch;
    private final float scale;

    public RenderLayerEvent(ILayerRenderer<?> layer, EntityLivingBase entity, float limbSwing, float limbSwingAmount,
        float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        this.layer = layer;
        this.entity = entity;
        this.limbSwing = limbSwing;
        this.limbSwingAmount = limbSwingAmount;
        this.partialTicks = partialTicks;
        this.ageInTicks = ageInTicks;
        this.netHeadYaw = netHeadYaw;
        this.headPitch = headPitch;
        this.scale = scale;
    }

    public ILayerRenderer<?> getLayer() {
        return layer;
    }

    public EntityLivingBase getEntity() {
        return entity;
    }

    public float getLimbSwing() {
        return limbSwing;
    }

    public float getLimbSwingAmount() {
        return limbSwingAmount;
    }

    public float getPartialTicks() {
        return partialTicks;
    }

    public float getAgeInTicks() {
        return ageInTicks;
    }

    public float getNetHeadYaw() {
        return netHeadYaw;
    }

    public float getHeadPitch() {
        return headPitch;
    }

    public float getScale() {
        return scale;
    }
}
