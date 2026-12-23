package ruiseki.okcore.block.state;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

import ruiseki.okcore.block.state.property.IListedProperty;

/**
 * Persistent codec for listed block states using world-stable SavedValueTable numbers.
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
            values[index++] = table
                .getValueId(state.getBlock(), property.getName(), property.valueToString(entry.getValue()));
        }
        return values;
    }

    public static IBlockState decodePersistent(IBlockState initialState, IBlockStateNative block, int[] values,
        SavedValueTable table) {
        if ((values.length & 1) != 0) {
            throw new IllegalStateException("Invalid saved property/value pair count for " + block);
        }

        IBlockState state = initialState;
        java.util.Set<String> seenProperties = new java.util.HashSet<>();
        Collection<IListedProperty<?>> currentProperties = block.okcore$getStateContainer()
            .getProperties();
        for (int index = 0; index < values.length; index += 2) {
            String propertyName = table.getPropertyName((net.minecraft.block.Block) block, values[index]);
            if (propertyName == null || !seenProperties.add(propertyName)) {
                throw new IllegalStateException("Unknown or duplicate saved property number for " + block);
            }

            String valueName = table.getValueName((net.minecraft.block.Block) block, propertyName, values[index + 1]);
            if (valueName == null) {
                throw new IllegalStateException("Unknown saved value number for " + block + "." + propertyName);
            }

            boolean found = false;
            for (IListedProperty<?> candidate : currentProperties) {
                if (!candidate.getName()
                    .equals(propertyName)) continue;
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

}
