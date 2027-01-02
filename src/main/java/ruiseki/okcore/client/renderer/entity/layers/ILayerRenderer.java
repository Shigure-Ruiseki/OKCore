package ruiseki.okcore.client.renderer.entity.layers;

import net.minecraft.entity.EntityLivingBase;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * A render layer attached to a living-entity renderer.
 *
 * <p>
 * Implementations are invoked as part of the parent entity's render pass and can render
 * additional geometry or equipment on top of the entity model. A layer is generally associated
 * with a specific renderer and should use the renderer's model and render state when positioning
 * its contents.
 * </p>
 *
 * <p>
 * The type parameter defines which living-entity type this layer expects. The renderer's
 * layer dispatch uses {@link #doRenderLayerUnchecked} to bridge the heterogeneous collection
 * of layers to this typed method.
 * </p>
 *
 * @param <E> the living-entity type this layer can render
 *
 * @see ruiseki.okcore.client.renderer.entity.IRenderLivingBase
 */
@SideOnly(Side.CLIENT)
public interface ILayerRenderer<E extends EntityLivingBase> {

    /**
     * Renders this layer for the given entity.
     *
     * <p>
     * The animation and transform values are supplied by the parent living-entity renderer
     * for the current render frame. Implementations should not retain these values for later
     * frames. Any transformations or render-state changes made by the layer should be properly
     * isolated and restored before this method returns.
     * </p>
     *
     * @param livingBase      the entity being rendered
     * @param limbSwing       the limb-swing animation parameter
     * @param limbSwingAmount the intensity of the limb-swing animation
     * @param partialTicks    the interpolation value for the current frame
     * @param ageInTicks      the entity's age, including the current partial tick
     * @param netHeadYaw      the interpolated yaw of the entity's head relative to its body
     * @param headPitch       the interpolated pitch of the entity's head
     * @param scale           the model render scale
     */
    void doRenderLayer(E livingBase, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
        float netHeadYaw, float headPitch, float scale);

    /**
     * Invokes this layer with an entity whose concrete type is not known by the layer dispatcher.
     *
     * <p>
     * This is the type-erased bridge used when iterating the renderer's layer collection.
     * The caller must ensure that {@code livingBase} is compatible with this layer's type
     * parameter.
     * </p>
     *
     * @param livingBase      the entity being rendered
     * @param limbSwing       the limb-swing animation parameter
     * @param limbSwingAmount the intensity of the limb-swing animation
     * @param partialTicks    the interpolation value for the current frame
     * @param ageInTicks      the entity's age, including the current partial tick
     * @param netHeadYaw      the interpolated yaw of the entity's head relative to its body
     * @param headPitch       the interpolated pitch of the entity's head
     * @param scale           the model render scale
     */
    @SuppressWarnings("unchecked")
    default void doRenderLayerUnchecked(EntityLivingBase livingBase, float limbSwing, float limbSwingAmount,
        float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        doRenderLayer(
            (E) livingBase,
            limbSwing,
            limbSwingAmount,
            partialTicks,
            ageInTicks,
            netHeadYaw,
            headPitch,
            scale);
    }

    /**
     * Determines whether this layer should use the parent renderer's entity-brightness handling.
     *
     * <p>
     * When {@code true}, the renderer applies its brightness effect (including hurt/death
     * tinting) around this layer's render call. When {@code false}, the layer is rendered without
     * that brightness effect. This setting does not control whether the layer shares the entity's
     * texture.
     * </p>
     *
     * @return {@code true} to combine the entity brightness effect with this layer;
     *         {@code false} to render the layer independently of that effect
     */
    boolean shouldCombineTextures();
}
