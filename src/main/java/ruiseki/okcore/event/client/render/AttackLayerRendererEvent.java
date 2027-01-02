
package ruiseki.okcore.event.client.render;

import java.util.Collections;
import java.util.List;

import net.minecraft.client.renderer.entity.RendererLivingEntity;

import com.google.common.collect.Lists;

import ruiseki.okcore.client.renderer.entity.layers.ILayerRenderer;
import ruiseki.okcore.event.generic.GenericEvent;

public class AttackLayerRendererEvent<T extends RendererLivingEntity> extends GenericEvent<T> {

    private final T renderer;
    private final List<ILayerRenderer<?>> layers = Lists.newArrayList();
    private final List<ILayerRenderer<?>> layersView = Collections.unmodifiableList(layers);

    public AttackLayerRendererEvent(Class<T> type, T renderer) {
        super(type);
        this.renderer = renderer;
    }

    public T getRenderer() {
        return this.renderer;
    }

    public void addLayer(ILayerRenderer<?> layer) {
        if (layer != null && !this.layers.contains(layer)) {
            this.layers.add(layer);
        }
    }

    public void removeLayer(ILayerRenderer<?> layer) {
        this.layers.remove(layer);
    }

    public List<ILayerRenderer<?>> getLayers() {
        return this.layersView;
    }
}
