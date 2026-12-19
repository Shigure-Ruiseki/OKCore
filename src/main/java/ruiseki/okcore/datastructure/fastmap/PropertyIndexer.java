package ruiseki.okcore.datastructure.fastmap;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.common.collect.ImmutableMap;

import it.unimi.dsi.fastutil.Hash;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenCustomHashMap;
import ruiseki.okcore.block.state.property.IListedProperty;
import ruiseki.okcore.block.state.property.listed.BooleanProperty;
import ruiseki.okcore.block.state.property.listed.EnumProperty;
import ruiseki.okcore.block.state.property.listed.IntegerProperty;

/** Provides a way to convert a property's values to indices and back. */
public abstract class PropertyIndexer<T extends Comparable<T>> {

    private static final Map<IListedProperty<?>, PropertyIndexer<?>> KNOWN_INDEXERS = new Object2ObjectOpenCustomHashMap<>(
        new Hash.Strategy<IListedProperty<?>>() {

            @Override
            public int hashCode(IListedProperty<?> property) {
                return System.identityHashCode(property);
            }

            @Override
            public boolean equals(IListedProperty<?> first, IListedProperty<?> second) {
                return first == second;
            }
        });

    private final IListedProperty<T> property;
    private final int numValues;
    protected final T[] valuesInOrder;

    @SuppressWarnings("unchecked")
    public static <T extends Comparable<T>> PropertyIndexer<T> makeIndexer(IListedProperty<T> property) {
        synchronized (KNOWN_INDEXERS) {
            PropertyIndexer<?> unchecked = KNOWN_INDEXERS.computeIfAbsent(property, prop -> {
                PropertyIndexer<?> result = null;
                if (prop instanceof BooleanProperty) {
                    result = new BoolIndexer((IListedProperty<Boolean>) prop);
                } else if (prop instanceof IntegerProperty) {
                    result = new IntIndexer((IListedProperty<Integer>) prop);
                } else if (prop instanceof EnumProperty<?>) {
                    result = new EnumIndexer<>((IListedProperty<? extends Enum<?>>) prop);
                }
                return result == null || !result.isValid() ? new GenericIndexer<>(prop) : result;
            });
            return (PropertyIndexer<T>) unchecked;
        }
    }

    protected PropertyIndexer(IListedProperty<T> property, T[] valuesInOrder) {
        this.property = property;
        this.numValues = property.getAllowedValues()
            .size();
        this.valuesInOrder = valuesInOrder;
    }

    public IListedProperty<T> getProperty() {
        return this.property;
    }

    public int numValues() {
        return this.numValues;
    }

    @Nullable
    public final T byIndex(int index) {
        return index >= 0 && index < this.valuesInOrder.length ? this.valuesInOrder[index] : null;
    }

    public abstract int toIndex(T value);

    protected boolean isValid() {
        Collection<T> allowed = getProperty().getAllowedValues();
        int index = 0;
        for (T value : allowed) {
            if (toIndex(value) != index || !value.equals(byIndex(index))) return false;
            index++;
        }
        return true;
    }

    private static final class BoolIndexer extends PropertyIndexer<Boolean> {

        private static final Boolean[] VALUES = { true, false };

        BoolIndexer(IListedProperty<Boolean> property) {
            super(property, VALUES);
        }

        @Override
        public int toIndex(Boolean value) {
            return value ? 0 : 1;
        }
    }

    private static final class IntIndexer extends PropertyIndexer<Integer> {

        private final int min;

        IntIndexer(IListedProperty<Integer> property) {
            super(
                property,
                property.getAllowedValues()
                    .toArray(new Integer[0]));
            this.min = property.getAllowedValues()
                .stream()
                .min(Comparator.naturalOrder())
                .orElse(0);
        }

        @Override
        public int toIndex(Integer value) {
            return value - this.min;
        }
    }

    private static final class EnumIndexer<E extends Enum<E>> extends PropertyIndexer<E> {

        private final int ordinalOffset;

        @SuppressWarnings("unchecked")
        EnumIndexer(IListedProperty<? extends Enum<?>> property) {
            super(
                (IListedProperty<E>) property,
                (E[]) property.getAllowedValues()
                    .toArray(new Enum<?>[0]));
            this.ordinalOffset = property.getAllowedValues()
                .stream()
                .mapToInt(value -> ((Enum<?>) value).ordinal())
                .min()
                .orElse(0);
        }

        @Override
        public int toIndex(E value) {
            return value.ordinal() - this.ordinalOffset;
        }
    }

    private static final class GenericIndexer<T extends Comparable<T>> extends PropertyIndexer<T> {

        private final Map<Comparable<?>, Integer> toValueIndex;

        @SuppressWarnings("unchecked")
        GenericIndexer(IListedProperty<T> property) {
            super(
                property,
                property.getAllowedValues()
                    .toArray((T[]) new Comparable[0]));
            Map<Comparable<?>, Integer> indexes = new LinkedHashMap<>();
            for (int i = 0; i < this.valuesInOrder.length; i++) indexes.put(this.valuesInOrder[i], i);
            this.toValueIndex = ImmutableMap.copyOf(indexes);
        }

        @Override
        public int toIndex(T value) {
            return this.toValueIndex.getOrDefault(value, -1);
        }
    }
}
