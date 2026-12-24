package ruiseki.okcore.block.state;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.block.Block;

import org.apache.logging.log4j.Level;

import ruiseki.okcore.OKCore;
import ruiseki.okcore.block.state.SavedValueTable.TableProperty;
import ruiseki.okcore.block.state.property.IListedProperty;

/**
 * Converts native blockstate values to and from the stable numbers of the loaded world's SavedValueTable.
 */
public final class SavedValueNumbers {

    private static final long COMPLETE_FLAG = 1L << Integer.SIZE;
    private static final long MAP_INDEX_MASK = 0xFFFF_FFFFL;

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
        if (!(state instanceof BlockState blockState)) {
            throw new IllegalArgumentException("SavedValueNumbers requires the native BlockState implementation");
        }
        SavedValueNumbers numbers = loaded();
        return numbers.findNumbering(state)
            .numberValues(blockState);
    }

    /**
     * Restores values represented by saved world numbers. Values that no longer exist are reset to the property's
     * default; a malformed or outdated chunk entry cannot abort world loading.
     */
    public static IBlockState readSavedValues(IBlockState initialState, int[] savedNumbers) {
        if (!(initialState instanceof BlockState blockState)) {
            throw new IllegalArgumentException("SavedValueNumbers requires the native BlockState implementation");
        }

        SavedValueNumbers numbers = loaded();
        BlockNumbering numbering = numbers.findNumbering(initialState);
        long result = numbering.readMapIndex(savedNumbers, blockState);
        if ((result & COMPLETE_FLAG) == 0) numbers.logReset(initialState.getBlock());
        return blockState.withSavedValueMapIndex((int) (result & MAP_INDEX_MASK));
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

    /**
     * Per-block mapping between the current listed-property definition and its world's stable table indexes.
     */
    private static final class BlockNumbering {

        private static final int ABSENT = -1;

        private final int[] savedIndexByTableIndex;
        private final int[][] valueIndexByNumber;
        private final int[][] numberByValueIndex;

        private BlockNumbering(Map<String, List<String>> valueNamesByProperty, List<TableProperty> tableProperties) {
            List<String> propertyNames = new ArrayList<>(valueNamesByProperty.keySet());
            List<String> tablePropertyNames = new ArrayList<>();
            for (TableProperty property : tableProperties) tablePropertyNames.add(property.getName());

            savedIndexByTableIndex = mapNames(tablePropertyNames, propertyNames);
            int[] tableIndexBySavedIndex = mapNames(propertyNames, tablePropertyNames);

            valueIndexByNumber = new int[tableProperties.size()][];
            for (int tableIndex = 0; tableIndex < valueIndexByNumber.length; tableIndex++) {
                int savedIndex = savedIndexByTableIndex[tableIndex];
                List<String> currentNames = savedIndex >= 0 ? valueNamesByProperty.get(propertyNames.get(savedIndex))
                    : List.of();
                valueIndexByNumber[tableIndex] = mapNames(
                    tableProperties.get(tableIndex)
                        .getValueNames(),
                    currentNames);
            }

            numberByValueIndex = new int[propertyNames.size()][];
            for (int savedIndex = 0; savedIndex < numberByValueIndex.length; savedIndex++) {
                String propertyName = propertyNames.get(savedIndex);
                int tableIndex = tableIndexBySavedIndex[savedIndex];
                if (tableIndex < 0) throw rejectMissing(propertyName);

                List<String> currentNames = valueNamesByProperty.get(propertyName);
                numberByValueIndex[savedIndex] = mapNames(
                    currentNames,
                    tableProperties.get(tableIndex)
                        .getValueNames());
                for (int valueIndex = 0; valueIndex < currentNames.size(); valueIndex++) {
                    if (numberByValueIndex[savedIndex][valueIndex] < 0) {
                        throw rejectMissing(propertyName + "=" + currentNames.get(valueIndex));
                    }
                }
            }
        }

        private int[] numberValues(BlockState state) {
            int[] numbers = new int[savedIndexByTableIndex.length];
            for (int tableIndex = 0; tableIndex < numbers.length; tableIndex++) {
                int savedIndex = savedIndexByTableIndex[tableIndex];
                if (savedIndex < 0) {
                    numbers[tableIndex] = ABSENT;
                    continue;
                }
                int valueIndex = state.getFastMapValueIndex(savedIndex);
                numbers[tableIndex] = numberByValueIndex[savedIndex][valueIndex];
            }
            return numbers;
        }

        /**
         * Applies saved values directly to a native state's FastMap index. The high bit carries the completeness
         * flag, avoiding a temporary value-index array and result wrapper on the decode path.
         */
        private long readMapIndex(int[] savedNumbers, BlockState state) {
            int mapIndex = state.getFastMapIndex();
            int tableSize = savedIndexByTableIndex.length;
            boolean complete = savedNumbers.length <= tableSize;
            for (int tableIndex = 0; tableIndex < Math.min(savedNumbers.length, tableSize); tableIndex++) {
                int number = savedNumbers[tableIndex];
                if (number == ABSENT) continue;
                if (number < 0) throw new IllegalArgumentException(
                    "Saved value number " + number + " (expected " + ABSENT + " or more)");
                int[] indexes = valueIndexByNumber[tableIndex];
                if (number >= indexes.length) {
                    complete = false;
                    continue;
                }
                int savedIndex = savedIndexByTableIndex[tableIndex];
                if (savedIndex < 0) continue;
                int valueIndex = indexes[number];
                if (valueIndex < 0) {
                    complete = false;
                    continue;
                }
                int oldValueIndex = state.getFastMapValueIndex(savedIndex);
                mapIndex += state.getFastMapPartialIndex(savedIndex, valueIndex)
                    - state.getFastMapPartialIndex(savedIndex, oldValueIndex);
            }
            return (complete ? COMPLETE_FLAG : 0L) | (mapIndex & MAP_INDEX_MASK);
        }

        private static int[] mapNames(List<String> from, List<String> to) {
            Map<String, Integer> indexByName = new HashMap<>();
            for (int i = 0; i < to.size(); i++) indexByName.putIfAbsent(to.get(i), i);
            int[] indexes = new int[from.size()];
            for (int i = 0; i < indexes.length; i++) indexes[i] = indexByName.getOrDefault(from.get(i), -1);
            return indexes;
        }

        private static IllegalArgumentException rejectMissing(String name) {
            return new IllegalArgumentException(
                "World table without " + name + " (expected every registered listed property and value to be present)");
        }
    }
}
