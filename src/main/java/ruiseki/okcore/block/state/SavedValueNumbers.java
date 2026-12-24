package ruiseki.okcore.block.state;

import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.block.Block;

import org.apache.logging.log4j.Level;

import ruiseki.okcore.OKCore;
import ruiseki.okcore.block.state.property.IListedProperty;

/**
 * Converts listed blockstate values to and from the stable numbers of the loaded world's SavedValueTable.
 */
public final class SavedValueNumbers {

    private static volatile SavedValueNumbers current = new SavedValueNumbers();
    private final Map<Block, BlockNumbering> numberingByBlock = new IdentityHashMap<>();
    private final Set<Block> resetBlocks = ConcurrentHashMap.newKeySet();

    private SavedValueNumbers() {}

    static void loadWorld(SavedValueTable table) {
        Map<Block, Map<String, List<String>>> definitions = new IdentityHashMap<>();
        for (Object rawBlock : Block.blockRegistry) {
            Block block = (Block) rawBlock;
            if (!(block instanceof IBlockStateNative nativeBlock)) continue;
            Collection<IListedProperty<?>> properties = nativeBlock.okcore$getStateContainer()
                .getProperties();
            if (properties.isEmpty()) continue;

            Map<String, List<String>> valuesByProperty = new LinkedHashMap<>();
            for (IListedProperty<?> property : properties) {
                valuesByProperty.put(property.getName(), valueNames(property));
            }
            String registryName = SavedValueTable.getRegistryName(block);
            if (registryName == null) continue;
            table.merge(registryName, valuesByProperty);
            definitions.put(block, valuesByProperty);
        }

        SavedValueNumbers numbers = new SavedValueNumbers();
        for (Map.Entry<Block, Map<String, List<String>>> entry : definitions.entrySet()) {
            String registryName = SavedValueTable.getRegistryName(entry.getKey());
            numbers.numberingByBlock
                .put(entry.getKey(), new BlockNumbering(entry.getValue(), table.getProperties(registryName)));
        }
        current = numbers;
    }

    static void unloadWorld() {
        current = new SavedValueNumbers();
    }

    public static int[] numberSavedValues(IBlockState state) {
        SavedValueNumbers numbers = loaded();
        return numbers.findNumbering(state)
            .numberValues(findValueIndexes(state));
    }

    /**
     * Restores the values represented by saved world numbers. Values that no longer exist are reset to the
     * property's default; this is deliberately tolerant so a bad or outdated chunk entry cannot abort world loading.
     */
    public static IBlockState readSavedValues(IBlockState initialState, int[] savedNumbers) {
        SavedValueNumbers numbers = loaded();
        int[] valueIndexes = findValueIndexes(initialState);
        if (!numbers.findNumbering(initialState)
            .readNumbers(savedNumbers, valueIndexes)) {
            numbers.logReset(initialState.getBlock());
        }

        IBlockState state = initialState;
        List<IListedProperty<?>> properties = listedProperties(initialState);
        for (int i = 0; i < properties.size(); i++) {
            state = withValue(state, properties.get(i), valueIndexes[i]);
        }
        return state;
    }

    private static SavedValueNumbers loaded() {
        if (OKCore._instance == null || !SavedValueTable.getInstance(OKCore._instance)
            .ensureWorldLoaded()) {
            throw new IllegalStateException("SavedValueTable is not available before a server world is loaded");
        }
        return current;
    }

    private BlockNumbering findNumbering(IBlockState state) {
        BlockNumbering numbering = numberingByBlock.get(state.getBlock());
        if (numbering == null) {
            throw new IllegalStateException(
                "World table without block " + SavedValueTable.getRegistryName(state.getBlock()));
        }
        return numbering;
    }

    private static int[] findValueIndexes(IBlockState state) {
        List<IListedProperty<?>> properties = listedProperties(state);
        int[] indexes = new int[properties.size()];
        for (int i = 0; i < indexes.length; i++) {
            indexes[i] = indexOf(properties.get(i), state);
        }
        return indexes;
    }

    private static List<IListedProperty<?>> listedProperties(IBlockState state) {
        return new ArrayList<>(
            ((IBlockStateNative) state.getBlock()).okcore$getStateContainer()
                .getProperties());
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static int indexOf(IListedProperty property, IBlockState state) {
        return new ArrayList<>(property.getAllowedValues()).indexOf(state.getValue(property));
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static IBlockState withValue(IBlockState state, IListedProperty property, int valueIndex) {
        List values = new ArrayList(property.getAllowedValues());
        if (valueIndex < 0 || valueIndex >= values.size()) return state;
        return state.withProperty(property, (Comparable) values.get(valueIndex));
    }

    private static <T extends Comparable<T>> List<String> valueNames(IListedProperty<T> property) {
        List<String> names = new ArrayList<>();
        for (T value : property.getAllowedValues()) names.add(property.valueToString(value));
        return names;
    }

    private void logReset(Block block) {
        if (resetBlocks.add(block)) {
            OKCore.okLog(
                Level.WARN,
                "Reset unavailable saved blockstate values to defaults (Block={})",
                SavedValueTable.getRegistryName(block));
        }
    }
}
