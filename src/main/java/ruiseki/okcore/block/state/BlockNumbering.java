package ruiseki.okcore.block.state;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ruiseki.okcore.block.state.SavedValueTable.TableProperty;

/**
 * Maps a block's current listed-property definition to stable indexes in its world's SavedValueTable.
 */
final class BlockNumbering {

    static final int ABSENT = -1;

    private final int[] savedIndexByTableIndex;
    private final int[][] valueIndexByNumber;
    private final int[][] numberByValueIndex;

    BlockNumbering(Map<String, List<String>> valueNamesByProperty, List<TableProperty> tableProperties) {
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

    int[] numberValues(int[] valueIndexes) {
        int[] numbers = new int[savedIndexByTableIndex.length];
        for (int tableIndex = 0; tableIndex < numbers.length; tableIndex++) {
            int savedIndex = savedIndexByTableIndex[tableIndex];
            numbers[tableIndex] = savedIndex >= 0 ? numberByValueIndex[savedIndex][valueIndexes[savedIndex]] : ABSENT;
        }
        return numbers;
    }

    boolean readNumbers(int[] savedNumbers, int[] valueIndexes) {
        int tableSize = savedIndexByTableIndex.length;
        boolean complete = savedNumbers.length <= tableSize;
        for (int tableIndex = 0; tableIndex < Math.min(savedNumbers.length, tableSize); tableIndex++) {
            int number = savedNumbers[tableIndex];
            if (number == ABSENT) continue;
            if (number < 0) {
                throw new IllegalArgumentException(
                    "Saved value number " + number + " (expected " + ABSENT + " or more)");
            }

            int[] indexes = valueIndexByNumber[tableIndex];
            if (number >= indexes.length) {
                complete = false;
                continue;
            }

            int savedIndex = savedIndexByTableIndex[tableIndex];
            if (savedIndex < 0) continue;
            int valueIndex = indexes[number];
            if (valueIndex >= 0) valueIndexes[savedIndex] = valueIndex;
            else complete = false;
        }
        return complete;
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
