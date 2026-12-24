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

    private static volatile SavedValueNumbers current;
    private final IdentityHashMap<Block, BlockNumbering> numberingByBlock = new IdentityHashMap<>();
    private final Set<Block> resetBlocks = ConcurrentHashMap.newKeySet();

    private SavedValueNumbers() {}

    static void loadWorld(SavedValueTable table) {
        IdentityHashMap<Block, Map<String, List<String>>> definitions = new IdentityHashMap<>();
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
        // Publish only after all block mappings are fully initialized.
        current = numbers;
    }

    static void unloadWorld() {
        current = null;
    }

    public static int[] numberSavedValues(IBlockState state) {
        SavedValueNumbers numbers = loaded();
        BlockNumbering numbering = numbers.findNumbering(state);
        if (state instanceof BlockState blockState) return numbering.numberValues(blockState);
        return numbering.numberValues(findValueIndexes(state));
    }

    /**
     * Restores the values represented by saved world numbers. Values that no longer exist are reset to the
     * property's default; this is deliberately tolerant so a bad or outdated chunk entry cannot abort world loading.
     */
    public static IBlockState readSavedValues(IBlockState initialState, int[] savedNumbers) {
        SavedValueNumbers numbers = loaded();
        BlockNumbering numbering = numbers.findNumbering(initialState);
        if (initialState instanceof BlockState blockState) {
            long result = numbering.readMapIndex(savedNumbers, blockState);
            if (!BlockNumbering.isComplete(result)) numbers.logReset(initialState.getBlock());
            return blockState.withSavedValueMapIndex(BlockNumbering.getMapIndex(result));
        }

        int[] valueIndexes = findValueIndexes(initialState);
        if (!numbering.readNumbers(savedNumbers, valueIndexes)) {
            numbers.logReset(initialState.getBlock());
        }

        IBlockState state = initialState;
        Collection<IListedProperty<?>> properties = ((IBlockStateNative) initialState.getBlock())
            .okcore$getStateContainer()
            .getProperties();
        int i = 0;
        for (IListedProperty<?> property : properties) {
            state = withValue(state, property, valueIndexes[i++]);
        }
        return state;
    }

    private static SavedValueNumbers loaded() {
        SavedValueNumbers numbers = current;
        if (numbers != null) return numbers;

        if (OKCore._instance == null || !SavedValueTable.getInstance(OKCore._instance)
            .ensureWorldLoaded()) {
            throw new IllegalStateException("SavedValueTable is not available before a server world is loaded");
        }

        numbers = current;
        if (numbers == null) {
            throw new IllegalStateException("SavedValueNumbers was not initialized with the loaded world");
        }
        return numbers;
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
        Collection<IListedProperty<?>> properties = ((IBlockStateNative) state.getBlock()).okcore$getStateContainer()
            .getProperties();
        int[] indexes = new int[properties.size()];
        int i = 0;
        for (IListedProperty<?> property : properties) {
            indexes[i++] = indexOf(property, state);
        }
        return indexes;
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static int indexOf(IListedProperty property, IBlockState state) {
        int index = 0;
        Comparable value = state.getValue(property);
        for (Object allowed : property.getAllowedValues()) {
            if (allowed.equals(value)) return index;
            index++;
        }
        return -1;
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static IBlockState withValue(IBlockState state, IListedProperty property, int valueIndex) {
        if (valueIndex < 0) return state;
        int index = 0;
        for (Object value : property.getAllowedValues()) {
            if (index++ == valueIndex) return state.withProperty(property, (Comparable) value);
        }
        return state;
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
