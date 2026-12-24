package ruiseki.okcore.datastructure.fastmap;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import ruiseki.okcore.block.state.property.IListedProperty;

/**
 * Maps a Property->Value assignment to a value, while allowing fast access to "neighbor" states
 */
public class FastMap<Value> {

    private static final int INVALID_INDEX = -1;

    private final List<FastMapKey<?>> keys;
    private final List<Value> valueMatrix;
    // It might be possible to get rid of this (and the equivalent map for values) by sorting the key vectors by
    // property name (natural order for values) and using a binary search above a given size, but choosing that size
    // would likely be more effort than it's worth
    private final Object2IntMap<IListedProperty<?>> toKeyIndex;
    private final ImmutableSet<IListedProperty<?>> propertySet;
    private final ImmutableList<IListedProperty<?>> propertyKeys;
    private final int[] inputStateIndices;

    /** Builds the value matrix directly from states in property iteration order. */
    public FastMap(Collection<IListedProperty<?>> properties, List<Value> states, boolean compact) {
        List<FastMapKey<?>> keys = new ArrayList<>(properties.size());
        List<List<?>> allowedValues = new ArrayList<>(properties.size());
        int factorUpTo = 1;
        long denseSize = 1;
        this.toKeyIndex = new Object2IntOpenHashMap<>();
        this.toKeyIndex.defaultReturnValue(INVALID_INDEX);
        for (IListedProperty<?> property : properties) {
            this.toKeyIndex.put(property, keys.size());
            FastMapKey<?> key = compact ? new CompactFastMapKey<>(property, factorUpTo)
                : new BinaryFastMapKey<>(property, factorUpTo);
            keys.add(key);
            allowedValues.add(new ArrayList<>(property.getAllowedValues()));
            factorUpTo *= key.getFactorToNext();
            denseSize *= key.numValues();
            if (denseSize > Integer.MAX_VALUE) throw new IllegalArgumentException("Too many FastMap states");
        }
        if (states.size() != denseSize) {
            throw new IllegalArgumentException("Expected " + denseSize + " states, got " + states.size());
        }

        this.keys = ImmutableList.copyOf(keys);
        this.propertySet = ImmutableSet.copyOf(properties);
        this.propertyKeys = ImmutableList.copyOf(properties);
        this.inputStateIndices = new int[states.size()];
        List<Value> matrix = new ArrayList<>(factorUpTo);
        for (int i = 0; i < factorUpTo; i++) matrix.add(null);

        int[] denseStrides = new int[keys.size()];
        int stride = 1;
        for (int i = keys.size() - 1; i >= 0; i--) {
            denseStrides[i] = stride;
            stride *= keys.get(i)
                .numValues();
        }
        for (int denseIndex = 0; denseIndex < states.size(); denseIndex++) {
            int mapIndex = 0;
            for (int propertyIndex = 0; propertyIndex < keys.size(); propertyIndex++) {
                FastMapKey<?> key = keys.get(propertyIndex);
                int valueIndex = denseIndex / denseStrides[propertyIndex] % key.numValues();
                mapIndex += key.toPartialMapIndex(
                    (Comparable<?>) allowedValues.get(propertyIndex)
                        .get(valueIndex));
            }
            matrix.set(mapIndex, states.get(denseIndex));
            this.inputStateIndices[denseIndex] = mapIndex;
        }
        this.valueMatrix = Collections.unmodifiableList(matrix);
    }

    public int getInputStateIndex(int inputIndex) {
        if (this.inputStateIndices == null) throw new IllegalStateException("FastMap was not built from a state list");
        return this.inputStateIndices[inputIndex];
    }

    /**
     * Computes the value for a neighbor state
     *
     * @param oldIndex The original state index
     * @param prop     The property to be replaced
     * @param value    The new value of this property
     * @return The value corresponding to the specified neighbor, or null if value is not a valid value for prop
     */
    @Nullable
    public <T extends Comparable<T>> Value with(int oldIndex, IListedProperty<T> prop, T value) {
        final FastMapKey<T> keyToChange = getKeyFor(prop);
        if (keyToChange == null) {
            return null;
        }
        int newIndex = keyToChange.replaceIn(oldIndex, value);
        if (newIndex < 0) {
            return null;
        }
        return valueMatrix.get(newIndex);
    }

    /**
     * @return The map index corresponding to the given property-value assignment
     */
    public int getIndexOf(Map<IListedProperty<?>, Comparable<?>> state) {
        int id = 0;
        for (FastMapKey<?> k : keys) {
            id += k.toPartialMapIndex(state.get(k.getProperty()));
        }
        return id;
    }

    /**
     * Returns the value assigned to a property at a given map index
     *
     * @param stateIndex The map index for the assignment to check
     * @param property   The property to retrieve
     * @return The value of the property or null if the state if not present
     */
    @Nullable
    public <T extends Comparable<T>> T getValue(int stateIndex, IListedProperty<T> property) {
        final FastMapKey<T> propId = getKeyFor(property);
        if (propId == null) {
            return null;
        }
        return propId.getValue(stateIndex);
    }

    @Nullable
    public Comparable<?> getValue(int stateIndex, Object key) {
        if (key instanceof IListedProperty<?>) {
            return getValue(stateIndex, (IListedProperty<?>) key);
        } else {
            return null;
        }
    }

    /**
     * Returns the given property and its value in the given state
     *
     * @param propertyIndex The index of the property to retrieve
     * @param stateIndex    The index of the state to use for the value
     */
    public Map.Entry<IListedProperty<?>, Comparable<?>> getEntry(int propertyIndex, int stateIndex) {
        return new AbstractMap.SimpleImmutableEntry<>(
            getKey(propertyIndex).getProperty(),
            getKey(propertyIndex).getValue(stateIndex));
    }

    /**
     * Same as {@link FastMap#with(int, IListedProperty, Comparable)}, but usable when the type of the value to set is
     * not
     * correctly typed
     */
    public <T extends Comparable<T>> Value withUnsafe(int globalTableIndex, IListedProperty<T> property,
        Object newValue) {
        return with(globalTableIndex, property, (T) newValue);
    }

    public int numProperties() {
        return keys.size();
    }

    public int getPropertyCount() {
        return numProperties();
    }

    @Nullable
    public Value getValueAtIndex(int mapIndex) {
        if (mapIndex < 0 || mapIndex >= valueMatrix.size()) return null;
        return valueMatrix.get(mapIndex);
    }

    public int getPropertyIndex(IListedProperty<?> property) {
        return toKeyIndex.getInt(property);
    }

    public IListedProperty<?> getProperty(int index) {
        return getKey(index).getProperty();
    }

    public ImmutableList<IListedProperty<?>> getPropertyKeys() {
        return propertyKeys;
    }

    public Comparable<?> getValue(int stateIndex, int propertyIndex) {
        return getKey(propertyIndex).getValue(stateIndex);
    }

    public int getValueIndex(int stateIndex, int propertyIndex) {
        return getKey(propertyIndex).getValueIndex(getValue(stateIndex, propertyIndex));
    }

    public boolean isValue(int propertyIndex, int valueIndex, Comparable<?> value) {
        return getKey(propertyIndex).getValueIndex(value) == valueIndex;
    }

    public Value with(int stateIndex, int propertyIndex, int oldValueIndex, Comparable<?> value) {
        return withUnsafe(stateIndex, getProperty(propertyIndex), value);
    }

    public FastMapKey<?> getKey(int keyIndex) {
        return keys.get(keyIndex);
    }

    @Nullable
    private <T extends Comparable<T>> FastMapKey<T> getKeyFor(IListedProperty<T> prop) {
        int index = toKeyIndex.getInt(prop);
        if (index == INVALID_INDEX) {
            return null;
        } else {
            return (FastMapKey<T>) getKey(index);
        }
    }

    public boolean isSingleState() {
        return valueMatrix.size() == 1;
    }

    public ImmutableSet<IListedProperty<?>> getPropertySet() {
        return propertySet;
    }
}
