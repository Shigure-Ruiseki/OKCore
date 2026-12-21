package ruiseki.okcore.block.state;

import java.util.List;

import net.minecraftforge.common.util.ForgeDirection;

import ruiseki.okcore.block.state.property.listed.BooleanProperty;
import ruiseki.okcore.block.state.property.listed.DirectionProperty;
import ruiseki.okcore.block.state.property.unlisted.MetaProperty;
import ruiseki.okcore.helper.DirectionHelpers;

/**
 * Commonly used block state properties.
 */
public final class BlockStateProperties {

    public static final MetaProperty META = MetaProperty.create();

    public static final DirectionProperty HORIZONTAL = DirectionProperty
        .create("facing", List.of(DirectionHelpers.HORIZONTAL_DIRECTIONS));

    public static final DirectionProperty VERTICAL = DirectionProperty
        .create("facing", List.of(DirectionHelpers.VERTICAL_DIRECTIONS));

    public static final DirectionProperty FACING = DirectionProperty
        .create("facing", List.of(ForgeDirection.VALID_DIRECTIONS));

    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    public static final BooleanProperty LIT = BooleanProperty.create("lit");
    public static final BooleanProperty POWERED = BooleanProperty.create("powered");

    private BlockStateProperties() {}
}
