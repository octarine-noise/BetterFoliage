package mods.betterfoliage.util;

import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Quaternion;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public final class Geometry {

    private Geometry() {}

    public static final double EPSILON_ZERO = 0.05;
    public static final double EPSILON_ONE = 0.95;

    public static final List<Direction.Axis> axes = Arrays.asList(Direction.Axis.X, Direction.Axis.Y, Direction.Axis.Z);
    public static final List<Direction.AxisDirection> axisDirs = Arrays.asList(
            Direction.AxisDirection.POSITIVE, Direction.AxisDirection.NEGATIVE);
    public static final Direction[] allDirections = Direction.values();
    public static final List<Direction> horizontalDirections = Arrays.asList(
            Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST);

    public static final Int3[] allDirOffsets;
    public static final Direction[] directionsAndNull;
    public static final Direction[][] perpendiculars;

    static {
        allDirOffsets = new Int3[allDirections.length];
        for (Direction dir : allDirections) {
            allDirOffsets[dir.ordinal()] = new Int3(dir);
        }

        directionsAndNull = new Direction[]{
                Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null
        };

        perpendiculars = new Direction[allDirections.length][];
        for (Direction dir : allDirections) {
            perpendiculars[dir.ordinal()] = perpendiculars(dir);
        }
    }

    public static final BoxFace[] boxFaces = new BoxFace[]{
            new BoxFace(Direction.SOUTH, Direction.WEST),
            new BoxFace(Direction.SOUTH, Direction.EAST),
            new BoxFace(Direction.WEST, Direction.UP),
            new BoxFace(Direction.UP, Direction.WEST),
            new BoxFace(Direction.SOUTH, Direction.UP),
            new BoxFace(Direction.SOUTH, Direction.DOWN)
    };

    public static final List<Collections.Pair<Direction, Direction>> boxEdges;

    static {
        ArrayList<Collections.Pair<Direction, Direction>> edges = new ArrayList<>();
        for (Direction face1 : allDirections) {
            for (Direction face2 : allDirections) {
                if (face2.getAxis().compareTo(face1.getAxis()) > 0) {
                    edges.add(Collections.Pair.of(face1, face2));
                }
            }
        }
        boxEdges = edges;
    }

    public static int[][] ROTATION_MATRIX() {
        return new int[][]{
                {0, 1, 4, 5, 3, 2, 6},
                {0, 1, 5, 4, 2, 3, 6},
                {5, 4, 2, 3, 0, 1, 6},
                {4, 5, 2, 3, 1, 0, 6},
                {2, 3, 1, 0, 4, 5, 6},
                {3, 2, 0, 1, 4, 5, 6}
        };
    }

    public static Direction.AxisDirection dir(Direction direction) {
        return direction.getAxisDirection();
    }

    public static String sign(Direction.AxisDirection axisDirection) {
        if (axisDirection == Direction.AxisDirection.POSITIVE) {
            return "+";
        }
        return "-";
    }

    public static Direction face(Direction.Axis axis, Direction.AxisDirection axisDirection) {
        if (axis == Direction.Axis.X) {
            return axisDirection == Direction.AxisDirection.POSITIVE ? Direction.EAST : Direction.WEST;
        }
        if (axis == Direction.Axis.Y) {
            return axisDirection == Direction.AxisDirection.POSITIVE ? Direction.UP : Direction.DOWN;
        }
        if (axisDirection == Direction.AxisDirection.POSITIVE) {
            return Direction.SOUTH;
        }
        return Direction.NORTH;
    }

    public static Int3 offset(Direction direction) {
        return allDirOffsets[direction.ordinal()];
    }

    public static Double3 vec(Direction direction) {
        return new Double3(direction);
    }

    public static Direction[] perpendiculars(Direction direction) {
        ArrayList<Direction> result = new ArrayList<>();
        for (Direction.Axis axis : axes) {
            if (axis == direction.getAxis()) {
                continue;
            }
            result.add(face(axis, Direction.AxisDirection.POSITIVE));
            result.add(face(axis, Direction.AxisDirection.NEGATIVE));
        }
        return result.toArray(new Direction[0]);
    }

    public static Direction rotate(Direction direction, Rotation rot) {
        return rot.forward[direction.ordinal()];
    }

    public static Rotation rot(Direction axis) {
        return Rotation.rot90[axis.ordinal()];
    }

    public static Double3 times(Direction direction, double scale) {
        return new Double3(
                direction.getNormal().getX() * scale,
                direction.getNormal().getY() * scale,
                direction.getNormal().getZ() * scale
        );
    }

    public static BlockPos plus(BlockPos pos, Int3 other) {
        return new BlockPos(pos.getX() + other.x, pos.getY() + other.y, pos.getZ() + other.z);
    }

    public static <T> T get(T[] array, Direction face) {
        return array[face.ordinal()];
    }

    public static Direction[] rotations(Direction direction) {
        int[][] matrix = ROTATION_MATRIX();
        Direction[] result = new Direction[6];
        int[] row = matrix[direction.ordinal()];
        for (int idx = 0; idx < 6; idx++) {
            result[idx] = Direction.values()[row[idx]];
        }
        return result;
    }

    public static <T> Collections.Pair<T, Double> nearestPosition(Double3 vertex, Iterable<T> objs, Function<T, Double3> objPos) {
        Collections.Pair<T, Double> best = null;
        for (T obj : objs) {
            double len = objPos.apply(obj).minus(vertex).length();
            if (best == null || len < best.second) {
                best = Collections.Pair.of(obj, len);
            }
        }
        return best;
    }

    public static <T> Collections.Pair<T, Double> nearestAngle(Double3 vector, Iterable<T> objs, Function<T, Double3> objAngle) {
        Collections.Pair<T, Double> best = null;
        for (T obj : objs) {
            double dot = objAngle.apply(obj).dot(vector);
            if (best == null || dot > best.second) {
                best = Collections.Pair.of(obj, dot);
            }
        }
        return best;
    }

    public static final class Double3 {
        public double x;
        public double y;
        public double z;

        public Double3(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public Double3(float x, float y, float z) {
            this((double) x, (double) y, (double) z);
        }

        public Double3(Direction dir) {
            this(dir.getNormal().getX(), dir.getNormal().getY(), dir.getNormal().getZ());
        }

        public static Double3 zero() {
            return new Double3(0.0, 0.0, 0.0);
        }

        public static Double3 weight(Double3 v1, double weight1, Double3 v2, double weight2) {
            return new Double3(
                    v1.x * weight1 + v2.x * weight2,
                    v1.y * weight1 + v2.y * weight2,
                    v1.z * weight1 + v2.z * weight2
            );
        }

        public static Double3 lerp(double delta, Double3 first, Double3 second) {
            return first.plus(second.minus(first).times(delta));
        }

        public Double3 plus(Double3 other) {
            return new Double3(x + other.x, y + other.y, z + other.z);
        }

        public Double3 unaryMinus() {
            return new Double3(-x, -y, -z);
        }

        public Double3 minus(Double3 other) {
            return new Double3(x - other.x, y - other.y, z - other.z);
        }

        public Double3 times(double scale) {
            return new Double3(x * scale, y * scale, z * scale);
        }

        public Double3 times(Double3 other) {
            return new Double3(x * other.x, y * other.y, z * other.z);
        }

        public Double3 rotate(Rotation rot) {
            return new Double3(
                    rot.rotatedComponent(Direction.EAST, x, y, z),
                    rot.rotatedComponent(Direction.UP, x, y, z),
                    rot.rotatedComponent(Direction.SOUTH, x, y, z)
            );
        }

        public Double3 rotate(Quaternion quat) {
            Quaternion q = new Quaternion(quat);
            q.mul(new Quaternion((float) x, (float) y, (float) z, 0.0F));
            Quaternion qConj = new Quaternion(quat);
            qConj.conj();
            q.mul(qConj);
            return new Double3(q.i(), q.j(), q.k());
        }

        public Double3 setTo(Double3 other) {
            x = other.x;
            y = other.y;
            z = other.z;
            return this;
        }

        public Double3 setTo(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
            return this;
        }

        public Double3 setTo(float x, float y, float z) {
            return setTo((double) x, (double) y, (double) z);
        }

        public Double3 add(Double3 other) {
            x += other.x;
            y += other.y;
            z += other.z;
            return this;
        }

        public Double3 add(double x, double y, double z) {
            this.x += x;
            this.y += y;
            this.z += z;
            return this;
        }

        public Double3 sub(Double3 other) {
            x -= other.x;
            y -= other.y;
            z -= other.z;
            return this;
        }

        public Double3 sub(double x, double y, double z) {
            this.x -= x;
            this.y -= y;
            this.z -= z;
            return this;
        }

        public Double3 invert() {
            x = -x;
            y = -y;
            z = -z;
            return this;
        }

        public Double3 mul(double scale) {
            x *= scale;
            y *= scale;
            z *= scale;
            return this;
        }

        public Double3 mul(Double3 other) {
            x *= other.x;
            y *= other.y;
            z *= other.z;
            return this;
        }

        public Double3 rotateMut(Rotation rot) {
            return setTo(
                    rot.rotatedComponent(Direction.EAST, x, y, z),
                    rot.rotatedComponent(Direction.UP, x, y, z),
                    rot.rotatedComponent(Direction.SOUTH, x, y, z)
            );
        }

        public double dot(Double3 other) {
            return x * other.x + y * other.y + z * other.z;
        }

        public Double3 cross(Double3 o) {
            return new Double3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x);
        }

        public double length() {
            return Math.sqrt(x * x + y * y + z * z);
        }

        public Double3 normalize() {
            double len = length();
            double factor = 1.0 / len;
            return new Double3(x * factor, y * factor, z * factor);
        }

        public Direction nearestCardinal() {
            return nearestAngle(this, Arrays.asList(allDirections), Geometry::vec).first;
        }

        public Double3 copy() {
            return new Double3(x, y, z);
        }

        public Double3 copy(double x, double y, double z) {
            return new Double3(x, y, z);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Double3)) return false;
            Double3 double3 = (Double3) o;
            return Double.compare(double3.x, x) == 0
                    && Double.compare(double3.y, y) == 0
                    && Double.compare(double3.z, z) == 0;
        }

        @Override
        public int hashCode() {
            return Objects.hash(x, y, z);
        }

        @Override
        public String toString() {
            return "Double3(" + x + ", " + y + ", " + z + ")";
        }
    }

    public static final class Int3 {
        public int x;
        public int y;
        public int z;

        public Int3(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public Int3(Direction dir) {
            this(dir.getNormal().getX(), dir.getNormal().getY(), dir.getNormal().getZ());
        }

        public Int3(Collections.Pair<Integer, Direction> offset) {
            this(
                    offset.first * offset.second.getNormal().getX(),
                    offset.first * offset.second.getNormal().getY(),
                    offset.first * offset.second.getNormal().getZ()
            );
        }

        public static final Int3 zero = new Int3(0, 0, 0);

        public Int3 plus(Int3 other) {
            return new Int3(x + other.x, y + other.y, z + other.z);
        }

        public Int3 plus(Collections.Pair<Integer, Direction> other) {
            return new Int3(
                    x + other.first * other.second.getNormal().getX(),
                    y + other.first * other.second.getNormal().getY(),
                    z + other.first * other.second.getNormal().getZ()
            );
        }

        public Int3 unaryMinus() {
            return new Int3(-x, -y, -z);
        }

        public Int3 minus(Int3 other) {
            return new Int3(x - other.x, y - other.y, z - other.z);
        }

        public Int3 times(int scale) {
            return new Int3(x * scale, y * scale, z * scale);
        }

        public Int3 times(Int3 other) {
            return new Int3(x * other.x, y * other.y, z * other.z);
        }

        public Int3 rotate(Rotation rot) {
            return new Int3(
                    rot.rotatedComponent(Direction.EAST, x, y, z),
                    rot.rotatedComponent(Direction.UP, x, y, z),
                    rot.rotatedComponent(Direction.SOUTH, x, y, z)
            );
        }

        public Int3 setTo(Int3 other) {
            x = other.x;
            y = other.y;
            z = other.z;
            return this;
        }

        public Int3 setTo(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
            return this;
        }

        public Int3 add(Int3 other) {
            x += other.x;
            y += other.y;
            z += other.z;
            return this;
        }

        public Int3 sub(Int3 other) {
            x -= other.x;
            y -= other.y;
            z -= other.z;
            return this;
        }

        public Int3 invert() {
            x = -x;
            y = -y;
            z = -z;
            return this;
        }

        public Int3 mul(int scale) {
            x *= scale;
            y *= scale;
            z *= scale;
            return this;
        }

        public Int3 mul(Int3 other) {
            x *= other.x;
            y *= other.y;
            z *= other.z;
            return this;
        }

        public Int3 rotateMut(Rotation rot) {
            return setTo(
                    rot.rotatedComponent(Direction.EAST, x, y, z),
                    rot.rotatedComponent(Direction.UP, x, y, z),
                    rot.rotatedComponent(Direction.SOUTH, x, y, z)
            );
        }

        public Int3 copy() {
            return new Int3(x, y, z);
        }

        public Int3 copy(int x, int y, int z) {
            return new Int3(x, y, z);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Int3)) return false;
            Int3 int3 = (Int3) o;
            return x == int3.x && y == int3.y && z == int3.z;
        }

        @Override
        public int hashCode() {
            return Objects.hash(x, y, z);
        }

        @Override
        public String toString() {
            return "Int3(" + x + ", " + y + ", " + z + ")";
        }
    }

    public static class Rotation {
        public final Direction[] forward;
        public final Direction[] reverse;

        public static final Rotation[] rot90;
        public static final Rotation identity;
        public static final Rotation[] fromUp;

        static {
            rot90 = new Rotation[allDirections.length];
            for (int idx = 0; idx < allDirections.length; idx++) {
                Direction dir = allDirections[idx];
                rot90[idx] = new Rotation(rotations(dir.getOpposite()), rotations(dir));
            }
            identity = new Rotation(allDirections, allDirections);
            fromUp = new Rotation[]{
                    rot90[Direction.EAST.ordinal()].times(2),
                    identity,
                    rot90[Direction.WEST.ordinal()],
                    rot90[Direction.EAST.ordinal()],
                    rot90[Direction.SOUTH.ordinal()],
                    rot90[Direction.NORTH.ordinal()]
            };
        }

        public Rotation(Direction[] forward, Direction[] reverse) {
            this.forward = forward;
            this.reverse = reverse;
        }

        public Rotation plus(Rotation other) {
            Direction[] newForward = new Direction[6];
            Direction[] newReverse = new Direction[6];
            for (int idx = 0; idx < 6; idx++) {
                newForward[idx] = forward[other.forward[idx].ordinal()];
            }
            for (int idx = 0; idx < 6; idx++) {
                newReverse[idx] = other.reverse[reverse[idx].ordinal()];
            }
            return new Rotation(newForward, newReverse);
        }

        public Rotation unaryMinus() {
            return new Rotation(reverse, forward);
        }

        public Rotation times(int num) {
            int mod = num % 4;
            if (mod == 1) {
                return this;
            }
            if (mod == 2) {
                return plus(this);
            }
            if (mod == 3) {
                return unaryMinus();
            }
            return identity;
        }

        public int rotatedComponent(Direction dir, int x, int y, int z) {
            switch (reverse[dir.ordinal()]) {
                case EAST:
                    return x;
                case WEST:
                    return -x;
                case UP:
                    return y;
                case DOWN:
                    return -y;
                case SOUTH:
                    return z;
                case NORTH:
                    return -z;
                default:
                    return 0;
            }
        }

        public double rotatedComponent(Direction dir, double x, double y, double z) {
            switch (reverse[dir.ordinal()]) {
                case EAST:
                    return x;
                case WEST:
                    return -x;
                case UP:
                    return y;
                case DOWN:
                    return -y;
                case SOUTH:
                    return z;
                case NORTH:
                    return -z;
                default:
                    return 0.0;
            }
        }
    }

    public static final class BoxFace {
        public final Direction top;
        public final Direction left;
        public final List<Collections.Pair<Direction, Direction>> allCorners;

        public BoxFace(Direction top, Direction left) {
            this.top = top;
            this.left = left;
            this.allCorners = Arrays.asList(
                    Collections.Pair.of(top, left),
                    Collections.Pair.of(top, left.getOpposite()),
                    Collections.Pair.of(top.getOpposite(), left),
                    Collections.Pair.of(top.getOpposite(), left.getOpposite())
            );
        }
    }
}