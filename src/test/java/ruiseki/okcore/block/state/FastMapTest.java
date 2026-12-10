package ruiseki.okcore.block.state;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.Test;

import com.google.common.collect.ImmutableMap;

import ruiseki.okcore.block.state.property.IListedProperty;
import ruiseki.okcore.block.state.property.IUnlistedProperty;
import ruiseki.okcore.block.state.property.listed.BooleanProperty;
import ruiseki.okcore.block.state.property.listed.IntegerProperty;

public class FastMapTest {

    private static final BooleanProperty ENABLED = BooleanProperty.create("enabled");
    private static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 2);
    private static final List<IListedProperty<?>> PROPERTIES = List.of(ENABLED, LEVEL);
    private static final ImmutableMap<IUnlistedProperty<?>, Optional<?>> NO_UNLISTED_PROPERTIES = ImmutableMap.of();

    @Test
    public void shouldUseFastMapForListedPropertyLookupsAndTransitions() {
        List<BlockState> states = createStates();
        FastMap fastMap = new FastMap(PROPERTIES, states);

        for (int stateIndex = 0; stateIndex < states.size(); stateIndex++) {
            BlockState state = states.get(stateIndex);
            assertEquals(state.getValue(ENABLED), fastMap.getValue(stateIndex, 0));
            assertEquals(state.getValue(LEVEL), fastMap.getValue(stateIndex, 1));
            for (Boolean value : ENABLED.getAllowedValues()) {
                assertEquals(
                    value,
                    state.withProperty(ENABLED, value)
                        .getValue(ENABLED));
            }
            for (Integer value : LEVEL.getAllowedValues()) {
                assertEquals(
                    value,
                    state.withProperty(LEVEL, value)
                        .getValue(LEVEL));
            }
        }

        assertEquals(2, fastMap.getPropertyCount());
        assertEquals(0, fastMap.getPropertyIndex(ENABLED));
        assertEquals(1, fastMap.getPropertyIndex(LEVEL));
        assertEquals(-1, fastMap.getPropertyIndex(BooleanProperty.create("other")));
    }

    @Test
    public void shouldUseMixedRadixIndicesForEveryCombination() {
        List<BlockState> states = createStates();
        FastMap fastMap = new FastMap(PROPERTIES, states);

        assertEquals(6, states.size());

        for (int stateIndex = 0; stateIndex < states.size(); stateIndex++) {
            BlockState state = states.get(stateIndex);
            assertEquals(state.getValue(ENABLED), fastMap.getValue(stateIndex, 0));
            assertEquals(state.getValue(LEVEL), fastMap.getValue(stateIndex, 1));
        }

        assertSame(states.get(3), fastMap.with(0, 0, true));
        assertSame(states.get(2), fastMap.with(0, 1, 2));
        assertSame(states.get(4), fastMap.with(3, 1, 1));
        assertNull(fastMap.with(0, 1, 99));
    }

    @Test
    public void shouldDecodePowerOfTwoRadicesWithBitOperations() {
        BooleanProperty first = BooleanProperty.create("first");
        BooleanProperty second = BooleanProperty.create("second");
        List<IListedProperty<?>> properties = List.of(first, second);
        List<BlockState> states = new ArrayList<>();

        for (Boolean firstValue : first.getAllowedValues()) {
            for (Boolean secondValue : second.getAllowedValues()) {
                ImmutableMap<IListedProperty<?>, Comparable<?>> values = ImmutableMap
                    .<IListedProperty<?>, Comparable<?>>builder()
                    .put(first, firstValue)
                    .put(second, secondValue)
                    .build();
                states.add(new BlockState(null, values, NO_UNLISTED_PROPERTIES));
            }
        }

        FastMap fastMap = new FastMap(properties, states);
        for (int stateIndex = 0; stateIndex < states.size(); stateIndex++) {
            assertEquals((stateIndex >>> 1) & 1, fastMap.getValueIndex(stateIndex, 0));
            assertEquals(stateIndex & 1, fastMap.getValueIndex(stateIndex, 1));
        }
    }

    @Test
    public void shouldFallBackToDivisionForNonPowerOfTwoRadixOrStride() {
        List<BlockState> states = createStates();
        FastMap fastMap = new FastMap(PROPERTIES, states);

        for (int stateIndex = 0; stateIndex < states.size(); stateIndex++) {
            assertEquals(stateIndex / 3 % 2, fastMap.getValueIndex(stateIndex, 0));
            assertEquals(stateIndex % 3, fastMap.getValueIndex(stateIndex, 1));
        }
    }

    @Test
    public void shouldFindEqualButNonIdenticalValuesWithFastutil() {
        IntegerProperty highLevel = IntegerProperty.create("high_level", 256, 258);
        List<BlockState> states = new ArrayList<>();

        for (Integer value : highLevel.getAllowedValues()) {
            ImmutableMap<IListedProperty<?>, Comparable<?>> values = ImmutableMap
                .<IListedProperty<?>, Comparable<?>>builder()
                .put(highLevel, value)
                .build();
            states.add(new BlockState(null, values, NO_UNLISTED_PROPERTIES));
        }

        new FastMap(List.of(highLevel), states);

        assertSame(
            states.get(0),
            states.get(0)
                .withProperty(highLevel, Integer.valueOf(256)));
        assertSame(
            states.get(2),
            states.get(0)
                .withProperty(highLevel, Integer.valueOf(258)));
    }

    @Test
    public void shouldExposeListedPropertiesThroughCompatibilityView() {
        List<BlockState> states = createStates();
        new FastMap(PROPERTIES, states);

        BlockState state = states.get(0);

        assertEquals(ImmutableMap.of(ENABLED, false, LEVEL, 0), state.getProperties());
    }

    @Test
    public void shouldReuseImmutablePropertyKeyCollection() {
        List<BlockState> states = createStates();
        new FastMap(PROPERTIES, states);

        BlockState state = states.get(0);
        assertEquals(PROPERTIES, new ArrayList<>(state.getPropertyKeys()));
        assertSame(state.getPropertyKeys(), state.getPropertyKeys());
        assertThrows(
            UnsupportedOperationException.class,
            () -> state.getPropertyKeys()
                .clear());
    }

    @Test
    public void shouldReturnSameStateWhenPropertyValueDoesNotChange() {
        List<BlockState> states = createStates();
        new FastMap(PROPERTIES, states);

        BlockState state = states.get(4);

        assertSame(state, state.withProperty(ENABLED, true));
        assertSame(state, state.withProperty(LEVEL, 1));
    }

    @Test
    public void shouldRejectDuplicateStateCombinations() {
        List<BlockState> states = createStates();
        states.set(1, states.get(0));

        assertThrows(IllegalStateException.class, () -> new FastMap(PROPERTIES, states));
    }

    @Test
    public void shouldRejectMissingStateCombinations() {
        List<BlockState> states = createStates();
        states.remove(states.size() - 1);

        assertThrows(IllegalStateException.class, () -> new FastMap(PROPERTIES, states));
    }

    @Test
    public void shouldUseIndependentFastutilIndexesForOverlappingProperties() {
        IntegerProperty first = IntegerProperty.create("first_large", 256, 262);
        IntegerProperty second = IntegerProperty.create("second_large", 258, 264);
        List<BlockState> states = new ArrayList<>();

        for (Integer firstValue : first.getAllowedValues()) {
            for (Integer secondValue : second.getAllowedValues()) {
                ImmutableMap<IListedProperty<?>, Comparable<?>> values = ImmutableMap
                    .<IListedProperty<?>, Comparable<?>>builder()
                    .put(first, firstValue)
                    .put(second, secondValue)
                    .build();
                states.add(new BlockState(null, values, NO_UNLISTED_PROPERTIES));
            }
        }

        FastMap fastMap = new FastMap(List.of(first, second), states);
        BlockState initial = states.get(0);
        BlockState changedFirst = (BlockState) initial.withProperty(first, Integer.valueOf(262));
        BlockState changedSecond = (BlockState) initial.withProperty(second, Integer.valueOf(264));

        assertEquals(Integer.valueOf(262), changedFirst.getValue(first));
        assertEquals(Integer.valueOf(258), changedFirst.getValue(second));
        assertEquals(Integer.valueOf(256), changedSecond.getValue(first));
        assertEquals(Integer.valueOf(264), changedSecond.getValue(second));
        assertNull(fastMap.with(0, 0, 999));
        assertNull(fastMap.with(0, 1, 999));
    }

    private static List<BlockState> createStates(IntegerProperty property) {
        List<BlockState> states = new ArrayList<>();
        for (Integer value : property.getAllowedValues()) {
            ImmutableMap<IListedProperty<?>, Comparable<?>> values = ImmutableMap
                .<IListedProperty<?>, Comparable<?>>builder()
                .put(property, value)
                .build();
            states.add(new BlockState(null, values, NO_UNLISTED_PROPERTIES));
        }
        return states;
    }

    private static List<BlockState> createStates() {
        List<BlockState> states = new ArrayList<>();

        for (Boolean enabled : ENABLED.getAllowedValues()) {
            for (Integer level : LEVEL.getAllowedValues()) {
                states.add(createState(enabled, level));
            }
        }

        return states;
    }

    private static BlockState createState(Boolean enabled, Integer level) {
        ImmutableMap<IListedProperty<?>, Comparable<?>> values = ImmutableMap
            .<IListedProperty<?>, Comparable<?>>builder()
            .put(ENABLED, enabled)
            .put(LEVEL, level)
            .build();

        return new BlockState(null, values, NO_UNLISTED_PROPERTIES);
    }
}
