package mods.octarinecore.common;

import mods.octarinecore.Utils;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

import static net.minecraft.util.EnumFacing.Axis.X;
import static net.minecraft.util.EnumFacing.Axis.Y;
import static net.minecraft.util.EnumFacing.Axis.Z;
import static net.minecraft.util.EnumFacing.AxisDirection.NEGATIVE;
import static net.minecraft.util.EnumFacing.AxisDirection.POSITIVE;
import static net.minecraft.util.EnumFacing.DOWN;
import static net.minecraft.util.EnumFacing.EAST;
import static net.minecraft.util.EnumFacing.NORTH;
import static net.minecraft.util.EnumFacing.SOUTH;
import static net.minecraft.util.EnumFacing.UP;
import static net.minecraft.util.EnumFacing.WEST;

public final class Geometry {

    private Geometry() {}

    public static final List<EnumFacing.Axis> axes = Arrays.asList(X, Y, Z);
    public static final List<EnumFacing.AxisDirection> axisDirs = Arrays.asList(POSITIVE, NEGATIVE);

    public static EnumFacing.AxisDirection dir(EnumFacing self) {
        return self.getAxisDirection();
    }

    public static String sign(EnumFacing.AxisDirection self) {
        return self == POSITIVE ? "+" : "-";
    }

    public static final EnumFacing[] forgeDirs = EnumFacing.values();
    public static final List<EnumFacing> forgeDirsHorizontal = Arrays.asList(NORTH, SOUTH, EAST, WEST);

    public static final List<Int3> forgeDirOffsets;
    static {
        List<Int3> offsets = new ArrayList<Int3>();
        for (EnumFacing facing : forgeDirs) offsets.add(new Int3(facing));
        forgeDirOffsets = offsets;
    }

    public static EnumFacing face(EnumFacing.Axis axis, EnumFacing.AxisDirection direction) {
        if (axis == X && direction == POSITIVE) return EAST;
        if (axis == X && direction == NEGATIVE) return WEST;
        if (axis == Y && direction == POSITIVE) return UP;
        if (axis == Y && direction == NEGATIVE) return DOWN;
        if (axis == Z && direction == POSITIVE) return SOUTH;
        return NORTH;
    }

    public static EnumFacing face(Utils.Pair<EnumFacing.Axis, EnumFacing.AxisDirection> self) {
        return face(self.first, self.second);
    }

    public static List<EnumFacing> perpendiculars(EnumFacing self) {
        List<EnumFacing.Axis> filtered = new ArrayList<EnumFacing.Axis>();
        for (EnumFacing.Axis axis : axes) {
            if (axis != self.getAxis()) filtered.add(axis);
        }
        List<EnumFacing> result = new ArrayList<EnumFacing>();
        for (Utils.Pair<EnumFacing.Axis, EnumFacing.AxisDirection> pair : Utils.cross(filtered, axisDirs)) {
            result.add(face(pair));
        }
        return result;
    }

    public static Int3 offset(EnumFacing self) {
        return forgeDirOffsets.get(self.ordinal());
    }

    /** Old ForgeDirection rotation matrix yanked from 1.7.10 */
    public static int[][] ROTATION_MATRIX() {
        return new int[][] {
            {0, 1, 4, 5, 3, 2, 6},
            {0, 1, 5, 4, 2, 3, 6},
            {5, 4, 2, 3, 0, 1, 6},
            {4, 5, 2, 3, 1, 0, 6},
            {2, 3, 1, 0, 4, 5, 6},
            {3, 2, 0, 1, 4, 5, 6}
        };
    }

    public static Double3 times(EnumFacing self, double scale) {
        return new Double3(
            self.getDirectionVec().getX() * scale,
            self.getDirectionVec().getY() * scale,
            self.getDirectionVec().getZ() * scale
        );
    }

    public static Double3 vec(EnumFacing self) {
        return new Double3(self.getDirectionVec().getX(), self.getDirectionVec().getY(), self.getDirectionVec().getZ());
    }

    public static BlockPos plus(BlockPos self, Int3 other) {
        return self.add(other.x, other.y, other.z);
    }

    /** 3D vector of Doubles. Offers both mutable operations, and immutable operations. */
    public static class Double3 {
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

        public Double3(EnumFacing dir) {
            this(dir.getDirectionVec().getX(), dir.getDirectionVec().getY(), dir.getDirectionVec().getZ());
        }

        public static Double3 zero() {
            return new Double3(0.0, 0.0, 0.0);
        }

        public static Double3 weight(Double3 v1, double weight1, Double3 v2, double weight2) {
            return new Double3(v1.x * weight1 + v2.x * weight2, v1.y * weight1 + v2.y * weight2, v1.z * weight1 + v2.z * weight2);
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
                rot.rotatedComponent(EAST, x, y, z),
                rot.rotatedComponent(UP, x, y, z),
                rot.rotatedComponent(SOUTH, x, y, z)
            );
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
            double rotX = rot.rotatedComponent(EAST, x, y, z);
            double rotY = rot.rotatedComponent(UP, x, y, z);
            double rotZ = rot.rotatedComponent(SOUTH, x, y, z);
            return setTo(rotX, rotY, rotZ);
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
            double inv = 1.0 / length();
            return new Double3(x * inv, y * inv, z * inv);
        }

        public EnumFacing nearestCardinal() {
            return nearestAngle(this, Arrays.asList(forgeDirs), new Function<EnumFacing, Double3>() {
                @Override
                public Double3 apply(EnumFacing facing) {
                    return vec(facing);
                }
            }).first;
        }

        public Double3 copy() {
            return new Double3(x, y, z);
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof Double3)) return false;
            Double3 other = (Double3) obj;
            return Double.compare(other.x, x) == 0 && Double.compare(other.y, y) == 0 && Double.compare(other.z, z) == 0;
        }

        @Override
        public int hashCode() {
            long bits = Double.doubleToLongBits(x);
            int result = (int) (bits ^ (bits >>> 32));
            bits = Double.doubleToLongBits(y);
            result = 31 * result + (int) (bits ^ (bits >>> 32));
            bits = Double.doubleToLongBits(z);
            result = 31 * result + (int) (bits ^ (bits >>> 32));
            return result;
        }
    }

    /** 3D vector of Ints. */
    public static class Int3 {
        public int x;
        public int y;
        public int z;

        public Int3(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public Int3(EnumFacing dir) {
            this(dir.getDirectionVec().getX(), dir.getDirectionVec().getY(), dir.getDirectionVec().getZ());
        }

        public Int3(Utils.Pair<Integer, EnumFacing> offset) {
            this(
                offset.first * offset.second.getDirectionVec().getX(),
                offset.first * offset.second.getDirectionVec().getY(),
                offset.first * offset.second.getDirectionVec().getZ()
            );
        }

        public static final Int3 zero = new Int3(0, 0, 0);

        public Int3 plus(Int3 other) {
            return new Int3(x + other.x, y + other.y, z + other.z);
        }

        public Int3 plus(Utils.Pair<Integer, EnumFacing> other) {
            return new Int3(
                x + other.first * other.second.getDirectionVec().getX(),
                y + other.first * other.second.getDirectionVec().getY(),
                z + other.first * other.second.getDirectionVec().getZ()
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
                rot.rotatedComponent(EAST, x, y, z),
                rot.rotatedComponent(UP, x, y, z),
                rot.rotatedComponent(SOUTH, x, y, z)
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
            int rotX = rot.rotatedComponent(EAST, x, y, z);
            int rotY = rot.rotatedComponent(UP, x, y, z);
            int rotZ = rot.rotatedComponent(SOUTH, x, y, z);
            return setTo(rotX, rotY, rotZ);
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof Int3)) return false;
            Int3 other = (Int3) obj;
            return x == other.x && y == other.y && z == other.z;
        }

        @Override
        public int hashCode() {
            return (x * 31 + y) * 31 + z;
        }
    }

    public static EnumFacing[] rotations(EnumFacing self) {
        EnumFacing[] result = new EnumFacing[6];
        int[][] matrix = ROTATION_MATRIX();
        for (int idx = 0; idx < 6; idx++) {
            result[idx] = EnumFacing.values()[matrix[self.ordinal()][idx]];
        }
        return result;
    }

    public static EnumFacing rotate(EnumFacing self, Rotation rot) {
        return rot.forward[self.ordinal()];
    }

    public static Rotation rot(EnumFacing axis) {
        return Rotation.rot90[axis.ordinal()];
    }

    /**
     * Class representing an arbitrary rotation (or combination of rotations) around cardinal axes by 90 degrees.
     */
    public static class Rotation {
        public final EnumFacing[] forward;
        public final EnumFacing[] reverse;

        public Rotation(EnumFacing[] forward, EnumFacing[] reverse) {
            this.forward = forward;
            this.reverse = reverse;
        }

        public Rotation plus(Rotation other) {
            EnumFacing[] newForward = new EnumFacing[6];
            EnumFacing[] newReverse = new EnumFacing[6];
            for (int idx = 0; idx < 6; idx++) {
                newForward[idx] = forward[other.forward[idx].ordinal()];
                newReverse[idx] = other.reverse[reverse[idx].ordinal()];
            }
            return new Rotation(newForward, newReverse);
        }

        public Rotation unaryMinus() {
            return new Rotation(reverse, forward);
        }

        public Rotation times(int num) {
            switch (num % 4) {
                case 1: return this;
                case 2: return plus(this);
                case 3: return unaryMinus();
                default: return identity;
            }
        }

        public int rotatedComponent(EnumFacing dir, int x, int y, int z) {
            switch (reverse[dir.ordinal()]) {
                case EAST: return x;
                case WEST: return -x;
                case UP: return y;
                case DOWN: return -y;
                case SOUTH: return z;
                case NORTH: return -z;
                default: return 0;
            }
        }

        public double rotatedComponent(EnumFacing dir, double x, double y, double z) {
            switch (reverse[dir.ordinal()]) {
                case EAST: return x;
                case WEST: return -x;
                case UP: return y;
                case DOWN: return -y;
                case SOUTH: return z;
                case NORTH: return -z;
                default: return 0.0;
            }
        }

        public static final Rotation[] rot90;
        public static final Rotation identity;

        static {
            identity = new Rotation(forgeDirs, forgeDirs);
            rot90 = new Rotation[6];
            for (int idx = 0; idx < 6; idx++) {
                rot90[idx] = new Rotation(rotations(forgeDirs[idx].getOpposite()), rotations(forgeDirs[idx]));
            }
        }
    }

    /** List of all 12 box edges, represented as a Pair of EnumFacings */
    public static final List<Utils.Pair<EnumFacing, EnumFacing>> boxEdges;
    static {
        List<Utils.Pair<EnumFacing, EnumFacing>> edges = new ArrayList<Utils.Pair<EnumFacing, EnumFacing>>();
        for (EnumFacing face1 : forgeDirs) {
            for (EnumFacing face2 : forgeDirs) {
                if (face2.getAxis().compareTo(face1.getAxis()) > 0) {
                    edges.add(Utils.Pair.of(face1, face2));
                }
            }
        }
        boxEdges = edges;
    }

    public static <T> Utils.Pair<T, Double> nearestPosition(Double3 vertex, Iterable<T> objs, Function<T, Double3> objPos) {
        Utils.Pair<T, Double> best = null;
        for (T obj : objs) {
            double dist = objPos.apply(obj).minus(vertex).length();
            if (best == null || dist < best.second) best = Utils.Pair.of(obj, dist);
        }
        return best;
    }

    public static <T> Utils.Pair<T, Double> nearestAngle(Double3 vector, Iterable<T> objs, Function<T, Double3> objAngle) {
        Utils.Pair<T, Double> best = null;
        for (T obj : objs) {
            double dot = objAngle.apply(obj).dot(vector);
            if (best == null || dot > best.second) best = Utils.Pair.of(obj, dot);
        }
        return best;
    }

    public static class FaceCorners {
        public final Utils.Pair<EnumFacing, EnumFacing> topLeft;
        public final Utils.Pair<EnumFacing, EnumFacing> topRight;
        public final Utils.Pair<EnumFacing, EnumFacing> bottomLeft;
        public final Utils.Pair<EnumFacing, EnumFacing> bottomRight;
        public final Utils.Pair<EnumFacing, EnumFacing>[] asArray;
        public final List<Utils.Pair<EnumFacing, EnumFacing>> asList;

        public FaceCorners(
            Utils.Pair<EnumFacing, EnumFacing> topLeft,
            Utils.Pair<EnumFacing, EnumFacing> topRight,
            Utils.Pair<EnumFacing, EnumFacing> bottomLeft,
            Utils.Pair<EnumFacing, EnumFacing> bottomRight
        ) {
            this.topLeft = topLeft;
            this.topRight = topRight;
            this.bottomLeft = bottomLeft;
            this.bottomRight = bottomRight;
            @SuppressWarnings("unchecked")
            Utils.Pair<EnumFacing, EnumFacing>[] array = new Utils.Pair[] { topLeft, topRight, bottomLeft, bottomRight };
            this.asArray = array;
            this.asList = Arrays.asList(asArray);
        }

        public FaceCorners(EnumFacing top, EnumFacing left) {
            this(
                Utils.Pair.of(top, left),
                Utils.Pair.of(top, left.getOpposite()),
                Utils.Pair.of(top.getOpposite(), left),
                Utils.Pair.of(top.getOpposite(), left.getOpposite())
            );
        }
    }

    public static final List<FaceCorners> faceCorners;
    static {
        List<FaceCorners> corners = new ArrayList<FaceCorners>();
        for (EnumFacing facing : forgeDirs) {
            switch (facing) {
                case DOWN: corners.add(new FaceCorners(SOUTH, WEST)); break;
                case UP: corners.add(new FaceCorners(SOUTH, EAST)); break;
                case NORTH: corners.add(new FaceCorners(WEST, UP)); break;
                case SOUTH: corners.add(new FaceCorners(UP, WEST)); break;
                case WEST: corners.add(new FaceCorners(SOUTH, UP)); break;
                default: corners.add(new FaceCorners(SOUTH, DOWN)); break;
            }
        }
        faceCorners = corners;
    }
}
