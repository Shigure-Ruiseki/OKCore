package ruiseki.okcore.block.state;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import ruiseki.okcore.block.state.property.IListedProperty;
import ruiseki.okcore.network.ExtendedBuffer;

/**
 * Numeric codecs for OKCore listed block states.
 *
 * <p>Persistent values use world-stable SavedValueTable numbers. Network values
 * use the ordinal in the property's declared allowed-value collection.</p>
 */
@SuppressWarnings({ "rawtypes", "unchecked" })
public final class BlockStateCodec {

    private BlockStateCodec() {}

    public static int[] encodePersistent(IBlockState state, SavedValueTable table) {
        Map<IListedProperty<?>, Comparable<?>> properties = state.getProperties();
        int[] values = new int[properties.size() * 2];
        int index = 0;
        for (Map.Entry<IListedProperty<?>, Comparable<?>> entry : properties.entrySet()) {
            IListedProperty property = entry.getKey();
            values[index++] = table.getPropertyId(state.getBlock(), property.getName());
            values[index++] = table.getValueId(
                state.getBlock(), property.getName(), property.valueToString(entry.getValue()));
        }
        return values;
    }

    public static IBlockState decodePersistent(
        IBlockState initialState, IBlockStateNative block, int[] values, SavedValueTable table) {
        if ((values.length & 1) != 0) {
            throw new IllegalStateException("Invalid saved property/value pair count for " + block);
        }

        IBlockState state = initialState;
        java.util.Set<String> seenProperties = new java.util.HashSet<>();
        Collection<IListedProperty<?>> currentProperties = block.okcore$getStateContainer().getProperties();
        for (int index = 0; index < values.length; index += 2) {
            String propertyName = table.getPropertyName((net.minecraft.block.Block) block, values[index]);
            if (propertyName == null || !seenProperties.add(propertyName)) {
                throw new IllegalStateException("Unknown or duplicate saved property number for " + block);
            }

            String valueName = table.getValueName(
                (net.minecraft.block.Block) block, propertyName, values[index + 1]);
            if (valueName == null) {
                throw new IllegalStateException("Unknown saved value number for " + block + "." + propertyName);
            }

            boolean found = false;
            for (IListedProperty<?> candidate : currentProperties) {
                if (!candidate.getName().equals(propertyName)) continue;
                Optional parsed = candidate.parseValue(valueName);
                if (!parsed.isPresent()) {
                    throw new IllegalStateException(
                        "Saved value '" + valueName + "' is no longer valid for " + block + "." + propertyName);
                }
                state = state.withProperty((IListedProperty) candidate, (Comparable) parsed.get());
                found = true;
                break;
            }
            if (!found) {
                throw new IllegalStateException("Saved property no longer exists: " + block + "." + propertyName);
            }
        }
        return state;
    }

    private static List<Comparable> sortedAllowedValues(IListedProperty property) {
        List<Comparable> values = new ArrayList<>();
        for (Object value : property.getAllowedValues()) values.add((Comparable) value);
        values.sort((left, right) -> property.valueToString(left).compareTo(property.valueToString(right)));
        return values;
    }

    public static int[] encodeNetworkValues(IBlockState state) {
        Map<IListedProperty<?>, Comparable<?>> properties = state.getProperties();
        if (properties.size() > 64) throw new IllegalStateException("Too many listed block properties");
        int[] encoded = new int[properties.size()];
        int propertyIndex = 0;
        for (Map.Entry<IListedProperty<?>, Comparable<?>> entry : properties.entrySet()) {
            IListedProperty property = entry.getKey();
            List<Comparable> allowedValues = sortedAllowedValues(property);
            int valueIndex = 0;
            boolean found = false;
            for (Object allowed : allowedValues) {
                if (allowed.equals(entry.getValue())) {
                    found = true;
                    break;
                }
                valueIndex++;
            }
            if (!found) {
                throw new IllegalStateException(
                    "State contains a value not declared by " + property.getName() + ": " + entry.getValue());
            }
            encoded[propertyIndex++] = valueIndex;
        }
        return encoded;
    }

    public static void writeNetwork(ExtendedBuffer buffer, IBlockState state) {
        int[] values = encodeNetworkValues(state);
        buffer.writeVarIntToBuffer(values.length);
        for (int value : values) buffer.writeVarIntToBuffer(value);
    }

    public static IBlockState decodeNetworkValues(IBlockState initialState, IBlockStateNative block, int[] values) {
        Collection<IListedProperty<?>> properties = block.okcore$getStateContainer().getProperties();
        if (values.length != properties.size()) {
            throw new IllegalStateException(
                "Network property count mismatch for " + block + ": expected " + properties.size()
                    + ", got " + values.length);
        }

        IBlockState state = initialState;
        int index = 0;
        for (IListedProperty property : properties) {
            int valueIndex = values[index++];
            List<Comparable> allowedValues = sortedAllowedValues(property);
            if (valueIndex < 0 || valueIndex >= allowedValues.size()) {
                throw new IllegalStateException("Invalid network value index for " + block + "." + property.getName());
            }
            state = state.withProperty(property, allowedValues.get(valueIndex));
        }
        return state;
    }

    public static IBlockState readNetwork(ExtendedBuffer buffer, IBlockState initialState, IBlockStateNative block) {
        int propertyCount = buffer.readVarIntFromBuffer();
        if (propertyCount < 0 || propertyCount > 64) {
            throw new IllegalStateException("Invalid network property count: " + propertyCount);
        }
        int[] values = new int[propertyCount];
        for (int i = 0; i < propertyCount; i++) values[i] = buffer.readVarIntFromBuffer();
        return decodeNetworkValues(initialState, block, values);
    }
}
