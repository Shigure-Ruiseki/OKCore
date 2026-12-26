
package ruiseki.okcore.block.state.property.listed;

import java.util.Arrays;
import java.util.Collection;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;

public class EnumProperty<E extends Enum<E>> extends AbstractListedProperty<E> {

    protected EnumProperty(String name, Class<E> enumClass, Collection<E> allowedValues,
        Function<E, String> nameProvider) {
        super(name, enumClass, allowedValues, nameProvider);
    }

    protected EnumProperty(String name, Class<E> enumClass) {
        this(name, enumClass, Arrays.asList(enumClass.getEnumConstants()), EnumProperty::defaultName);
    }

    protected EnumProperty(String name, Class<E> enumClass, Predicate<E> filter) {
        this(
            name,
            enumClass,
            Arrays.stream(enumClass.getEnumConstants())
                .filter(filter)
                .toList(),
            EnumProperty::defaultName);
    }

    private static String defaultName(Enum<?> value) {
        return value.name()
            .toLowerCase(Locale.ROOT);
    }

    public static <E extends Enum<E>> EnumProperty<E> create(String name, Class<E> enumClass) {
        return new EnumProperty<>(name, enumClass);
    }

    public static <E extends Enum<E>> EnumProperty<E> create(String name, Class<E> enumClass, Predicate<E> filter) {
        return new EnumProperty<>(name, enumClass, filter);
    }

    public static <E extends Enum<E>> EnumProperty<E> create(String name, Class<E> enumClass, E... values) {
        return new EnumProperty<>(name, enumClass, Arrays.asList(values), EnumProperty::defaultName);
    }

    public static <E extends Enum<E>> EnumProperty<E> create(String name, Class<E> enumClass, Collection<E> values) {
        return new EnumProperty<>(name, enumClass, values, EnumProperty::defaultName);
    }

    public static <E extends Enum<E>> EnumProperty<E> create(String name, Class<E> enumClass, Collection<E> values,
        Function<E, String> nameProvider) {
        return new EnumProperty<>(name, enumClass, values, nameProvider);
    }
}
