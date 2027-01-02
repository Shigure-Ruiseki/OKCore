# Living Entity Layer Rendering

OKCore exposes a layer-rendering API for adding custom geometry, equipment, and other render passes to living-entity renderers. The API is client-only and is intended to be used alongside Minecraft's existing living-entity renderer.

## Contents

- [Overview](#overview)
- [Implement a layer](#implement-a-layer)
- [Register layers through an event](#register-layers-through-an-event)
- [Attach and remove layers](#attach-and-remove-layers)
- [Render parameters](#render-parameters)
- [Brightness and outline handling](#brightness-and-outline-handling)
- [Render-state safety](#render-state-safety)
- [Built-in layers](#built-in-layers)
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

## Register layers through an event

For automatic registration, subscribe to `AttackLayerRendererEvent<T>`. OKCore posts this event from the `RendererLivingEntity` constructor, after the renderer instance has been initialized. Layers added to the event are copied into that renderer's layer list immediately after the event is posted.

The event is generic in the concrete renderer type. Use the renderer class you want to target as the event type, and use `event.getRenderer()` when constructing a layer that needs access to the renderer or its model.

For example, this listener adds a layer to every player renderer created after the listener is registered:

```java
@SideOnly(Side.CLIENT)
public final class ClientLayerEvents {

    @SubscribeEvent
    public void onAttachPlayerLayer(AttackLayerRendererEvent<RenderPlayer> event) {
        event.addLayer(new LayerPlayerAccessory());
    }
}
```

Register the listener on the Forge event bus from client-side initialization:

```java
MinecraftForge.EVENT_BUS.register(new ClientLayerEvents());
```

Register it before Minecraft creates the renderer instances you want to modify. The event is fired when a renderer is constructed, not every time an entity is rendered. Register the listener once; do not register it from a render callback.

The event provides these methods:

- `getRenderer()` returns the renderer being initialized.
- `addLayer(ILayerRenderer<?> layer)` adds a layer to the event. Null values and duplicate instances are ignored.
- `removeLayer(ILayerRenderer<?> layer)` removes a layer from the event.
- `getLayers()` returns an unmodifiable view of the layers collected by the event.

The event is posted on `MinecraftForge.EVENT_BUS`. Keep the listener and all referenced renderer/model classes client-only; do not register this listener from common-side initialization.

## Cancel a layer for one render

OKCore posts a cancellable `RenderLayerEvent` once per registered layer and entity render pass. The event is prepared immediately before the vanilla equipped-item pass, so listeners can decide whether the OKCore layer should replace vanilla equipment rendering for that frame.

Subscribe to the event and cancel only the layer invocation you want to skip:

```java
@SubscribeEvent
public void onRenderLayer(RenderLayerEvent event) {
    if (event.getLayer() instanceof LayerHeldItem && shouldHideHeldItem(event.getEntity())) {
        event.setCanceled(true);
    }
}
```

The event exposes `getLayer()`, `getEntity()`, and the current render parameters (`getLimbSwing()`, `getLimbSwingAmount()`, `getPartialTicks()`, `getAgeInTicks()`, `getNetHeadYaw()`, `getHeadPitch()`, and `getScale()`).

When a built-in held-item or custom-head layer is canceled, OKCore leaves vanilla equipped-item rendering enabled for that slot. The same rule applies to `LayerOffhandItem` when Backhand compatibility is active. OKCore also bridges the vanilla `RenderPlayerEvent.Specials.Pre` flags: setting `renderItem` or `renderHelmet` to `false` skips the corresponding OKCore layer. When the layer is allowed to run and the item uses an OKCore extended renderer, the vanilla item-render call is suppressed to avoid drawing the item twice. This decision is made per entity, equipment slot, and render pass; renderers without the corresponding OKCore replacement layer keep vanilla behavior.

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

Use the event approach when a layer should be installed automatically on newly constructed renderer instances. Use `IRenderLivingBase` when you already have a specific renderer instance and need to modify it directly. Register a layer once per renderer instance. Avoid adding a new instance every frame or every time an entity is rendered.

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

## Built-in layers

`LayerHeldItem` is an example implementation. It renders the entity's main-hand item, applies child and sneaking transforms, and positions the item using the biped's right arm. It returns `false` from `shouldCombineTextures()`, so the held item is rendered independently of the parent's hurt/death brightness tint.

OKCore also registers built-in held-item and custom-head layers through its own `EntityLayerRendererHandler`, using the same `AttackLayerRendererEvent` mechanism.

## Related source

- [ILayerRenderer](../src/main/java/ruiseki/okcore/client/renderer/entity/layers/ILayerRenderer.java)
- [AttackLayerRendererEvent](../src/main/java/ruiseki/okcore/event/client/render/AttackLayerRendererEvent.java)
- [RenderLayerEvent](../src/main/java/ruiseki/okcore/event/client/render/RenderLayerEvent.java)
- [EntityLayerRendererHandler](../src/main/java/ruiseki/okcore/event/handler/EntityLayerRendererHandler.java)
- [LayerHeldItem](../src/main/java/ruiseki/okcore/client/renderer/entity/layers/LayerHeldItem.java)
- [IRenderLivingBase](../src/main/java/ruiseki/okcore/client/renderer/entity/IRenderLivingBase.java)
- [Entity renderer mixins](../src/main/java/ruiseki/okcore/mixins)
