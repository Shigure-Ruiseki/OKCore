package ruiseki.okcore.block.state.property.listed;

import java.util.List;

public final class BooleanProperty extends AbstractListedProperty<Boolean> {

    private static final List<Boolean> ALLOWED_VALUES = List.of(Boolean.FALSE, Boolean.TRUE);

    private BooleanProperty(String name) {
        super(name, Boolean.class, ALLOWED_VALUES, String::valueOf, true);
    }

    public static BooleanProperty create(String name) {
        return new BooleanProperty(name);
    }
}
