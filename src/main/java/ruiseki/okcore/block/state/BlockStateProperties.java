package ruiseki.okcore.block.state;

import java.util.List;

import net.minecraftforge.common.util.ForgeDirection;
import ruiseki.okcore.block.state.property.listed.BooleanProperty;
import ruiseki.okcore.block.state.property.listed.DirectionProperty;

/**
 * Commonly used block state properties.
 */
public final class BlockStateProperties {

    public static final DirectionProperty HORIZONTAL = DirectionProperty.create(
        "horizontal",
        List.of(ForgeDirection.NORTH, ForgeDirection.SOUTH, ForgeDirection.WEST, ForgeDirection.EAST));

    public static final DirectionProperty VERTICAL = DirectionProperty.create(
        "vertical",
        List.of(ForgeDirection.UP, ForgeDirection.DOWN));

    public static final DirectionProperty FACING = DirectionProperty.create(
        "facing",
        List.of(
            ForgeDirection.DOWN,
            ForgeDirection.UP,
            ForgeDirection.NORTH,
            ForgeDirection.SOUTH,
            ForgeDirection.WEST,
            ForgeDirection.EAST));

    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    public static final BooleanProperty LIT = BooleanProperty.create("lit");
    public static final BooleanProperty POWERED = BooleanProperty.create("powered");

    private BlockStateProperties() {
    }
}
