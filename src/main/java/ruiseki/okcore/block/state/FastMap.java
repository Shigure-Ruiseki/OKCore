package ruiseki.okcore.block.state;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.google.common.collect.ImmutableList;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import ruiseki.okcore.block.state.property.IListedProperty;
import ruiseki.okcore.block.state.property.IProperty;

/**
 * Shared, flat lookup table for all listed-property combinations of one block.
 *
 * <p>
 * Each dimension corresponds to one listed property. A state's position in
 * the flat array is its mixed-radix encoding. Changing one property therefore
 * only requires replacing that dimension in the encoded index.
 * </p>
 */
public final class FastMap {

    private final ImmutableList<IProperty<?>> propertyKeys;
    private final Object2IntOpenHashMap<IListedProperty<?>> propertyIndices;
    private final Object2IntOpenHashMap<Comparable<?>>[] valueIndices;
    private final Comparable<?>[][] allowedValues;
    private final int[] strides;
    /*
     * Bit shifts are valid only when both this dimension's radix and its
     * trailing stride are powers of two. A negative value selects division
     * and remainder for general mixed-radix layouts.
     */
    private final int[] valueIndexShifts;
    private final BlockState[] states;

    public FastMap(Iterable<IListedProperty<?>> properties, List<BlockState> validStates) {
        List<Comparable<?>[]> allowedValuesBuilder = new ArrayList<>();
        ImmutableList.Builder<IProperty<?>> propertyKeysBuilder = ImmutableList.builder();

        for (IListedProperty<?> property : properties) {
            propertyKeysBuilder.add(property);

            Collection<?> propertyAllowedValues = property.getAllowedValues();
            if (propertyAllowedValues.isEmpty()) {
                throw new IllegalArgumentException(
                    "Listed property '" + property.getName() + "' has no allowed values");
            }

            Comparable<?>[] values = new Comparable<?>[propertyAllowedValues.size()];
            int valueIndex = 0;
            for (Object value : propertyAllowedValues) {
                values[valueIndex++] = (Comparable<?>) value;
            }
            allowedValuesBuilder.add(values);
        }
        this.propertyKeys = propertyKeysBuilder.build();
        this.allowedValues = allowedValuesBuilder.toArray(new Comparable<?>[0][]);

        this.propertyIndices = new Object2IntOpenHashMap<>(this.propertyKeys.size());
        this.propertyIndices.defaultReturnValue(-1);

        @SuppressWarnings("unchecked")
        Object2IntOpenHashMap<Comparable<?>>[] valueIndices = (Object2IntOpenHashMap<Comparable<?>>[]) new Object2IntOpenHashMap<?>[this.propertyKeys
            .size()];
        this.valueIndices = valueIndices;

        for (int propertyIndex = 0; propertyIndex < this.propertyKeys.size(); propertyIndex++) {
            this.propertyIndices.put((IListedProperty<?>) this.propertyKeys.get(propertyIndex), propertyIndex);

            Comparable<?>[] values = this.allowedValues[propertyIndex];
            Object2IntOpenHashMap<Comparable<?>> indices = new Object2IntOpenHashMap<>(values.length);
            indices.defaultReturnValue(-1);
            for (int valueIndex = 0; valueIndex < values.length; valueIndex++) {
                if (!indices.containsKey(values[valueIndex])) {
                    indices.put(values[valueIndex], valueIndex);
                }
            }
            this.valueIndices[propertyIndex] = indices;
        }

        this.strides = new int[this.propertyKeys.size()];
        long size = 1;
        for (int i = this.propertyKeys.size() - 1; i >= 0; i--) {
            if (size > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("Too many block states for FastMap: " + size);
            }
            this.strides[i] = (int) size;
            size *= this.allowedValues[i].length;
        }
        if (size > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Too many block states for FastMap: " + size);
        }

        this.valueIndexShifts = new int[this.propertyKeys.size()];
        for (int i = 0; i < this.propertyKeys.size(); i++) {
            int radix = this.allowedValues[i].length;
            int stride = this.strides[i];
            boolean radixIsPowerOfTwo = (radix & (radix - 1)) == 0;
            boolean strideIsPowerOfTwo = (stride & (stride - 1)) == 0;
            this.valueIndexShifts[i] = radixIsPowerOfTwo && strideIsPowerOfTwo ? Integer.numberOfTrailingZeros(stride)
                : -1;
        }

        this.states = new BlockState[(int) size];
        for (BlockState state : validStates) {
            int index = getIndex(state);
            if (this.states[index] != null) {
                throw new IllegalStateException("Duplicate listed-property combination at FastMap index " + index);
            }
            this.states[index] = state;
        }

        for (int i = 0; i < this.states.length; i++) {
            BlockState state = this.states[i];
            if (state == null) {
                throw new IllegalStateException("Missing block state for FastMap index " + i);
            }
            state.initializeFastMap(this, i);
        }
    }

    public int getPropertyCount() {
        return this.propertyKeys.size();
    }

    public IListedProperty<?> getProperty(int propertyIndex) {
        return (IListedProperty<?>) this.propertyKeys.get(propertyIndex);
    }

    /**
     * Returns the mixed-radix dimension for a listed property.
     */
    public int getPropertyIndex(IListedProperty<?> property) {
        return this.propertyIndices.getInt(property);
    }

    public ImmutableList<IProperty<?>> getPropertyKeys() {
        return this.propertyKeys;
    }

    public int getValueIndex(int stateIndex, int propertyIndex) {
        Comparable<?>[] values = this.allowedValues[propertyIndex];
        int shift = this.valueIndexShifts[propertyIndex];
        if (shift >= 0) {
            return stateIndex >>> shift & (values.length - 1);
        }
        return stateIndex / this.strides[propertyIndex] % values.length;
    }

    public Comparable<?> getValue(int stateIndex, int propertyIndex) {
        return this.allowedValues[propertyIndex][getValueIndex(stateIndex, propertyIndex)];
    }

    boolean isValue(int propertyIndex, int valueIndex, Comparable<?> value) {
        return Objects.equals(this.allowedValues[propertyIndex][valueIndex], value);
    }

    public BlockState with(int stateIndex, int propertyIndex, Comparable<?> value) {
        return with(stateIndex, propertyIndex, getValueIndex(stateIndex, propertyIndex), value);
    }

    BlockState with(int stateIndex, int propertyIndex, int oldValueIndex, Comparable<?> value) {
        int newValueIndex = indexOfValue(propertyIndex, value);
        if (newValueIndex < 0) return null;

        int newIndex = stateIndex + (newValueIndex - oldValueIndex) * this.strides[propertyIndex];
        return this.states[newIndex];
    }

    public BlockState getState(Map<IListedProperty<?>, Comparable<?>> values) {
        return this.states[getIndex(values)];
    }

    private int indexOfValue(int propertyIndex, Comparable<?> value) {
        return this.valueIndices[propertyIndex].getInt(value);
    }

    private int getIndex(BlockState state) {
        return getIndex(state.getInitialProperties());
    }

    private int getIndex(Map<IListedProperty<?>, Comparable<?>> values) {
        int index = 0;
        for (int i = 0; i < this.propertyKeys.size(); i++) {
            IListedProperty<?> property = (IListedProperty<?>) this.propertyKeys.get(i);
            Comparable<?> value = values.get(property);
            int valueIndex = indexOfValue(i, value);
            if (valueIndex < 0) {
                throw new IllegalStateException(
                    "State contains an unknown value for property '" + property.getName() + "': " + value);
            }
            index += valueIndex * this.strides[i];
        }
        return index;
    }
}
