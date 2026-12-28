package mods.betterfoliage.client.render.column;

import mods.betterfoliage.client.chunk.Overlay;
import mods.betterfoliage.client.render.Utils;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.resource.ModelProcessor;
import mods.octarinecore.common.Geometry;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public final class OverlayLayer {

    private OverlayLayer() {}

    public static final int SE = 0;
    public static final int NE = 1;
    public static final int NW = 2;
    public static final int SW = 3;

    @SideOnly(Side.CLIENT)
    public static abstract class ColumnLayerData {
        @SideOnly(Side.CLIENT)
        public static class SpecialRender extends ColumnLayerData {
            public final RenderData.ColumnTextureInfo column;
            public final BlockType upType;
            public final BlockType downType;
            public final QuadrantType[] quadrants;
            public final QuadrantType[] quadrantsTop;
            public final QuadrantType[] quadrantsBottom;

            public SpecialRender(
                RenderData.ColumnTextureInfo column,
                BlockType upType,
                BlockType downType,
                QuadrantType[] quadrants,
                QuadrantType[] quadrantsTop,
                QuadrantType[] quadrantsBottom
            ) {
                this.column = column;
                this.upType = upType;
                this.downType = downType;
                this.quadrants = quadrants;
                this.quadrantsTop = quadrantsTop;
                this.quadrantsBottom = quadrantsBottom;
            }

            public enum BlockType { SOLID, NONSOLID, PARALLEL, PERPENDICULAR }
            public enum QuadrantType { SMALL_RADIUS, LARGE_RADIUS, SQUARE, INVISIBLE }
        }

        public static final ColumnLayerData SkipRender = new ColumnLayerData() {};
        public static final ColumnLayerData NormalRender = new ColumnLayerData() {};
        public static final ColumnLayerData ResolveError = new ColumnLayerData() {};
    }

    public static abstract class ColumnRenderLayer implements Overlay.ChunkOverlayLayer<ColumnLayerData> {

        public abstract ModelProcessor.ModelRenderRegistry<RenderData.ColumnTextureInfo> getRegistry();
        public abstract Predicate<IBlockState> getBlockPredicate();
        public abstract Predicate<IBlockState> getSurroundPredicate();
        public abstract boolean getConnectSolids();
        public abstract boolean getLenientConnect();
        public abstract boolean getDefaultToY();

        public final List<Geometry.Int3> allNeighborOffsets;
        {
            List<Geometry.Int3> offsets = new ArrayList<Geometry.Int3>();
            for (int offsetX = -1; offsetX <= 1; offsetX++) {
                for (int offsetY = -1; offsetY <= 1; offsetY++) {
                    for (int offsetZ = -1; offsetZ <= 1; offsetZ++) {
                        offsets.add(new Geometry.Int3(offsetX, offsetY, offsetZ));
                    }
                }
            }
            allNeighborOffsets = offsets;
        }

        @Override
        public void onBlockUpdate(IBlockAccess world, BlockPos pos) {
            if (!ConfigEnabled.roundLogs()) return;
            for (Geometry.Int3 offset : allNeighborOffsets) {
                Overlay.ChunkOverlayManager.INSTANCE.clear(this, Geometry.plus(pos, offset));
            }
        }

        private static final class ConfigEnabled {
            static boolean roundLogs() {
                return mods.betterfoliage.client.config.Config.INSTANCE.enabled.get()
                    && mods.betterfoliage.client.config.Config.INSTANCE.roundLogs.enabled.get();
            }
        }

        @Override
        public ColumnLayerData calculate(IBlockAccess world, BlockPos pos) {
            return calculate(new AbstractBlockRenderingHandler.BlockContext(world, pos));
        }

        public ColumnLayerData calculate(AbstractBlockRenderingHandler.BlockContext ctx) {
            if (ctx.isSurroundedBy(getSurroundPredicate())) return ColumnLayerData.SkipRender;
            RenderData.ColumnTextureInfo columnTextures = getRegistry().get(ctx);
            if (columnTextures == null) return ColumnLayerData.ResolveError;

            EnumFacing.Axis logAxis = columnTextures.getAxis();
            if (logAxis == null) {
                logAxis = EnumFacing.Axis.Y;
            }

            Geometry.Rotation baseRotation = Utils.rotationFromUp[
                Geometry.face(logAxis, EnumFacing.AxisDirection.POSITIVE).ordinal()
            ];

            ColumnLayerData.SpecialRender.BlockType upType = blockType(ctx, baseRotation, logAxis, new Geometry.Int3(0, 1, 0));
            ColumnLayerData.SpecialRender.BlockType downType = blockType(ctx, baseRotation, logAxis, new Geometry.Int3(0, -1, 0));

            ColumnLayerData.SpecialRender.QuadrantType[] quadrants = filled(ColumnLayerData.SpecialRender.QuadrantType.SMALL_RADIUS);
            checkNeighbors(quadrants, ctx, baseRotation, logAxis, 0);
            ColumnLayerData.SpecialRender.QuadrantType[] quadrantsTop = filled(ColumnLayerData.SpecialRender.QuadrantType.SMALL_RADIUS);
            if (upType == ColumnLayerData.SpecialRender.BlockType.PARALLEL) checkNeighbors(quadrantsTop, ctx, baseRotation, logAxis, 1);
            ColumnLayerData.SpecialRender.QuadrantType[] quadrantsBottom = filled(ColumnLayerData.SpecialRender.QuadrantType.SMALL_RADIUS);
            if (downType == ColumnLayerData.SpecialRender.BlockType.PARALLEL) checkNeighbors(quadrantsBottom, ctx, baseRotation, logAxis, -1);
            return new ColumnLayerData.SpecialRender(columnTextures, upType, downType, quadrants, quadrantsTop, quadrantsBottom);
        }

        private static ColumnLayerData.SpecialRender.QuadrantType[] filled(ColumnLayerData.SpecialRender.QuadrantType value) {
            ColumnLayerData.SpecialRender.QuadrantType[] array = new ColumnLayerData.SpecialRender.QuadrantType[4];
            for (int i = 0; i < 4; i++) array[i] = value;
            return array;
        }

        public static void upgrade(ColumnLayerData.SpecialRender.QuadrantType[] self, int idx, ColumnLayerData.SpecialRender.QuadrantType value) {
            if (self[idx].ordinal() < value.ordinal()) self[idx] = value;
        }

        public ColumnLayerData.SpecialRender.QuadrantType[] checkNeighbors(
            ColumnLayerData.SpecialRender.QuadrantType[] self,
            AbstractBlockRenderingHandler.BlockContext ctx,
            Geometry.Rotation rotation,
            EnumFacing.Axis logAxis,
            int yOff
        ) {
            ColumnLayerData.SpecialRender.BlockType blkS = blockType(ctx, rotation, logAxis, new Geometry.Int3(0, yOff, 1));
            ColumnLayerData.SpecialRender.BlockType blkE = blockType(ctx, rotation, logAxis, new Geometry.Int3(1, yOff, 0));
            ColumnLayerData.SpecialRender.BlockType blkN = blockType(ctx, rotation, logAxis, new Geometry.Int3(0, yOff, -1));
            ColumnLayerData.SpecialRender.BlockType blkW = blockType(ctx, rotation, logAxis, new Geometry.Int3(-1, yOff, 0));

            if (getConnectSolids()) {
                if (blkS == ColumnLayerData.SpecialRender.BlockType.SOLID) {
                    upgrade(self, SW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                    upgrade(self, SE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                }
                if (blkE == ColumnLayerData.SpecialRender.BlockType.SOLID) {
                    upgrade(self, SE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                    upgrade(self, NE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                }
                if (blkN == ColumnLayerData.SpecialRender.BlockType.SOLID) {
                    upgrade(self, NE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                    upgrade(self, NW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                }
                if (blkW == ColumnLayerData.SpecialRender.BlockType.SOLID) {
                    upgrade(self, NW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                    upgrade(self, SW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                }
                if (blkS == ColumnLayerData.SpecialRender.BlockType.SOLID && blkE == ColumnLayerData.SpecialRender.BlockType.SOLID)
                    upgrade(self, SE, ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE);
                if (blkN == ColumnLayerData.SpecialRender.BlockType.SOLID && blkE == ColumnLayerData.SpecialRender.BlockType.SOLID)
                    upgrade(self, NE, ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE);
                if (blkN == ColumnLayerData.SpecialRender.BlockType.SOLID && blkW == ColumnLayerData.SpecialRender.BlockType.SOLID)
                    upgrade(self, NW, ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE);
                if (blkS == ColumnLayerData.SpecialRender.BlockType.SOLID && blkW == ColumnLayerData.SpecialRender.BlockType.SOLID)
                    upgrade(self, SW, ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE);
            }

            ColumnLayerData.SpecialRender.BlockType blkSE = blockType(ctx, rotation, logAxis, new Geometry.Int3(1, yOff, 1));
            ColumnLayerData.SpecialRender.BlockType blkNE = blockType(ctx, rotation, logAxis, new Geometry.Int3(1, yOff, -1));
            ColumnLayerData.SpecialRender.BlockType blkNW = blockType(ctx, rotation, logAxis, new Geometry.Int3(-1, yOff, -1));
            ColumnLayerData.SpecialRender.BlockType blkSW = blockType(ctx, rotation, logAxis, new Geometry.Int3(-1, yOff, 1));

            if (getLenientConnect()) {
                if (blkE == ColumnLayerData.SpecialRender.BlockType.PARALLEL && (blkSE == ColumnLayerData.SpecialRender.BlockType.PARALLEL || blkNE == ColumnLayerData.SpecialRender.BlockType.PARALLEL)) {
                    upgrade(self, SE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                    upgrade(self, NE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                }
                if (blkN == ColumnLayerData.SpecialRender.BlockType.PARALLEL && (blkNE == ColumnLayerData.SpecialRender.BlockType.PARALLEL || blkNW == ColumnLayerData.SpecialRender.BlockType.PARALLEL)) {
                    upgrade(self, NE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                    upgrade(self, NW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                }
                if (blkW == ColumnLayerData.SpecialRender.BlockType.PARALLEL && (blkNW == ColumnLayerData.SpecialRender.BlockType.PARALLEL || blkSW == ColumnLayerData.SpecialRender.BlockType.PARALLEL)) {
                    upgrade(self, NW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                    upgrade(self, SW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                }
                if (blkS == ColumnLayerData.SpecialRender.BlockType.PARALLEL && (blkSE == ColumnLayerData.SpecialRender.BlockType.PARALLEL || blkSW == ColumnLayerData.SpecialRender.BlockType.PARALLEL)) {
                    upgrade(self, SW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                    upgrade(self, SE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                }
            }

            if (blkN == ColumnLayerData.SpecialRender.BlockType.PARALLEL && blkW == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                && (getLenientConnect() || blkNW == ColumnLayerData.SpecialRender.BlockType.PARALLEL)) {
                upgrade(self, SE, ColumnLayerData.SpecialRender.QuadrantType.LARGE_RADIUS);
                upgrade(self, NE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                upgrade(self, SW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                upgrade(self, NW, ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE);
            }
            if (blkS == ColumnLayerData.SpecialRender.BlockType.PARALLEL && blkW == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                && (getLenientConnect() || blkSW == ColumnLayerData.SpecialRender.BlockType.PARALLEL)) {
                upgrade(self, NE, ColumnLayerData.SpecialRender.QuadrantType.LARGE_RADIUS);
                upgrade(self, SE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                upgrade(self, NW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                upgrade(self, SW, ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE);
            }
            if (blkS == ColumnLayerData.SpecialRender.BlockType.PARALLEL && blkE == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                && (getLenientConnect() || blkSE == ColumnLayerData.SpecialRender.BlockType.PARALLEL)) {
                upgrade(self, NW, ColumnLayerData.SpecialRender.QuadrantType.LARGE_RADIUS);
                upgrade(self, NE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                upgrade(self, SW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                upgrade(self, SE, ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE);
            }
            if (blkN == ColumnLayerData.SpecialRender.BlockType.PARALLEL && blkE == ColumnLayerData.SpecialRender.BlockType.PARALLEL
                && (getLenientConnect() || blkNE == ColumnLayerData.SpecialRender.BlockType.PARALLEL)) {
                upgrade(self, SW, ColumnLayerData.SpecialRender.QuadrantType.LARGE_RADIUS);
                upgrade(self, SE, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                upgrade(self, NW, ColumnLayerData.SpecialRender.QuadrantType.SQUARE);
                upgrade(self, NE, ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE);
            }
            return self;
        }

        public ColumnLayerData.SpecialRender.BlockType blockType(
            AbstractBlockRenderingHandler.BlockContext ctx,
            Geometry.Rotation rotation,
            EnumFacing.Axis axis,
            Geometry.Int3 offset
        ) {
            Geometry.Int3 offsetRot = offset.rotate(rotation);
            IBlockState state = ctx.blockState(offsetRot);
            if (!getBlockPredicate().test(state)) {
                return state.isOpaqueCube() ? ColumnLayerData.SpecialRender.BlockType.SOLID : ColumnLayerData.SpecialRender.BlockType.NONSOLID;
            }
            RenderData.ColumnTextureInfo info = getRegistry().get(state, ctx.world, Geometry.plus(ctx.pos, offsetRot));
            EnumFacing.Axis found = info != null ? info.getAxis() : null;
            if (found == null) found = EnumFacing.Axis.Y;
            return found == axis ? ColumnLayerData.SpecialRender.BlockType.PARALLEL : ColumnLayerData.SpecialRender.BlockType.PERPENDICULAR;
        }
    }
}
