package ruiseki.okcore.client.renderer.block.model.item.type;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.client.model.unbaked.UnbakedModel;

import ruiseki.okcore.client.renderer.block.model.item.ItemModelContext;
import ruiseki.okcore.client.renderer.block.model.item.definition.IDefinitionList;
import ruiseki.okcore.client.renderer.block.model.item.property.IItemModelProperty;

public class RangeDispatchItemModel implements IDefinitionList {

    private final IItemModelProperty<Float> property;
    private final float scale;
    private final List<Entry> entries;
    private final IDefinitionList fallback;

    public RangeDispatchItemModel(IItemModelProperty<Float> property, float scale, List<Entry> entries,
        IDefinitionList fallback) {
        this.property = property;
        this.scale = scale;

        final List<Entry> sorted = new ArrayList<>(entries);
        sorted.sort(Comparator.comparingDouble(Entry::threshold));

        this.entries = Collections.unmodifiableList(sorted);
        this.fallback = fallback;
    }

    @Override
    public @NotNull UnbakedModel selectModel(ItemModelContext context) {
        final float value = property.get(context) * scale;

        IDefinitionList selected = fallback;

        for (Entry entry : entries) {
            if (entry.threshold() > value) {
                break;
            }

            selected = entry.definition();
        }

        return selected.selectModel(context);
    }

    public IItemModelProperty<Float> property() {
        return property;
    }

    public float scale() {
        return scale;
    }

    public List<Entry> entries() {
        return entries;
    }

    public IDefinitionList fallback() {
        return fallback;
    }

    public static final class Entry {

        private final float threshold;
        private final IDefinitionList definition;

        public Entry(float threshold, IDefinitionList definition) {
            this.threshold = threshold;
            this.definition = definition;
        }

        public float threshold() {
            return threshold;
        }

        public IDefinitionList definition() {
            return definition;
        }
    }
}
