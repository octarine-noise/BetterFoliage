package mods.betterfoliage.render.column;

import mods.betterfoliage.chunk.BlockContext;
import mods.betterfoliage.model.HalfBaked.HalfBakedQuad;
import mods.betterfoliage.model.HalfBaked.HalfBakedSpecialWrapper;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.render.lighting.VanillaVertexLighter;
import mods.betterfoliage.render.pipeline.Layers;
import mods.betterfoliage.render.pipeline.RenderCtxBase;
import mods.betterfoliage.render.pipeline.RenderCtxVanilla;
import mods.betterfoliage.util.Geometry.Rotation;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

import java.util.List;

public final class ColumnModel {

    private ColumnModel() {}

    public abstract static class ColumnModelBase extends HalfBakedSpecialWrapper {

        public ColumnModelBase(SpecialRenderModel wrapped) {
            super(wrapped);
        }

        public abstract boolean getEnabled();
        public abstract ColumnOverlayLayer.ColumnRenderLayer getOverlayLayer();
        public abstract boolean getConnectPerpendicular();
        public abstract ColumnMeshSet getMeshSet(Direction.Axis axis, int quadrant);

        @Override
        public Object prepare(BlockContext.BlockCtx ctx, RandomSource random) {
            ColumnFluid fluid = getEnabled() ? ColumnFluid.around(ctx) : null;
            return fluid != null ? fluid : super.prepare(ctx, random);
        }

        @Override
        public void renderLayer(RenderCtxBase ctx, Object data, ChunkSectionLayer layer) {
            if (data instanceof ColumnFluid fluid && ctx instanceof RenderCtxVanilla vanilla) {
                fluid.render(vanilla, layer);
            }
            // the other layers are only used for the fluid
            if (!Layers.isOriginalLayer(ctx.getState(), layer)) {
                return;
            }
            if (!getEnabled()) {
                super.renderLayer(ctx, data, layer);
                return;
            }

            ColumnOverlayLayer.ColumnLayerData roundLog = getOverlayLayer().calculate(ctx);
            if (roundLog == ColumnOverlayLayer.ColumnLayerData.SkipRender.INSTANCE) {
                return;
            }
            if (roundLog == ColumnOverlayLayer.ColumnLayerData.NormalRender.INSTANCE) {
                super.renderLayer(ctx, data, layer);
                return;
            }
            if (roundLog == ColumnOverlayLayer.ColumnLayerData.ResolveError.INSTANCE || roundLog == null) {
                super.renderLayer(ctx, data, layer);
                return;
            }

            ColumnOverlayLayer.ColumnLayerData.SpecialRender special =
                    (ColumnOverlayLayer.ColumnLayerData.SpecialRender) roundLog;
            if (special.column.getAxis() == null && !getOverlayLayer().getDefaultToY()) {
                super.renderLayer(ctx, data, layer);
                return;
            }

            ctx.vertexLighter = VanillaVertexLighter.ColumnLighting.INSTANCE;

            Direction.Axis axis = special.column.getAxis() != null ? special.column.getAxis() : Direction.Axis.Y;
            Rotation baseRotation = ColumnMeshSet.baseRotation(axis);
            Rotation[] quadrantRotations = ColumnMeshSet.quadrantRotations;
            for (int idx = 0; idx < quadrantRotations.length; idx++) {
                Rotation rotation = baseRotation.plus(quadrantRotations[idx]);
                ColumnMeshSet meshSet = getMeshSet(axis, idx);

                if (special.quadrants[idx] == ColumnOverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.LARGE_RADIUS
                        && special.upType == ColumnOverlayLayer.ColumnLayerData.SpecialRender.BlockType.PARALLEL
                        && special.quadrantsTop[idx]
                                != ColumnOverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.LARGE_RADIUS
                        && special.downType == ColumnOverlayLayer.ColumnLayerData.SpecialRender.BlockType.PARALLEL
                        && special.quadrantsBottom[idx]
                                != ColumnOverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.LARGE_RADIUS) {
                    special.quadrants[idx] =
                            ColumnOverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.SMALL_RADIUS;
                }

                List<HalfBakedQuad> sideMesh;
                switch (special.quadrants[idx]) {
                    case SMALL_RADIUS:
                        sideMesh = meshSet.sideRoundSmall[idx];
                        break;
                    case LARGE_RADIUS:
                        if (special.upType == ColumnOverlayLayer.ColumnLayerData.SpecialRender.BlockType.PARALLEL
                                && special.quadrantsTop[idx]
                                        == ColumnOverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.SMALL_RADIUS) {
                            sideMesh = meshSet.transitionTop[idx];
                        } else if (special.downType
                                        == ColumnOverlayLayer.ColumnLayerData.SpecialRender.BlockType.PARALLEL
                                && special.quadrantsBottom[idx]
                                        == ColumnOverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.SMALL_RADIUS) {
                            sideMesh = meshSet.transitionBottom[idx];
                        } else {
                            sideMesh = meshSet.sideRoundLarge[idx];
                        }
                        break;
                    case SQUARE:
                        sideMesh = meshSet.sideSquare[idx];
                        break;
                    default:
                        sideMesh = null;
                }

                List<HalfBakedQuad> upMesh;
                switch (special.upType) {
                    case NONSOLID:
                        upMesh = meshSet.flatTop(special.quadrants, idx);
                        break;
                    case PERPENDICULAR:
                        upMesh = getConnectPerpendicular()
                                ? meshSet.extendTop(special.quadrants, idx)
                                : meshSet.flatTop(special.quadrants, idx);
                        break;
                    case PARALLEL:
                        if (special.quadrants[idx].discontinuousWith(special.quadrantsTop[idx])
                                && (special.quadrants[idx]
                                                == ColumnOverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.SQUARE
                                        || special.quadrants[idx]
                                                == ColumnOverlayLayer.ColumnLayerData.SpecialRender
                                                        .QuadrantType.INVISIBLE)) {
                            upMesh = meshSet.flatTop(special.quadrants, idx);
                        } else {
                            upMesh = null;
                        }
                        break;
                    default:
                        upMesh = null;
                }

                List<HalfBakedQuad> downMesh;
                switch (special.downType) {
                    case NONSOLID:
                        downMesh = meshSet.flatBottom(special.quadrants, idx);
                        break;
                    case PERPENDICULAR:
                        downMesh = getConnectPerpendicular()
                                ? meshSet.extendBottom(special.quadrants, idx)
                                : meshSet.flatBottom(special.quadrants, idx);
                        break;
                    case PARALLEL:
                        if (special.quadrants[idx].discontinuousWith(special.quadrantsBottom[idx])
                                && (special.quadrants[idx]
                                                == ColumnOverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.SQUARE
                                        || special.quadrants[idx]
                                                == ColumnOverlayLayer.ColumnLayerData.SpecialRender
                                                        .QuadrantType.INVISIBLE)) {
                            downMesh = meshSet.flatBottom(special.quadrants, idx);
                        } else {
                            downMesh = null;
                        }
                        break;
                    default:
                        downMesh = null;
                }

                if (sideMesh != null) {
                    ctx.renderQuads(sideMesh);
                }
                if (upMesh != null) {
                    ctx.renderQuads(upMesh);
                }
                if (downMesh != null) {
                    ctx.renderQuads(downMesh);
                }
            }
        }
    }
}