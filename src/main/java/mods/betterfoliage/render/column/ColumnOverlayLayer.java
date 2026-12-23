package mods.betterfoliage.render.column;

import mods.betterfoliage.chunk.BlockContext;
import mods.betterfoliage.chunk.Overlay.ChunkOverlayLayer;
import mods.betterfoliage.config.MainConfig;
import mods.betterfoliage.util.Geometry;
import mods.betterfoliage.util.Geometry.Int3;
import mods.betterfoliage.util.Geometry.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public final class ColumnOverlayLayer {

    /** Index of SOUTH-EAST quadrant. */
    public static final int SE = 0;
    /** Index of NORTH-EAST quadrant. */
    public static final int NE = 1;
    /** Index of NORTH-WEST quadrant. */
    public static final int NW = 2;
    /** Index of SOUTH-WEST quadrant. */
    public static final int SW = 3;

    private ColumnOverlayLayer() {}

    public interface ColumnBlockKey {
        Direction.Axis getAxis();
    }

    public abstract static class ColumnLayerData {

        private ColumnLayerData() {}

        public static final class SpecialRender extends ColumnLayerData {
            public final ColumnBlockKey column;
            public final BlockType upType;
            public final BlockType downType;
            public final QuadrantType[] quadrants;
            public final QuadrantType[] quadrantsTop;
            public final QuadrantType[] quadrantsBottom;

            public SpecialRender(
                    ColumnBlockKey column,
                    BlockType upType,
                    BlockType downType,
                    QuadrantType[] quadrants,
                    QuadrantType[] quadrantsTop,
                    QuadrantType[] quadrantsBottom) {
                this.column = column;
                this.upType = upType;
                this.downType = downType;
                this.quadrants = quadrants;
                this.quadrantsTop = quadrantsTop;
                this.quadrantsBottom = quadrantsBottom;
            }

            public enum BlockType { SOLID, NONSOLID, PARALLEL, PERPENDICULAR }

            public enum QuadrantType {
                SMALL_RADIUS, LARGE_RADIUS, SQUARE, INVISIBLE;

                public boolean continuousWith(QuadrantType other) {
                    return this == other
                            || ((this == SQUARE || this == INVISIBLE) && (other == SQUARE || other == INVISIBLE));
                }

                public boolean discontinuousWith(QuadrantType other) {
                    return !continuousWith(other);
                }
            }

            public SpecialRender copy(
                    ColumnBlockKey column,
                    BlockType upType,
                    BlockType downType,
                    QuadrantType[] quadrants,
                    QuadrantType[] quadrantsTop,
                    QuadrantType[] quadrantsBottom) {
                return new SpecialRender(column, upType, downType, quadrants, quadrantsTop, quadrantsBottom);
            }

            public SpecialRender copy() {
                return copy(column, upType, downType, quadrants, quadrantsTop, quadrantsBottom);
            }

            @Override
            public boolean equals(Object o) {
                if (this == o) return true;
                if (!(o instanceof SpecialRender)) return false;
                SpecialRender that = (SpecialRender) o;
                return Objects.equals(column, that.column)
                        && upType == that.upType
                        && downType == that.downType
                        && Arrays.equals(quadrants, that.quadrants)
                        && Arrays.equals(quadrantsTop, that.quadrantsTop)
                        && Arrays.equals(quadrantsBottom, that.quadrantsBottom);
            }

            @Override
            public int hashCode() {
                int result = Objects.hash(column, upType, downType);
                result = 31 * result + Arrays.hashCode(quadrants);
                result = 31 * result + Arrays.hashCode(quadrantsTop);
                result = 31 * result + Arrays.hashCode(quadrantsBottom);
                return result;
            }

            @Override
            public String toString() {
                return "SpecialRender(column=" + column + ", upType=" + upType + ", downType=" + downType
                        + ", quadrants=" + Arrays.toString(quadrants) + ", quadrantsTop=" + Arrays.toString(quadrantsTop)
                        + ", quadrantsBottom=" + Arrays.toString(quadrantsBottom) + ")";
            }
        }

        public static final class SkipRender extends ColumnLayerData {
            public static final SkipRender INSTANCE = new SkipRender();
            private SkipRender() {}
        }

        public static final class NormalRender extends ColumnLayerData {
            public static final NormalRender INSTANCE = new NormalRender();
            private NormalRender() {}
        }

        public static final class ResolveError extends ColumnLayerData {
            public static final ResolveError INSTANCE = new ResolveError();
            private ResolveError() {}
        }
    }

    public abstract static class ColumnRenderLayer extends ChunkOverlayLayer<ColumnLayerData> {

        public abstract boolean getConnectSolids();
        public abstract boolean getLenientConnect();
        public abstract boolean getDefaultToY();

        public abstract ColumnBlockKey getColumnKey(BlockState state);
        public final List<Int3> allNeighborOffsets = buildNeighborOffsets();

        private static List<Int3> buildNeighborOffsets() {
            List<Int3> result = new ArrayList<Int3>();
            for (int offsetX = -1; offsetX <= 1; offsetX++) {
                for (int offsetY = -1; offsetY <= 1; offsetY++) {
                    for (int offsetZ = -1; offsetZ <= 1; offsetZ++) {
                        result.add(new Int3(offsetX, offsetY, offsetZ));
                    }
                }
            }
            return result;
        }

        @Override
        public void onBlockUpdate(BlockAndTintGetter world, BlockPos pos) {
            for (Int3 offset : allNeighborOffsets) {
                remove(world, Geometry.plus(pos, offset));
            }
        }

        @Override
        public ColumnLayerData calculate(BlockContext.BlockCtx ctx) {
            if (isEnclosed(ctx)) {
                return ColumnLayerData.SkipRender.INSTANCE;
            }
            ColumnBlockKey columnTextures = getColumnKey(ctx.getState());
            if (columnTextures == null) {
                return ColumnLayerData.ResolveError.INSTANCE;
            }
            Direction.Axis logAxis = columnTextures.getAxis();
            if (logAxis == null) {
                if (getDefaultToY()) {
                    logAxis = Direction.Axis.Y;
                } else {
                    return ColumnLayerData.NormalRender.INSTANCE;
                }
            }
            Direction face = Geometry.face(logAxis, Direction.AxisDirection.POSITIVE);
            Rotation baseRotation = Geometry.get(Rotation.fromUp, face);
            ColumnLayerData.SpecialRender.BlockType upType =
                    blockType(ctx, baseRotation, logAxis, new Int3(0, 1, 0));
            ColumnLayerData.SpecialRender.BlockType downType =
                    blockType(ctx, baseRotation, logAxis, new Int3(0, -1, 0));

            ColumnLayerData.SpecialRender.QuadrantType[] quadrants = checkNeighbors(
                    ctx, baseRotation, logAxis, 0,
                    fillArray(ColumnLayerData.SpecialRender.QuadrantType.SMALL_RADIUS));
            ColumnLayerData.SpecialRender.QuadrantType[] quadrantsTop =
                    fillArray(ColumnLayerData.SpecialRender.QuadrantType.SMALL_RADIUS);
            if (upType == ColumnLayerData.SpecialRender.BlockType.PARALLEL) {
                quadrantsTop = checkNeighbors(ctx, baseRotation, logAxis, 1, quadrantsTop);
            }
            ColumnLayerData.SpecialRender.QuadrantType[] quadrantsBottom =
                    fillArray(ColumnLayerData.SpecialRender.QuadrantType.SMALL_RADIUS);
            if (downType == ColumnLayerData.SpecialRender.BlockType.PARALLEL) {
                quadrantsBottom = checkNeighbors(ctx, baseRotation, logAxis, -1, quadrantsBottom);
            }
            return new ColumnLayerData.SpecialRender(
                    columnTextures, upType, downType, quadrants, quadrantsTop, quadrantsBottom);
        }

        /**
         * A column block is only hidden if all its neighbours are opaque. Transparent blocks and other
         * round columns leave it visible, either directly or through their rounded corners.
         */
        private boolean isEnclosed(BlockContext.BlockCtx ctx) {
            for (Direction dir : Geometry.allDirections) {
                BlockContext.BlockCtx neighbor = ctx.offset(dir);
                BlockState neighborState = neighbor.getState();
                if (getColumnKey(neighborState) != null
                        || !neighborState.isSolidRender(neighbor.getWorld(), neighbor.getPos())) {
                    return false;
                }
            }
            return true;
        }

        private static ColumnLayerData.SpecialRender.QuadrantType[] fillArray(
                ColumnLayerData.SpecialRender.QuadrantType value) {
            ColumnLayerData.SpecialRender.QuadrantType[] arr =
                    new ColumnLayerData.SpecialRender.QuadrantType[4];
            Arrays.fill(arr, value);
            return arr;
        }

        protected void upgrade(ColumnLayerData.SpecialRender.QuadrantType[] arr, int idx,
                ColumnLayerData.SpecialRender.QuadrantType value) {
            if (arr[idx].ordinal() < value.ordinal()) {
                arr[idx] = value;
            }
        }

        public ColumnLayerData.SpecialRender.QuadrantType[] checkNeighbors(
                BlockContext.BlockCtx ctx,
                Rotation rotation,
                Direction.Axis logAxis,
                int yOff,
                ColumnLayerData.SpecialRender.QuadrantType[] quadrants) {
            ColumnLayerData.SpecialRender.BlockType blkS = blockType(ctx, rotation, logAxis, new Int3(0, yOff, 1));
            ColumnLayerData.SpecialRender.BlockType blkE = blockType(ctx, rotation, logAxis, new Int3(1, yOff, 0));
            ColumnLayerData.SpecialRender.BlockType blkN = blockType(ctx, rotation, logAxis, new Int3(0, yOff, -1));
            ColumnLayerData.SpecialRender.BlockType blkW = blockType(ctx, rotation, logAxis, new Int3(-1, yOff, 0));

            if (getConnectSolids()) {
                if (blkS == ColumnLayerData.SpecialRender.BlockType.SOLID) {
                    upgrade(quadrants, SW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                    upgrade(quadrants, SE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                }
                if (blkE == ColumnLayerData.SpecialRender.BlockType.SOLID) {
                    upgrade(quadrants, SE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                    upgrade(quadrants, NE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                }
                if (blkN == ColumnLayerData.SpecialRender.BlockType.SOLID) {
                    upgrade(quadrants, NE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                    upgrade(quadrants, NW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                }
                if (blkW == ColumnLayerData.SpecialRender.BlockType.SOLID) {
                    upgrade(quadrants, NW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                    upgrade(quadrants, SW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                }
                if (blkS == ColumnLayerData.SpecialRender.BlockType.SOLID && blkE == ColumnLayerData.SpecialRender.BlockType.SOLID) {
                    upgrade(quadrants, SE, ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE);
                }
                if (blkN == ColumnLayerData.SpecialRender.BlockType.SOLID && blkE == ColumnLayerData.SpecialRender.BlockType.SOLID) {
                    upgrade(quadrants, NE, ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE);
                }
                if (blkN == ColumnLayerData.SpecialRender.BlockType.SOLID && blkW == ColumnLayerData.SpecialRender.BlockType.SOLID) {
                    upgrade(quadrants, NW, ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE);
                }
                if (blkS == ColumnLayerData.SpecialRender.BlockType.SOLID && blkW == ColumnLayerData.SpecialRender.BlockType.SOLID) {
                    upgrade(quadrants, SW, ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE);
                }
            }

            ColumnLayerData.SpecialRender.BlockType blkSE = blockType(ctx, rotation, logAxis, new Int3(1, yOff, 1));
            ColumnLayerData.SpecialRender.BlockType blkNE = blockType(ctx, rotation, logAxis, new Int3(1, yOff, -1));
            ColumnLayerData.SpecialRender.BlockType blkNW = blockType(ctx, rotation, logAxis, new Int3(-1, yOff, -1));
            ColumnLayerData.SpecialRender.BlockType blkSW = blockType(ctx, rotation, logAxis, new Int3(-1, yOff, 1));

            if (getLenientConnect()) {
                if (blkE == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                        && (blkSE == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                        || blkNE == ColumnLayerData.SpecialRender.BlockType.PARALLEL)) {
                    upgrade(quadrants, SE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                    upgrade(quadrants, NE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                }
                if (blkN == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                        && (blkNE == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                        || blkNW == ColumnLayerData.SpecialRender.BlockType.PARALLEL)) {
                    upgrade(quadrants, NE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                    upgrade(quadrants, NW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                }
                if (blkW == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                        && (blkNW == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                        || blkSW == ColumnLayerData.SpecialRender.BlockType.PARALLEL)) {
                    upgrade(quadrants, NW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                    upgrade(quadrants, SW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                }
                if (blkS == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                        && (blkSE == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                        || blkSW == ColumnLayerData.SpecialRender.BlockType.PARALLEL)) {
                    upgrade(quadrants, SW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                    upgrade(quadrants, SE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                }
            }

            if (blkN == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                    && blkW == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                    && (getLenientConnect() || blkNW == ColumnLayerData.SpecialRender.BlockType.PARALLEL)) {
                upgrade(quadrants, SE, ColumnLayerData.SpecialRender.QuadrantType.LARGE_RADIUS);
                upgrade(quadrants, NE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                upgrade(quadrants, SW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                upgrade(quadrants, NW, blkNW == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                        ? ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE
                        : ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
            }
            if (blkS == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                    && blkW == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                    && (getLenientConnect() || blkSW == ColumnLayerData.SpecialRender.BlockType.PARALLEL)) {
                upgrade(quadrants, NE, ColumnLayerData.SpecialRender.QuadrantType.LARGE_RADIUS);
                upgrade(quadrants, SE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                upgrade(quadrants, NW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                upgrade(quadrants, SW, blkSW == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                        ? ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE
                        : ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
            }
            if (blkS == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                    && blkE == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                    && (getLenientConnect() || blkSE == ColumnLayerData.SpecialRender.BlockType.PARALLEL)) {
                upgrade(quadrants, NW, ColumnLayerData.SpecialRender.QuadrantType.LARGE_RADIUS);
                upgrade(quadrants, NE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                upgrade(quadrants, SW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                upgrade(quadrants, SE, blkSE == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                        ? ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE
                        : ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
            }
            if (blkN == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                    && blkE == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                    && (getLenientConnect() || blkNE == ColumnLayerData.SpecialRender.BlockType.PARALLEL)) {
                upgrade(quadrants, SW, ColumnLayerData.SpecialRender.QuadrantType.LARGE_RADIUS);
                upgrade(quadrants, SE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                upgrade(quadrants, NW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                upgrade(quadrants, NE, blkNE == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                        ? ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE
                        : ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
            }
            return quadrants;
        }

        public ColumnLayerData.SpecialRender.BlockType blockType(
                BlockContext.BlockCtx ctx,
                Rotation rotation,
                Direction.Axis axis,
                Int3 offset) {
            Int3 offsetRot = offset.rotate(rotation);
            ColumnBlockKey key = getColumnKey(ctx.state(offsetRot));
            if (key == null) {
                return ctx.offset(offsetRot).isFullBlock()
                        ? ColumnLayerData.SpecialRender.BlockType.SOLID
                        : ColumnLayerData.SpecialRender.BlockType.NONSOLID;
            }
            Direction.Axis keyAxis = key.getAxis();
            if (keyAxis == null) {
                keyAxis = MainConfig.Config.roundLogs.defaultY.get() ? Direction.Axis.Y : null;
            }
            if (keyAxis == null) {
                return ColumnLayerData.SpecialRender.BlockType.SOLID;
            }
            return keyAxis == axis
                    ? ColumnLayerData.SpecialRender.BlockType.PARALLEL
                    : ColumnLayerData.SpecialRender.BlockType.PERPENDICULAR;
        }
    }
}