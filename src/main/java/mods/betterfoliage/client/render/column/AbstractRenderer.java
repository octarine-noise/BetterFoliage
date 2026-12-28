package mods.betterfoliage.client.render.column;

import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.Hooks;
import mods.betterfoliage.client.chunk.Overlay;
import mods.betterfoliage.client.integration.ShadersModIntegration;
import mods.betterfoliage.client.render.ColumnFluid;
import mods.betterfoliage.client.render.ModelColumn;
import mods.betterfoliage.client.render.Utils;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Model;
import mods.octarinecore.client.render.ModelRenderer;
import mods.octarinecore.client.resource.ResourceHandler;
import mods.octarinecore.common.Geometry;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.function.Consumer;
import java.util.function.Predicate;

import static net.minecraft.util.EnumFacing.EAST;
import static net.minecraft.util.EnumFacing.UP;

@SideOnly(Side.CLIENT)
public abstract class AbstractRenderer extends AbstractBlockRenderingHandler {

    public final Geometry.Rotation[] quadrantRotations = new Geometry.Rotation[4];

    public AbstractRenderer(String modId) {
        super(modId);
        for (int i = 0; i < 4; i++) quadrantRotations[i] = Geometry.Rotation.rot90[UP.ordinal()].times(i);
    }

    public abstract OverlayLayer.ColumnRenderLayer getOverlayLayer();
    public abstract boolean getConnectPerpendicular();
    public abstract double getRadiusSmall();
    public abstract double getRadiusLarge();

    public final ResourceHandler.ModelHolder sideSquare = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            ModelColumn.columnSideSquare(model, -0.5, 0.5);
        }
    });
    public final ResourceHandler.ModelHolder sideRoundSmall = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            ModelColumn.columnSide(model, getRadiusSmall(), -0.5, 0.5);
        }
    });
    public final ResourceHandler.ModelHolder sideRoundLarge = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            ModelColumn.columnSide(model, getRadiusLarge(), -0.5, 0.5);
        }
    });

    public final ResourceHandler.ModelHolder extendTopSquare = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            ModelColumn.columnSideSquare(model, 0.5, 0.5 + getRadiusLarge(), ModelColumn.topExtension(getRadiusLarge()));
        }
    });
    public final ResourceHandler.ModelHolder extendTopRoundSmall = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            ModelColumn.columnSide(model, getRadiusSmall(), 0.5, 0.5 + getRadiusLarge(), ModelColumn.topExtension(getRadiusLarge()));
        }
    });
    public final ResourceHandler.ModelHolder extendTopRoundLarge = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            ModelColumn.columnSide(model, getRadiusLarge(), 0.5, 0.5 + getRadiusLarge(), ModelColumn.topExtension(getRadiusLarge()));
        }
    });

    public Model extendTop(OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType type) {
        switch (type) {
            case SMALL_RADIUS: return extendTopRoundSmall.model;
            case LARGE_RADIUS: return extendTopRoundLarge.model;
            case SQUARE:
            case INVISIBLE: return extendTopSquare.model;
            default: return null;
        }
    }

    public final ResourceHandler.ModelHolder extendBottomSquare = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            ModelColumn.columnSideSquare(model, -0.5 - getRadiusLarge(), -0.5, ModelColumn.bottomExtension(getRadiusLarge()));
        }
    });
    public final ResourceHandler.ModelHolder extendBottomRoundSmall = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            ModelColumn.columnSide(model, getRadiusSmall(), -0.5 - getRadiusLarge(), -0.5, ModelColumn.bottomExtension(getRadiusLarge()));
        }
    });
    public final ResourceHandler.ModelHolder extendBottomRoundLarge = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            ModelColumn.columnSide(model, getRadiusLarge(), -0.5 - getRadiusLarge(), -0.5, ModelColumn.bottomExtension(getRadiusLarge()));
        }
    });

    public Model extendBottom(OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType type) {
        switch (type) {
            case SMALL_RADIUS: return extendBottomRoundSmall.model;
            case LARGE_RADIUS: return extendBottomRoundLarge.model;
            case SQUARE:
            case INVISIBLE: return extendBottomSquare.model;
            default: return null;
        }
    }

    public final ResourceHandler.ModelHolder topSquare = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            ModelColumn.columnLidSquare(model);
        }
    });
    public final ResourceHandler.ModelHolder topRoundSmall = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            ModelColumn.columnLid(model, getRadiusSmall());
        }
    });
    public final ResourceHandler.ModelHolder topRoundLarge = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            ModelColumn.columnLid(model, getRadiusLarge());
        }
    });

    public Model flatTop(OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType type) {
        switch (type) {
            case SMALL_RADIUS: return topRoundSmall.model;
            case LARGE_RADIUS: return topRoundLarge.model;
            case SQUARE:
            case INVISIBLE: return topSquare.model;
            default: return null;
        }
    }

    public final ResourceHandler.ModelHolder bottomSquare = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            ModelColumn.columnLidSquare(model, new java.util.function.Function<Model.Quad, Model.Quad>() {
                @Override
                public Model.Quad apply(Model.Quad quad) {
                    return quad.rotate(Geometry.rot(EAST).times(2).plus(Geometry.rot(UP))).mirrorUV(true, true);
                }
            });
        }
    });
    public final ResourceHandler.ModelHolder bottomRoundSmall = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            ModelColumn.columnLid(model, getRadiusSmall(), new java.util.function.Function<Model.Quad, Model.Quad>() {
                @Override
                public Model.Quad apply(Model.Quad quad) {
                    return quad.rotate(Geometry.rot(EAST).times(2).plus(Geometry.rot(UP))).mirrorUV(true, true);
                }
            });
        }
    });
    public final ResourceHandler.ModelHolder bottomRoundLarge = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            ModelColumn.columnLid(model, getRadiusLarge(), new java.util.function.Function<Model.Quad, Model.Quad>() {
                @Override
                public Model.Quad apply(Model.Quad quad) {
                    return quad.rotate(Geometry.rot(EAST).times(2).plus(Geometry.rot(UP))).mirrorUV(true, true);
                }
            });
        }
    });

    public Model flatBottom(OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType type) {
        switch (type) {
            case SMALL_RADIUS: return bottomRoundSmall.model;
            case LARGE_RADIUS: return bottomRoundLarge.model;
            case SQUARE:
            case INVISIBLE: return bottomSquare.model;
            default: return null;
        }
    }

    public final ResourceHandler.ModelHolder transitionTop = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            Utils.mix(model, sideRoundLarge.model, sideRoundSmall.model, new Predicate<Integer>() {
                @Override
                public boolean test(Integer idx) {
                    return idx > 1;
                }
            });
        }
    });
    public final ResourceHandler.ModelHolder transitionBottom = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            Utils.mix(model, sideRoundSmall.model, sideRoundLarge.model, new Predicate<Integer>() {
                @Override
                public boolean test(Integer idx) {
                    return idx > 1;
                }
            });
        }
    });

    public boolean continuous(OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType q1, OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType q2) {
        return q1 == q2 || ((q1 == OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.SQUARE
            || q1 == OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE)
            && (q2 == OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.SQUARE
            || q2 == OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE));
    }

    @Override
    public boolean render(final BlockContext ctx, BlockRendererDispatcher dispatcher, final BufferBuilder renderer, BlockRenderLayer layer) {
        if (layer == BlockRenderLayer.TRANSLUCENT) {
            OverlayLayer.ColumnLayerData translucentLog = Overlay.ChunkOverlayManager.INSTANCE.get(getOverlayLayer(), ctx.world, ctx.pos);
            if (translucentLog instanceof OverlayLayer.ColumnLayerData.SpecialRender) {
                return ColumnFluid.render(ctx, renderer, layer);
            }
            return false;
        }

        OverlayLayer.ColumnLayerData roundLog = Overlay.ChunkOverlayManager.INSTANCE.get(getOverlayLayer(), ctx.world, ctx.pos);
        if (roundLog == OverlayLayer.ColumnLayerData.SkipRender) return true;
        if (roundLog == OverlayLayer.ColumnLayerData.NormalRender) return renderWorldBlockBase(ctx, dispatcher, renderer, null);
        if (roundLog == OverlayLayer.ColumnLayerData.ResolveError || roundLog == null) {
            Client.logRenderError(ctx.blockState(Geometry.Int3.zero), ctx.pos);
            return renderWorldBlockBase(ctx, dispatcher, renderer, null);
        }

        final OverlayLayer.ColumnLayerData.SpecialRender special = (OverlayLayer.ColumnLayerData.SpecialRender) roundLog;
        if (special.column.getAxis() == null && !getOverlayLayer().getDefaultToY()) {
            return renderWorldBlockBase(ctx, dispatcher, renderer, null);
        }

        net.minecraft.world.IBlockAccess originalWorld = ctx.world;
        ctx.world = Hooks.openRoundLogCapture(originalWorld, ctx.pos);
        try {
            return renderRoundLog(ctx, renderer, special);
        } finally {
            ctx.world = originalWorld;
        }
    }

    private boolean renderRoundLog(final BlockContext ctx, final BufferBuilder renderer, final OverlayLayer.ColumnLayerData.SpecialRender special) {
        modelRenderer().updateShading(Geometry.Int3.zero, ModelRenderer.allFaces);

        final Geometry.Rotation baseRotation = Utils.rotationFromUp[
            Geometry.face(special.column.getAxis() != null ? special.column.getAxis() : net.minecraft.util.EnumFacing.Axis.Y,
                net.minecraft.util.EnumFacing.AxisDirection.POSITIVE).ordinal()
        ];

        ShadersModIntegration.renderAs(ctx.blockState(Geometry.Int3.zero), EnumBlockRenderType.MODEL, renderer, new Runnable() {
            @Override
            public void run() {
                for (int idx = 0; idx < quadrantRotations.length; idx++) {
                    Geometry.Rotation quadrantRotation = quadrantRotations[idx];
                    Geometry.Rotation rotation = baseRotation.plus(quadrantRotation);

                    if (special.quadrants[idx] == OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.LARGE_RADIUS
                        && special.upType == OverlayLayer.ColumnLayerData.SpecialRender.BlockType.PARALLEL
                        && special.quadrantsTop[idx] != OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.LARGE_RADIUS
                        && special.downType == OverlayLayer.ColumnLayerData.SpecialRender.BlockType.PARALLEL
                        && special.quadrantsBottom[idx] != OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.LARGE_RADIUS) {
                        special.quadrants[idx] = OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.SMALL_RADIUS;
                    }

                    Model sideModel = null;
                    switch (special.quadrants[idx]) {
                        case SMALL_RADIUS:
                            sideModel = sideRoundSmall.model;
                            break;
                        case LARGE_RADIUS:
                            if (special.upType == OverlayLayer.ColumnLayerData.SpecialRender.BlockType.PARALLEL
                                && special.quadrantsTop[idx] == OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.SMALL_RADIUS) {
                                sideModel = transitionTop.model;
                            } else if (special.downType == OverlayLayer.ColumnLayerData.SpecialRender.BlockType.PARALLEL
                                && special.quadrantsBottom[idx] == OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.SMALL_RADIUS) {
                                sideModel = transitionBottom.model;
                            } else {
                                sideModel = sideRoundLarge.model;
                            }
                            break;
                        case SQUARE:
                            sideModel = sideSquare.model;
                            break;
                        default:
                            break;
                    }

                    if (sideModel != null) {
                        modelRenderer().render(renderer, sideModel, rotation, ctx.blockCenter(), false,
                            alwaysQuad(), special.column.getSide(), ModelRenderer.noPost);
                    }

                    Model upModel = null;
                    Model downModel = null;
                    ModelRenderer.QuadIconResolver upIcon = special.column.getTop();
                    ModelRenderer.QuadIconResolver downIcon = special.column.getBottom();
                    boolean isLidUp = true;
                    boolean isLidDown = true;

                    switch (special.upType) {
                        case NONSOLID:
                            upModel = flatTop(special.quadrants[idx]);
                            break;
                        case PERPENDICULAR:
                            if (!getConnectPerpendicular()) {
                                upModel = flatTop(special.quadrants[idx]);
                            } else {
                                upIcon = special.column.getSide();
                                upModel = extendTop(special.quadrants[idx]);
                                isLidUp = false;
                            }
                            break;
                        case PARALLEL:
                            if (!continuous(special.quadrants[idx], special.quadrantsTop[idx])) {
                                if (special.quadrants[idx] == OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.SQUARE
                                    || special.quadrants[idx] == OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE) {
                                    upModel = topSquare.model;
                                }
                            }
                            break;
                        default:
                            break;
                    }
                    switch (special.downType) {
                        case NONSOLID:
                            downModel = flatBottom(special.quadrants[idx]);
                            break;
                        case PERPENDICULAR:
                            if (!getConnectPerpendicular()) {
                                downModel = flatBottom(special.quadrants[idx]);
                            } else {
                                downIcon = special.column.getSide();
                                downModel = extendBottom(special.quadrants[idx]);
                                isLidDown = false;
                            }
                            break;
                        case PARALLEL:
                            if (!continuous(special.quadrants[idx], special.quadrantsBottom[idx])
                                && (special.quadrants[idx] == OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.SQUARE
                                || special.quadrants[idx] == OverlayLayer.ColumnLayerData.SpecialRender.QuadrantType.INVISIBLE)) {
                                downModel = bottomSquare.model;
                            }
                            break;
                        default:
                            break;
                    }

                    final boolean lidUp = isLidUp;
                    final boolean lidDown = isLidDown;
                    final int quadIdx = idx;
                    if (upModel != null) {
                        modelRenderer().render(renderer, upModel, rotation, ctx.blockCenter(), false, alwaysQuad(), upIcon,
                            new ModelRenderer.PostProcessLambda() {
                                @Override
                                public void apply(ModelRenderer.RenderVertex vertex, ModelRenderer.ShadingContext shading, int qi, Model.Quad quad, int vertIdx, Model.Vertex vert) {
                                    if (lidUp) {
                                        vertex.rotateUV(quadIdx + (special.column.getAxis() == net.minecraft.util.EnumFacing.Axis.X ? 1 : 0));
                                    }
                                }
                            });
                    }
                    if (downModel != null) {
                        modelRenderer().render(renderer, downModel, rotation, ctx.blockCenter(), false, alwaysQuad(), downIcon,
                            new ModelRenderer.PostProcessLambda() {
                                @Override
                                public void apply(ModelRenderer.RenderVertex vertex, ModelRenderer.ShadingContext shading, int qi, Model.Quad quad, int vertIdx, Model.Vertex vert) {
                                    if (lidDown) {
                                        vertex.rotateUV((special.column.getAxis() == net.minecraft.util.EnumFacing.Axis.X ? 0 : 3) - quadIdx);
                                    }
                                }
                            });
                    }
                }
            }
        });
        ColumnFluid.render(ctx, renderer, BlockRenderLayer.SOLID);
        return true;
    }

    public static java.util.function.BiPredicate<Integer, Model.Quad> alwaysQuad() {
        return new java.util.function.BiPredicate<Integer, Model.Quad>() {
            @Override
            public boolean test(Integer idx, Model.Quad quad) {
                return true;
            }
        };
    }
}
