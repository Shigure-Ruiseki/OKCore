package ruiseki.okcore.block.state.property.listed;

import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

import net.minecraftforge.common.util.ForgeDirection;

public class DirectionProperty extends EnumProperty<ForgeDirection> {

    public static final DirectionProperty HORIZONTAL_FACING = create(
        "horizontal_facing",
        List.of(ForgeDirection.NORTH, ForgeDirection.SOUTH, ForgeDirection.WEST, ForgeDirection.EAST));

    public static final DirectionProperty VERTICAL_FACING = create(
        "vertical_facing",
        List.of(ForgeDirection.UP, ForgeDirection.DOWN));

    public static final DirectionProperty FACING = create(
        "facing",
        List.of(
            ForgeDirection.DOWN,
            ForgeDirection.UP,
            ForgeDirection.NORTH,
            ForgeDirection.SOUTH,
            ForgeDirection.WEST,
            ForgeDirection.EAST));

    protected DirectionProperty(String name, Collection<ForgeDirection> values) {
        super(name, ForgeDirection.class, values, DirectionProperty::getSerializedName);
    }

    protected DirectionProperty(String name, Predicate<ForgeDirection> filter) {
        super(name, ForgeDirection.class, filter);
    }

    protected DirectionProperty(String name) {
        super(name, ForgeDirection.class);
    }

    private static String getSerializedName(ForgeDirection direction) {
        return direction.name()
            .toLowerCase(java.util.Locale.ROOT);
    }

    public static DirectionProperty create(String name) {
        return new DirectionProperty(name);
    }

    public static DirectionProperty create(String name, Predicate<ForgeDirection> filter) {
        return new DirectionProperty(name, filter);
    }

    public static DirectionProperty create(String name, Collection<ForgeDirection> values) {
        return new DirectionProperty(name, values);
    }

    public static DirectionProperty create() {
        return create("facing");
    }
}
