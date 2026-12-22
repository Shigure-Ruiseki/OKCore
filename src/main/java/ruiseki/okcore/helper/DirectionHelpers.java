package ruiseki.okcore.helper;

import java.util.Arrays;
import java.util.Iterator;
import java.util.Locale;
import java.util.Random;
import java.util.function.Predicate;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.util.ForgeDirection;

import ruiseki.okcore.datastructure.StringRepresentable;

/**
 * Utility methods that extend the direction functionality available from
 * {@link ForgeDirection} without modifying Forge's enum.
 */
public final class DirectionHelpers {

    public static final ForgeDirection[] HORIZONTAL_DIRECTIONS = { ForgeDirection.SOUTH, ForgeDirection.WEST,
        ForgeDirection.NORTH, ForgeDirection.EAST };

    public static final ForgeDirection[] VERTICAL_DIRECTIONS = { ForgeDirection.UP, ForgeDirection.DOWN };

    private DirectionHelpers() {}

    public static ForgeDirection yawToDirection6(EntityLivingBase entity) {
        float pitch = entity.rotationPitch;

        if (pitch > 60) {
            return ForgeDirection.UP;
        }
        if (pitch < -60) {
            return ForgeDirection.DOWN;
        }

        return yawToDirection4(entity);
    }

    public static ForgeDirection yawToDirection4(EntityLivingBase entity) {
        int yaw = MathHelper.floor_double((entity.rotationYaw * 4F / 360F) + 0.5D) & 3;
        return switch (yaw) {
            case 1 -> ForgeDirection.EAST;
            case 2 -> ForgeDirection.SOUTH;
            case 3 -> ForgeDirection.WEST;
            default -> ForgeDirection.NORTH;
        };
    }

    public static ForgeDirection metaToDirection6(int meta) {
        return ForgeDirection.getOrientation(meta & 7);
    }

    public static int direction6ToMeta(ForgeDirection direction) {
        return direction.ordinal() & 7;
    }

    public static ForgeDirection metaToDirection4(int meta) {
        return ForgeDirection.getOrientation((meta & 3) + 2);
    }

    public static int direction4ToMeta(ForgeDirection direction) {
        if (direction.ordinal() < 2) {
            return 0;
        }
        return direction.ordinal() - 2;
    }

    public static int directionToRotationX(ForgeDirection direction) {
        return direction == ForgeDirection.DOWN ? 180 : direction.ordinal();
    }

    public static int directionToRotationY(ForgeDirection direction) {
        return switch (direction) {
            case SOUTH -> 180;
            case WEST -> 90;
            case EAST -> 270;
            default -> 0;
        };
    }

    /**
     * Converts a horizontal angle to a direction. 0 degrees points SOUTH,
     * matching the vanilla EnumFacing angle convention.
     */
    public static ForgeDirection fromAngle(double angle) {
        int index = MathHelper.floor_double(angle / 90.0D + 0.5D) & 3;
        return byHorizontalIndex(index);
    }

    public static int getHorizontalIndex(ForgeDirection direction) {
        return switch (direction) {
            case SOUTH -> 0;
            case WEST -> 1;
            case NORTH -> 2;
            case EAST -> 3;
            default -> -1;
        };
    }

    public static ForgeDirection byHorizontalIndex(int index) {
        return HORIZONTAL_DIRECTIONS[index & 3];
    }

    public static boolean isHorizontal(ForgeDirection direction) {
        Axis axis = getAxis(direction);
        return axis != null && axis.isHorizontal();
    }

    public static boolean isVertical(ForgeDirection direction) {
        Axis axis = getAxis(direction);
        return axis != null && axis.isVertical();
    }

    /**
     * Returns null for ForgeDirection.UNKNOWN.
     */
    public static Axis getAxis(ForgeDirection direction) {
        return switch (direction) {
            case DOWN, UP -> Axis.Y;
            case NORTH, SOUTH -> Axis.Z;
            case WEST, EAST -> Axis.X;
            default -> null;
        };
    }

    public static AxisDirection getAxisDirection(ForgeDirection direction) {
        return switch (direction) {
            case DOWN, NORTH, WEST -> AxisDirection.NEGATIVE;
            case UP, SOUTH, EAST -> AxisDirection.POSITIVE;
            default -> null;
        };
    }

    public static ForgeDirection getFacingFromAxis(Axis axis, AxisDirection axisDirection) {
        return switch (axis) {
            case X -> axisDirection == AxisDirection.POSITIVE ? ForgeDirection.EAST : ForgeDirection.WEST;
            case Y -> axisDirection == AxisDirection.POSITIVE ? ForgeDirection.UP : ForgeDirection.DOWN;
            case Z -> axisDirection == AxisDirection.POSITIVE ? ForgeDirection.SOUTH : ForgeDirection.NORTH;
        };
    }

    public static ForgeDirection rotateY(ForgeDirection direction) {
        return switch (direction) {
            case NORTH -> ForgeDirection.EAST;
            case EAST -> ForgeDirection.SOUTH;
            case SOUTH -> ForgeDirection.WEST;
            case WEST -> ForgeDirection.NORTH;
            default -> direction;
        };
    }

    public static ForgeDirection rotateYCCW(ForgeDirection direction) {
        return switch (direction) {
            case NORTH -> ForgeDirection.WEST;
            case WEST -> ForgeDirection.SOUTH;
            case SOUTH -> ForgeDirection.EAST;
            case EAST -> ForgeDirection.NORTH;
            default -> direction;
        };
    }

    /**
     * Finds the direction of the dominant vector component.
     */
    public static ForgeDirection getFacingFromVector(float x, float y, float z) {
        float absX = Math.abs(x);
        float absY = Math.abs(y);
        float absZ = Math.abs(z);

        if (absX > absY && absX > absZ) {
            return x < 0.0F ? ForgeDirection.WEST : ForgeDirection.EAST;
        }
        if (absY > absZ) {
            return y < 0.0F ? ForgeDirection.DOWN : ForgeDirection.UP;
        }
        if (absZ > 0.0F) {
            return z < 0.0F ? ForgeDirection.NORTH : ForgeDirection.SOUTH;
        }
        return ForgeDirection.NORTH;
    }

    public enum Axis implements Predicate<ForgeDirection>, StringRepresentable {

        X,
        Y,
        Z;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public boolean isVertical() {
            return this == Y;
        }

        public boolean isHorizontal() {
            return this != Y;
        }

        @Override
        public boolean test(ForgeDirection direction) {
            return getAxis(direction) == this;
        }
    }

    public enum AxisDirection {

        POSITIVE(1, "Towards positive"),
        NEGATIVE(-1, "Towards negative");

        private final int offset;
        private final String description;

        AxisDirection(int offset, String description) {
            this.offset = offset;
            this.description = description;
        }

        public int getOffset() {
            return offset;
        }

        public String getDescription() {
            return description;
        }

        public AxisDirection getOpposite() {
            return this == POSITIVE ? NEGATIVE : POSITIVE;
        }
    }

    public enum Plane implements Predicate<ForgeDirection>, Iterable<ForgeDirection> {

        HORIZONTAL(ForgeDirection.NORTH, ForgeDirection.EAST, ForgeDirection.SOUTH, ForgeDirection.WEST),
        VERTICAL(ForgeDirection.DOWN, ForgeDirection.UP);

        private final ForgeDirection[] directions;

        Plane(ForgeDirection... directions) {
            this.directions = directions;
        }

        @Override
        public boolean test(ForgeDirection direction) {
            return getAxis(direction) != null
                && (this == HORIZONTAL ? getAxis(direction).isHorizontal() : getAxis(direction).isVertical());
        }

        @Override
        public Iterator<ForgeDirection> iterator() {
            return Arrays.asList(directions)
                .iterator();
        }

        public ForgeDirection random(Random random) {
            return directions[random.nextInt(directions.length)];
        }

        public int getIndex(ForgeDirection direction) {
            for (int i = 0; i < directions.length; i++) {
                if (directions[i] == direction) {
                    return i;
                }
            }
            return -1;
        }
    }
}
