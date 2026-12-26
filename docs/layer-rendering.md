# Living Entity Layer Rendering

OKCore exposes a layer-rendering API for adding custom geometry, equipment, and other render passes to living-entity renderers. The API is client-only and is intended to be used alongside Minecraft's existing living-entity renderer.

## Contents

- [Overview](#overview)
- [Implement a layer](#implement-a-layer)
- [Attach and remove layers](#attach-and-remove-layers)
- [Render parameters](#render-parameters)
- [Brightness and outline handling](#brightness-and-outline-handling)
- [Render-state safety](#render-state-safety)
- [Built-in layer](#built-in-layer)
- [Related source](#related-source)

## Overview

Implement `ILayerRenderer<E>`, where `E` is the living-entity type accepted by the layer. The renderer invokes each registered layer during the entity's render pass through `doRenderLayerUnchecked`, which bridges the renderer's heterogeneous layer list to the layer's typed `doRenderLayer(E, ...)` method.

The API is client-only. Keep references to client renderer and model classes out of common-side initialization and code paths.

## Implement a layer

A layer implements `doRenderLayer` to render its additional content and `shouldCombineTextures` to select whether the parent renderer's entity-brightness handling is applied around that render call.

```java
@SideOnly(Side.CLIENT)
public final class LayerExample implements ILayerRenderer<EntityLivingBase> {

    @Override
    public void doRenderLayer(EntityLivingBase entity,
            float limbSwing, float limbSwingAmount, float partialTicks,
            float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        // Render additional geometry for this entity.
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}
```

Use a narrower entity type when the layer only supports a specific entity class:

```java
public final class LayerMyMob implements ILayerRenderer<EntityMyMob> {
    @Override
    public void doRenderLayer(EntityMyMob entity,
            float limbSwing, float limbSwingAmount, float partialTicks,
            float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        // Render content for EntityMyMob.
    }

    @Override
    public boolean shouldCombineTextures() {
        return true;
    }
}
```

A typed layer must only be attached to a renderer that renders compatible entities. The unchecked dispatch bridge casts the entity to the layer's declared type; it does not perform a runtime type check.

## Attach and remove layers

Renderers implementing `IRenderLivingBase` expose methods for managing their layer list:

- `okcore$addLayer(ILayerRenderer<?> layer)` adds a layer.
- `okcore$removeLayer(ILayerRenderer<?> layer)` removes a layer.
- `okcore$getLayerRenderers()` returns the registered layers.

For example, after obtaining the appropriate living-entity renderer on the client:

```java
IRenderLivingBase layerRenderer = (IRenderLivingBase) renderer;
layerRenderer.okcore$addLayer(new LayerExample());
```

Keep the layer instance if it may need to be removed later:

```java
layerRenderer.okcore$removeLayer(layer);
```

Register a layer once per renderer instance. Avoid adding a new instance every frame or every time an entity is rendered.

## Render parameters

The parent renderer supplies the same animation and transform parameters used by the entity's render pass:

| Parameter | Meaning |
|---|---|
| `livingBase` | Entity currently being rendered |
| `limbSwing` | Limb-swing animation value |
| `limbSwingAmount` | Limb-swing animation intensity |
| `partialTicks` | Current-frame interpolation value |
| `ageInTicks` | Entity age including partial-tick interpolation |
| `netHeadYaw` | Head yaw relative to the entity body |
| `headPitch` | Head pitch |
| `scale` | Model render scale |

Use these values for animation and positioning instead of retaining them between frames. The layer should use the entity and renderer/model state supplied by the current render pass.

## Brightness and outline handling

`shouldCombineTextures()` controls the parent's entity-brightness handling for the layer:

- Return `true` to call the parent renderer's brightness setup before the layer and reset the color afterward. This includes the renderer's hurt/death tint behavior.
- Return `false` to render the layer without that brightness setup.

Despite its name, this method does not merge texture files or make the layer share the entity's texture. It selects the brightness effect applied around the layer call.

When the parent renderer is rendering outlines, it enables outline mode around the layer pass. In that case, the normal brightness setup selected by `shouldCombineTextures()` is skipped; the outline state is managed by the parent renderer.

## Render-state safety

A layer runs inside the parent renderer's render pipeline. Any OpenGL state or matrix changes made by the layer must be restored before returning. In particular:

- Pair matrix pushes with pops, including when rendering can exit early.
- Restore modified color, blend, depth, lighting, texture, and culling state as appropriate.
- Do not leave the active texture unit or shader/render state changed for subsequent layers.
- Keep per-entity rendering data local to the render call unless it is deliberately cached with a safe invalidation strategy.

Use `try/finally` around state changes when a failure or early return could otherwise leak render state.

## Built-in layer

`LayerHeldItem` is an example implementation. It renders the entity's main-hand item, applies child and sneaking transforms, and positions the item using the biped's right arm. It returns `false` from `shouldCombineTextures()`, so the held item is rendered independently of the parent's hurt/death brightness tint.

## Related source

- [ILayerRenderer](../src/main/java/ruiseki/okcore/client/renderer/entity/layers/ILayerRenderer.java)
- [LayerHeldItem](../src/main/java/ruiseki/okcore/client/renderer/entity/layers/LayerHeldItem.java)
- [IRenderLivingBase](../src/main/java/ruiseki/okcore/client/renderer/entity/IRenderLivingBase.java)
- [Entity renderer mixins](../src/main/java/ruiseki/okcore/mixins)
