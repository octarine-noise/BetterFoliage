package mods.betterfoliage.render.lighting;

import mods.betterfoliage.util.Collections;
import mods.betterfoliage.util.Geometry;
import net.minecraft.core.Direction;

public class AoSideHelper {

    public final Direction[] sides;
    public final Collections.Pair<Direction, Direction>[] cornerSideDirections;
    public final int[] aoIndex;

    private AoSideHelper(Direction face) {
        this.sides = faceSides[face.ordinal()];
        this.cornerSideDirections = faceCorners[face.ordinal()];
        this.aoIndex = new int[faceCornersIdx.length];
        for (int i = 0; i < faceCornersIdx.length; i++) {
            Collections.Pair<Integer, Integer> corner = faceCornersIdx[i];
            aoIndex[i] = boxCornersDirIdx[face.ordinal()][sides[corner.first].ordinal()][sides[corner.second].ordinal()];
        }
    }

    public static boolean equalsUnordered(
            Collections.Triple<Direction, Direction, Direction> a,
            Collections.Triple<Direction, Direction, Direction> b) {
        return contains(a, b.first) && contains(a, b.second) && contains(a, b.third);
    }

    public static boolean contains(Collections.Triple<Direction, Direction, Direction> corner, Direction dir) {
        return corner.first == dir || corner.second == dir || corner.third == dir;
    }

    public static Integer findIdx(
            Collections.Triple<Direction, Direction, Direction>[] array,
            Collections.Triple<Direction, Direction, Direction> corner) {
        for (int idx = 0; idx < array.length; idx++) {
            Collections.Triple<Direction, Direction, Direction> test = array[idx];
            if (contains(test, corner.first) && contains(test, corner.second) && contains(test, corner.third)) {
                return idx;
            }
        }
        return null;
    }

    public static Integer findIdx(
            Collections.Triple<Direction, Direction, Direction>[] array,
            java.util.function.Predicate<Collections.Triple<Direction, Direction, Direction>> predicate) {
        for (int idx = 0; idx < array.length; idx++) {
            if (predicate.test(array[idx])) {
                return idx;
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    public static final Collections.Triple<Direction, Direction, Direction>[] boxCornersUndir =
            new Collections.Triple[8];

  /** Indexing for undirected box corners (component order does not matter). */
    static {
        for (int idx = 0; idx < 8; idx++) {
            boxCornersUndir[idx] = Collections.Triple.of(
                    (idx & 1) != 0 ? Direction.EAST : Direction.WEST,
                    (idx & 2) != 0 ? Direction.UP : Direction.DOWN,
                    (idx & 4) != 0 ? Direction.SOUTH : Direction.NORTH);
        }
    }

    @SuppressWarnings("unchecked")
    public static final Integer[][][] boxCornersUndirIdx = new Integer[6][6][6];

    static {
        Direction[] dirs = Direction.values();
        for (int idx1 = 0; idx1 < 6; idx1++) {
            for (int idx2 = 0; idx2 < 6; idx2++) {
                for (int idx3 = 0; idx3 < 6; idx3++) {
                    boxCornersUndirIdx[idx1][idx2][idx3] = findIdx(
                            boxCornersUndir,
                            Collections.Triple.of(dirs[idx1], dirs[idx2], dirs[idx3]));
                }
            }
        }
    }

    public static final Direction[][] faceSides = new Direction[6][4];

    static {
        for (int faceIdx = 0; faceIdx < 6; faceIdx++) {
            Direction face = Direction.values()[faceIdx];
            Direction[] perp = Geometry.perpendiculars[faceIdx];
            for (int sideIdx = 0; sideIdx < 4; sideIdx++) {
                faceSides[faceIdx][sideIdx] = perp[sideIdx];
            }
        }
    }

  /** Pairs of faceSides indexes that form a valid pair describing a corner. */
    public static final Collections.Pair<Integer, Integer>[] faceCornersIdx = new Collections.Pair[]{
            Collections.Pair.of(0, 2),
            Collections.Pair.of(0, 3),
            Collections.Pair.of(1, 2),
            Collections.Pair.of(1, 3)
    };

    @SuppressWarnings("unchecked")
    public static final Collections.Pair<Direction, Direction>[][] faceCorners =
            new Collections.Pair[6][4];

    static {
        for (int faceIdx = 0; faceIdx < 6; faceIdx++) {
            for (int cornerIdx = 0; cornerIdx < 4; cornerIdx++) {
                Collections.Pair<Integer, Integer> idxPair = faceCornersIdx[cornerIdx];
                faceCorners[faceIdx][cornerIdx] = Collections.Pair.of(
                        faceSides[faceIdx][idxPair.first],
                        faceSides[faceIdx][idxPair.second]);
            }
        }
    }

    @SuppressWarnings("unchecked")
    public static final Collections.Triple<Direction, Direction, Direction>[] boxCornersDir =
            new Collections.Triple[24];

    static {
        for (int idx = 0; idx < 24; idx++) {
            int faceIdx = idx / 4;
            Direction face = Direction.values()[faceIdx];
            int cornerIdx = idx % 4;
            Collections.Pair<Direction, Direction> corner = faceCorners[faceIdx][cornerIdx];
            boxCornersDir[idx] = Collections.Triple.of(face, corner.first, corner.second);
        }
    }

    public static final Integer[][][] boxCornersDirIdx = new Integer[6][6][6];

    static {
        for (int face = 0; face < 6; face++) {
            for (int side1 = 0; side1 < 6; side1++) {
                for (int side2 = 0; side2 < 6; side2++) {
                    final int f = face;
                    final int s1 = side1;
                    final int s2 = side2;
                    boxCornersDirIdx[face][side1][side2] = findIdx(boxCornersDir, new java.util.function.Predicate<Collections.Triple<Direction, Direction, Direction>>() {
                        @Override
                        public boolean test(Collections.Triple<Direction, Direction, Direction> boxCorner) {
                            return boxCorner.first.ordinal() == f
                                    && equalsUnordered(
                                            boxCorner,
                                            Collections.Triple.of(
                                                    Direction.values()[f],
                                                    Direction.values()[s1],
                                                    Direction.values()[s2]));
                        }
                    });
                }
            }
        }
    }

    public static final Integer[][] boxCornersDirFromUndir = new Integer[6][8];

    static {
        for (int faceIdx = 0; faceIdx < 6; faceIdx++) {
            Direction face = Direction.values()[faceIdx];
            for (int undirIdx = 0; undirIdx < 8; undirIdx++) {
                Collections.Triple<Direction, Direction, Direction> corner = boxCornersUndir[undirIdx];
                if (!contains(corner, face)) {
                    boxCornersDirFromUndir[faceIdx][undirIdx] = null;
                } else {
                    final Direction f = face;
                    boxCornersDirFromUndir[faceIdx][undirIdx] = findIdx(boxCornersDir, new java.util.function.Predicate<Collections.Triple<Direction, Direction, Direction>>() {
                        @Override
                        public boolean test(Collections.Triple<Direction, Direction, Direction> it) {
                            return it.first == f && equalsUnordered(it, corner);
                        }
                    });
                }
            }
        }
    }

    public static final AoSideHelper[] forSide = new AoSideHelper[Direction.values().length];

    static {
        Direction[] dirs = Direction.values();
        for (int i = 0; i < dirs.length; i++) {
            forSide[i] = new AoSideHelper(dirs[i]);
        }
    }

    public static int getCornerUndir(double x, double y, double z) {
        int result = 0;
        if (x > 0.0) {
            result += 1;
        }
        if (y > 0.0) {
            result += 2;
        }
        if (z > 0.0) {
            result += 4;
        }
        return result;
    }
}