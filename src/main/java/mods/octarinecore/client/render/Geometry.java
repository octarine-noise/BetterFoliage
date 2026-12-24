package mods.octarinecore.client.render;

import mods.octarinecore.Utils;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

import static mods.octarinecore.Utils.cross;
import static mods.octarinecore.Utils.pair;
import static mods.octarinecore.client.render.Geometry.Axis.X;
import static mods.octarinecore.client.render.Geometry.Axis.Y;
import static mods.octarinecore.client.render.Geometry.Axis.Z;
import static mods.octarinecore.client.render.Geometry.Dir.N;
import static mods.octarinecore.client.render.Geometry.Dir.P;
import static net.minecraftforge.common.util.ForgeDirection.DOWN;
import static net.minecraftforge.common.util.ForgeDirection.EAST;
import static net.minecraftforge.common.util.ForgeDirection.NORTH;
import static net.minecraftforge.common.util.ForgeDirection.SOUTH;
import static net.minecraftforge.common.util.ForgeDirection.UNKNOWN;
import static net.minecraftforge.common.util.ForgeDirection.UP;
import static net.minecraftforge.common.util.ForgeDirection.WEST;

public final class Geometry {
    private Geometry() {}

    public enum Axis { X, Y, Z }
    public enum Dir { P, N }

    public static final List<Axis> axes = Arrays.asList(X, Y, Z);
    public static final List<Dir> axisDirs = Arrays.asList(P, N);
    public static final ForgeDirection[] forgeDirs = ForgeDirection.VALID_DIRECTIONS;
    public static final Int3[] forgeDirOffsets;

    static {
        forgeDirOffsets = new Int3[forgeDirs.length];
        for (int i = 0; i < forgeDirs.length; i++) {
            forgeDirOffsets[i] = new Int3(forgeDirs[i]);
        }
    }

    public static Axis axis(ForgeDirection self) {
        if (self == EAST || self == WEST) return X;
        if (self == UP || self == DOWN) return Y;
        return Z;
    }

    public static Dir dir(ForgeDirection self) {
        if (self == UP || self == SOUTH || self == EAST) return P;
        return N;
    }

    public static ForgeDirection face(Utils.Pair<Axis, Dir> self) {
        if (self.first == X && self.second == P) return EAST;
        if (self.first == X && self.second == N) return WEST;
        if (self.first == Y && self.second == P) return UP;
        if (self.first == Y && self.second == N) return DOWN;
        if (self.first == Z && self.second == P) return SOUTH;
        if (self.first == Z && self.second == N) return NORTH;
        return UNKNOWN;
    }

    public static List<ForgeDirection> perpendiculars(ForgeDirection self) {
        List<Axis> filtered = new ArrayList<Axis>();
        for (Axis axis : axes) {
            if (axis != axis(self)) filtered.add(axis);
        }
        List<Utils.Pair<Axis, Dir>> crossed = cross(filtered, axisDirs);
        List<ForgeDirection> result = new ArrayList<ForgeDirection>();
        for (Utils.Pair<Axis, Dir> item : crossed) {
            result.add(face(item));
        }
        return result;
    }

    public static Int3 offset(ForgeDirection self) {
        return forgeDirOffsets[self.ordinal()];
    }

    public static Double3 times(ForgeDirection self, double scale) {
        return new Double3(self.offsetX * scale, self.offsetY * scale, self.offsetZ * scale);
    }

    public static Double3 vec(ForgeDirection self) {
        return new Double3(self.offsetX, self.offsetY, self.offsetZ);
    }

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

        public Double3(ForgeDirection dir) {
            this((double) dir.offsetX, (double) dir.offsetY, (double) dir.offsetZ);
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

        public ForgeDirection nearestCardinal() {
            return nearestAngle(this, Arrays.asList(forgeDirs), Geometry::vec).first;
        }

        public Double3 copy() {
            return new Double3(x, y, z);
        }
    }

    public static class Int3 {
        public int x;
        public int y;
        public int z;

        public Int3(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public Int3(ForgeDirection dir) {
            this(dir.offsetX, dir.offsetY, dir.offsetZ);
        }

        public Int3(Utils.Pair<Integer, ForgeDirection> offset) {
            this(offset.first * offset.second.offsetX, offset.first * offset.second.offsetY, offset.first * offset.second.offsetZ);
        }

        public static final Int3 zero = new Int3(0, 0, 0);

        public Int3 plus(Int3 other) {
            return new Int3(x + other.x, y + other.y, z + other.z);
        }

        public Int3 plus(Utils.Pair<Integer, ForgeDirection> other) {
            return new Int3(
                x + other.first * other.second.offsetX,
                y + other.first * other.second.offsetY,
                z + other.first * other.second.offsetZ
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
    }

    public static ForgeDirection[] rotations(ForgeDirection self) {
        ForgeDirection[] result = new ForgeDirection[6];
        for (int idx = 0; idx < 6; idx++) {
            result[idx] = ForgeDirection.values()[ForgeDirection.ROTATION_MATRIX[self.ordinal()][idx]];
        }
        return result;
    }

    public static ForgeDirection rotate(ForgeDirection self, Rotation rot) {
        return rot.forward[self.ordinal()];
    }

    public static Rotation rot(ForgeDirection axis) {
        return Rotation.rot90[axis.ordinal()];
    }

    public static class Rotation {
        public final ForgeDirection[] forward;
        public final ForgeDirection[] reverse;

        public Rotation(ForgeDirection[] forward, ForgeDirection[] reverse) {
            this.forward = forward;
            this.reverse = reverse;
        }

        public Rotation plus(Rotation other) {
            ForgeDirection[] fwd = new ForgeDirection[6];
            ForgeDirection[] rev = new ForgeDirection[6];
            for (int idx = 0; idx < 6; idx++) {
                fwd[idx] = forward[other.forward[idx].ordinal()];
                rev[idx] = other.reverse[reverse[idx].ordinal()];
            }
            return new Rotation(fwd, rev);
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

        public int rotatedComponent(ForgeDirection dir, int x, int y, int z) {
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

        public double rotatedComponent(ForgeDirection dir, double x, double y, double z) {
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
            rot90 = new Rotation[6];
            for (int idx = 0; idx < 6; idx++) {
                rot90[idx] = new Rotation(rotations(forgeDirs[idx].getOpposite()), rotations(forgeDirs[idx]));
            }
            identity = new Rotation(forgeDirs, forgeDirs);
        }
    }

    public static final List<Utils.Pair<ForgeDirection, ForgeDirection>> boxEdges;

    static {
        boxEdges = new ArrayList<Utils.Pair<ForgeDirection, ForgeDirection>>();
        for (ForgeDirection face1 : forgeDirs) {
            for (ForgeDirection face2 : forgeDirs) {
                if (axis(face2).ordinal() > axis(face1).ordinal()) {
                    boxEdges.add(pair(face1, face2));
                }
            }
        }
    }

    public static <T> Utils.Pair<T, Double> nearestPosition(Double3 vertex, Iterable<T> objs, Function<T, Double3> objPos) {
        Utils.Pair<T, Double> best = null;
        for (T obj : objs) {
            double dist = objPos.apply(obj).minus(vertex).length();
            if (best == null || dist < best.second) {
                best = pair(obj, dist);
            }
        }
        return best;
    }

    public static <T> Utils.Pair<T, Double> nearestAngle(Double3 vector, Iterable<T> objs, Function<T, Double3> objAngle) {
        Utils.Pair<T, Double> best = null;
        for (T obj : objs) {
            double score = objAngle.apply(obj).dot(vector);
            if (best == null || score > best.second) {
                best = pair(obj, score);
            }
        }
        return best;
    }

    public static class FaceCorners {
        public final Utils.Pair<ForgeDirection, ForgeDirection> topLeft;
        public final Utils.Pair<ForgeDirection, ForgeDirection> topRight;
        public final Utils.Pair<ForgeDirection, ForgeDirection> bottomLeft;
        public final Utils.Pair<ForgeDirection, ForgeDirection> bottomRight;
        public final Utils.Pair<ForgeDirection, ForgeDirection>[] asArray;
        public final List<Utils.Pair<ForgeDirection, ForgeDirection>> asList;

        public FaceCorners(
            Utils.Pair<ForgeDirection, ForgeDirection> topLeft,
            Utils.Pair<ForgeDirection, ForgeDirection> topRight,
            Utils.Pair<ForgeDirection, ForgeDirection> bottomLeft,
            Utils.Pair<ForgeDirection, ForgeDirection> bottomRight
        ) {
            this.topLeft = topLeft;
            this.topRight = topRight;
            this.bottomLeft = bottomLeft;
            this.bottomRight = bottomRight;
            this.asArray = new Utils.Pair[] { topLeft, topRight, bottomLeft, bottomRight };
            this.asList = Arrays.asList(asArray);
        }

        public FaceCorners(ForgeDirection top, ForgeDirection left) {
            this(
                pair(top, left),
                pair(top, left.getOpposite()),
                pair(top.getOpposite(), left),
                pair(top.getOpposite(), left.getOpposite())
            );
        }
    }

    public static final List<FaceCorners> faceCorners;

    static {
        faceCorners = new ArrayList<FaceCorners>();
        for (ForgeDirection dir : forgeDirs) {
            switch (dir) {
                case DOWN: faceCorners.add(new FaceCorners(SOUTH, WEST)); break;
                case UP: faceCorners.add(new FaceCorners(SOUTH, EAST)); break;
                case NORTH: faceCorners.add(new FaceCorners(WEST, UP)); break;
                case SOUTH: faceCorners.add(new FaceCorners(UP, WEST)); break;
                case WEST: faceCorners.add(new FaceCorners(SOUTH, UP)); break;
                case EAST: faceCorners.add(new FaceCorners(SOUTH, DOWN)); break;
                default: faceCorners.add(new FaceCorners(UNKNOWN, UNKNOWN)); break;
            }
        }
    }
}
