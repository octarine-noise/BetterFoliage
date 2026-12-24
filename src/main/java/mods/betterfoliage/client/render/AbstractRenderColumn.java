package mods.betterfoliage.client.render;

import mods.betterfoliage.client.Hooks;
import mods.betterfoliage.client.integration.ShadersModIntegration;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Geometry;
import mods.octarinecore.client.render.Model;
import mods.octarinecore.client.render.ModelRenderer;
import mods.octarinecore.client.render.RenderBlocks;
import net.minecraft.block.Block;

import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

import static mods.betterfoliage.client.render.ModelColumn.bottomExtension;
import static mods.betterfoliage.client.render.ModelColumn.columnLid;
import static mods.betterfoliage.client.render.ModelColumn.columnLidSquare;
import static mods.betterfoliage.client.render.ModelColumn.columnSide;
import static mods.betterfoliage.client.render.ModelColumn.columnSideSquare;
import static mods.betterfoliage.client.render.ModelColumn.topExtension;
import static mods.betterfoliage.client.render.Utils.mix;
import static mods.betterfoliage.client.render.Utils.rotationFromUp;
import static mods.octarinecore.Utils.pair;
import static mods.octarinecore.client.render.AbstractBlockRenderingHandler.blockContext;
import static mods.octarinecore.client.render.AbstractBlockRenderingHandler.modelRenderer;
import static mods.octarinecore.client.render.Geometry.face;
import static mods.octarinecore.client.render.Geometry.rot;
import static mods.octarinecore.client.render.ModelRenderer.noPost;
import static net.minecraftforge.common.util.ForgeDirection.DOWN;
import static net.minecraftforge.common.util.ForgeDirection.EAST;
import static net.minecraftforge.common.util.ForgeDirection.SOUTH;
import static net.minecraftforge.common.util.ForgeDirection.UP;

public abstract class AbstractRenderColumn extends AbstractBlockRenderingHandler {

    /** Index of SOUTH-EAST quadrant. */
    public static final int SE = 0;
    /** Index of NORTH-EAST quadrant. */
    public static final int NE = 1;
    /** Index of NORTH-WEST quadrant. */
    public static final int NW = 2;
    /** Index of SOUTH-WEST quadrant. */
    public static final int SW = 3;

    public enum BlockType { SOLID, NONSOLID, PARALLEL, PERPENDICULAR }
    public enum QuadrantType { SMALL_RADIUS, LARGE_RADIUS, SQUARE, INVISIBLE }

    /** The rotations necessary to bring the models in position for the 4 quadrants */
    public final Geometry.Rotation[] quadrantRotations = new Geometry.Rotation[4];

    public AbstractRenderColumn(String modId) {
        super(modId);
        for (int it = 0; it < 4; it++) {
            quadrantRotations[it] = Geometry.Rotation.rot90[UP.ordinal()].times(it);
        }
        initModels();
    }

    // ============================
    // Configuration
    // ============================
    public abstract double radiusSmall();
    public abstract double radiusLarge();
    public abstract Predicate<Block> surroundPredicate();
    public abstract boolean connectPerpendicular();
    public abstract boolean connectSolids();
    public abstract boolean lenientConnect();

    // ============================
    // Models
    // ============================
    public mods.octarinecore.client.resource.ResourceHandler.ModelHolder sideSquare;
    public mods.octarinecore.client.resource.ResourceHandler.ModelHolder sideRoundSmall;
    public mods.octarinecore.client.resource.ResourceHandler.ModelHolder sideRoundLarge;

    public mods.octarinecore.client.resource.ResourceHandler.ModelHolder extendTopSquare;
    public mods.octarinecore.client.resource.ResourceHandler.ModelHolder extendTopRoundSmall;
    public mods.octarinecore.client.resource.ResourceHandler.ModelHolder extendTopRoundLarge;

    public mods.octarinecore.client.resource.ResourceHandler.ModelHolder extendBottomSquare;
    public mods.octarinecore.client.resource.ResourceHandler.ModelHolder extendBottomRoundSmall;
    public mods.octarinecore.client.resource.ResourceHandler.ModelHolder extendBottomRoundLarge;

    public mods.octarinecore.client.resource.ResourceHandler.ModelHolder topSquare;
    public mods.octarinecore.client.resource.ResourceHandler.ModelHolder topRoundSmall;
    public mods.octarinecore.client.resource.ResourceHandler.ModelHolder topRoundLarge;

    public mods.octarinecore.client.resource.ResourceHandler.ModelHolder bottomSquare;
    public mods.octarinecore.client.resource.ResourceHandler.ModelHolder bottomRoundSmall;
    public mods.octarinecore.client.resource.ResourceHandler.ModelHolder bottomRoundLarge;

    public mods.octarinecore.client.resource.ResourceHandler.ModelHolder transitionTop;
    public mods.octarinecore.client.resource.ResourceHandler.ModelHolder transitionBottom;

    protected void initModels() {
        sideSquare = model(m -> columnSideSquare(m, -0.5, 0.5));
        sideRoundSmall = model(m -> columnSide(m, radiusSmall(), -0.5, 0.5));
        sideRoundLarge = model(m -> columnSide(m, radiusLarge(), -0.5, 0.5));

        extendTopSquare = model(m -> columnSideSquare(m, 0.5, 0.5 + radiusLarge(), topExtension(radiusLarge())));
        extendTopRoundSmall = model(m -> columnSide(m, radiusSmall(), 0.5, 0.5 + radiusLarge(), topExtension(radiusLarge())));
        extendTopRoundLarge = model(m -> columnSide(m, radiusLarge(), 0.5, 0.5 + radiusLarge(), topExtension(radiusLarge())));

        extendBottomSquare = model(m -> columnSideSquare(m, -0.5 - radiusLarge(), -0.5, bottomExtension(radiusLarge())));
        extendBottomRoundSmall = model(m -> columnSide(m, radiusSmall(), -0.5 - radiusLarge(), -0.5, bottomExtension(radiusLarge())));
        extendBottomRoundLarge = model(m -> columnSide(m, radiusLarge(), -0.5 - radiusLarge(), -0.5, bottomExtension(radiusLarge())));

        topSquare = model(m -> columnLidSquare(m));
        topRoundSmall = model(m -> columnLid(m, radiusSmall()));
        topRoundLarge = model(m -> columnLid(m, radiusLarge()));

        bottomSquare = model(m -> columnLidSquare(m, q -> q.rotate(rot(EAST).times(2).plus(rot(UP)))));
        bottomRoundSmall = model(m -> columnLid(m, radiusSmall(), q -> q.rotate(rot(EAST).times(2).plus(rot(UP)))));
        bottomRoundLarge = model(m -> columnLid(m, radiusLarge(), q -> q.rotate(rot(EAST).times(2).plus(rot(UP)))));

        transitionTop = model(m -> mix(m, sideRoundLarge.model, sideRoundSmall.model, it -> it > 1));
        transitionBottom = model(m -> mix(m, sideRoundSmall.model, sideRoundLarge.model, it -> it > 1));
    }

    public Model extendTop(QuadrantType type) {
        switch (type) {
            case SMALL_RADIUS: return extendTopRoundSmall.model;
            case LARGE_RADIUS: return extendTopRoundLarge.model;
            case SQUARE: return extendTopSquare.model;
            case INVISIBLE: return extendTopSquare.model;
            default: return null;
        }
    }

    public Model extendBottom(QuadrantType type) {
        switch (type) {
            case SMALL_RADIUS: return extendBottomRoundSmall.model;
            case LARGE_RADIUS: return extendBottomRoundLarge.model;
            case SQUARE: return extendBottomSquare.model;
            case INVISIBLE: return extendBottomSquare.model;
            default: return null;
        }
    }

    public Model flatTop(QuadrantType type) {
        switch (type) {
            case SMALL_RADIUS: return topRoundSmall.model;
            case LARGE_RADIUS: return topRoundLarge.model;
            case SQUARE: return topSquare.model;
            case INVISIBLE: return topSquare.model;
            default: return null;
        }
    }

    public Model flatBottom(QuadrantType type) {
        switch (type) {
            case SMALL_RADIUS: return bottomRoundSmall.model;
            case LARGE_RADIUS: return bottomRoundLarge.model;
            case SQUARE: return bottomSquare.model;
            case INVISIBLE: return bottomSquare.model;
            default: return null;
        }
    }

    public final ModelRenderer.QuadIconResolver sideTexture = (ctx, qi, q) -> (qi & 1) == 0 ? ctx.icon(SOUTH) : ctx.icon(EAST);
    public final ModelRenderer.QuadIconResolver upTexture = (ctx, qi, q) -> ctx.icon(UP);
    public final ModelRenderer.QuadIconResolver downTexture = (ctx, qi, q) -> ctx.icon(DOWN);

    public boolean continuous(QuadrantType q1, QuadrantType q2) {
        return q1 == q2 || ((q1 == QuadrantType.SQUARE || q1 == QuadrantType.INVISIBLE) && (q2 == QuadrantType.SQUARE || q2 == QuadrantType.INVISIBLE));
    }

    public BiFunction<Block, Integer, Geometry.Axis> axisFunc;
    public BiPredicate<Block, Integer> blockPredicate;

    @Override
    public boolean render(AbstractBlockRenderingHandler.BlockContext ctx, net.minecraft.client.renderer.RenderBlocks parent) {
        if (Hooks.currentWorldRenderPass() == 1) {
            ColumnFluid.render(ctx, 1);
            return true;
        }

        if (ctx.isSurroundedBy(surroundPredicate())) return false;

        net.minecraft.world.IBlockAccess captureWorld = Hooks.openRoundLogCapture(ctx.world, ctx.x, ctx.y, ctx.z);
        renderBlocks().blockAccess = captureWorld;
        boolean captured;
        try {
            captured = renderWorldBlockBase(parent, RenderBlocks.neverRender);
        } finally {
            renderBlocks().blockAccess = ctx.world;
        }
        if (captured) return true;

        Geometry.Axis logAxis = blockAxis(ctx);
        Geometry.Rotation baseRotation = rotationFromUp[face(pair(logAxis, Geometry.Dir.P)).ordinal()];

        BlockType upType = blockType(ctx, baseRotation, logAxis, new Geometry.Int3(0, 1, 0));
        BlockType downType = blockType(ctx, baseRotation, logAxis, new Geometry.Int3(0, -1, 0));

        QuadrantType[] quadrants = filledQuadrants();
        checkNeighbors(quadrants, ctx, baseRotation, logAxis, 0);
        QuadrantType[] quadrantsTop = filledQuadrants();
        if (upType == BlockType.PARALLEL) checkNeighbors(quadrantsTop, ctx, baseRotation, logAxis, 1);
        QuadrantType[] quadrantsBottom = filledQuadrants();
        if (downType == BlockType.PARALLEL) checkNeighbors(quadrantsBottom, ctx, baseRotation, logAxis, -1);

        ShadersModIntegration.renderAs(ctx.block(), () -> {
            for (int idx = 0; idx < quadrantRotations.length; idx++) {
                Geometry.Rotation quadrantRotation = quadrantRotations[idx];
                Geometry.Rotation rotation = baseRotation.plus(quadrantRotation);

                if (quadrants[idx] == QuadrantType.LARGE_RADIUS &&
                    upType == BlockType.PARALLEL && quadrantsTop[idx] != QuadrantType.LARGE_RADIUS &&
                    downType == BlockType.PARALLEL && quadrantsBottom[idx] != QuadrantType.LARGE_RADIUS) {
                    quadrants[idx] = QuadrantType.SMALL_RADIUS;
                }

                Model sideModel = null;
                switch (quadrants[idx]) {
                    case SMALL_RADIUS:
                        sideModel = sideRoundSmall.model;
                        break;
                    case LARGE_RADIUS:
                        if (upType == BlockType.PARALLEL && quadrantsTop[idx] == QuadrantType.SMALL_RADIUS) {
                            sideModel = transitionTop.model;
                        } else if (downType == BlockType.PARALLEL && quadrantsBottom[idx] == QuadrantType.SMALL_RADIUS) {
                            sideModel = transitionBottom.model;
                        } else {
                            sideModel = sideRoundLarge.model;
                        }
                        break;
                    case SQUARE:
                        sideModel = sideSquare.model;
                        break;
                    default:
                        sideModel = null;
                        break;
                }

                if (sideModel != null) {
                    modelRenderer().render(
                        sideModel,
                        rotation,
                        blockContext().blockCenter(),
                        sideTexture,
                        q -> 0,
                        noPost
                    );
                }

                Model upModel = null;
                Model downModel = null;
                ModelRenderer.QuadIconResolver upIcon = upTexture;
                ModelRenderer.QuadIconResolver downIcon = downTexture;
                boolean shouldRotateUp = true;
                boolean shouldRotateDown = true;

                switch (upType) {
                    case NONSOLID:
                        upModel = flatTop(quadrants[idx]);
                        break;
                    case PERPENDICULAR:
                        if (!connectPerpendicular()) {
                            upModel = flatTop(quadrants[idx]);
                        } else {
                            upIcon = sideTexture;
                            upModel = extendTop(quadrants[idx]);
                            shouldRotateUp = false;
                        }
                        break;
                    case PARALLEL:
                        if (!continuous(quadrants[idx], quadrantsTop[idx])) {
                            if (quadrants[idx] == QuadrantType.SQUARE || quadrants[idx] == QuadrantType.INVISIBLE) {
                                upModel = topSquare.model;
                            }
                        }
                        break;
                    default:
                        break;
                }
                switch (downType) {
                    case NONSOLID:
                        downModel = flatBottom(quadrants[idx]);
                        break;
                    case PERPENDICULAR:
                        if (!connectPerpendicular()) {
                            downModel = flatBottom(quadrants[idx]);
                        } else {
                            downIcon = sideTexture;
                            downModel = extendBottom(quadrants[idx]);
                            shouldRotateDown = false;
                        }
                        break;
                    case PARALLEL:
                        if (!continuous(quadrants[idx], quadrantsBottom[idx]) &&
                            (quadrants[idx] == QuadrantType.SQUARE || quadrants[idx] == QuadrantType.INVISIBLE)) {
                            downModel = bottomSquare.model;
                        }
                        break;
                    default:
                        break;
                }

                final boolean rotateUp = shouldRotateUp;
                final boolean rotateDown = shouldRotateDown;
                final int quadIdx = idx;
                if (upModel != null) {
                    modelRenderer().render(
                        upModel,
                        rotation,
                        blockContext().blockCenter(),
                        upIcon,
                        q -> rotateUp ? quadIdx : 0,
                        noPost
                    );
                }
                if (downModel != null) {
                    modelRenderer().render(
                        downModel,
                        rotation,
                        blockContext().blockCenter(),
                        downIcon,
                        q -> rotateDown ? 3 - quadIdx : 0,
                        noPost
                    );
                }
            }
        });

        ColumnFluid.render(ctx, 0);
        return true;
    }

    protected QuadrantType[] filledQuadrants() {
        QuadrantType[] result = new QuadrantType[4];
        for (int i = 0; i < 4; i++) result[i] = QuadrantType.SMALL_RADIUS;
        return result;
    }

    /** Sets the type of the given quadrant only if the new value is "stronger" (larger ordinal). */
    public void upgrade(QuadrantType[] self, int idx, QuadrantType value) {
        if (self[idx].ordinal() < value.ordinal()) self[idx] = value;
    }

    /** Fill the array of [QuadrantType]s based on the blocks to the sides of this one. */
    public QuadrantType[] checkNeighbors(QuadrantType[] self, AbstractBlockRenderingHandler.BlockContext ctx, Geometry.Rotation rotation, Geometry.Axis logAxis, int yOff) {
        BlockType blkS = blockType(ctx, rotation, logAxis, new Geometry.Int3(0, yOff, 1));
        BlockType blkE = blockType(ctx, rotation, logAxis, new Geometry.Int3(1, yOff, 0));
        BlockType blkN = blockType(ctx, rotation, logAxis, new Geometry.Int3(0, yOff, -1));
        BlockType blkW = blockType(ctx, rotation, logAxis, new Geometry.Int3(-1, yOff, 0));

        if (connectSolids()) {
            if (blkS == BlockType.SOLID) {
                upgrade(self, SW, QuadrantType.SQUARE); upgrade(self, SE, QuadrantType.SQUARE);
            }
            if (blkE == BlockType.SOLID) {
                upgrade(self, SE, QuadrantType.SQUARE); upgrade(self, NE, QuadrantType.SQUARE);
            }
            if (blkN == BlockType.SOLID) {
                upgrade(self, NE, QuadrantType.SQUARE); upgrade(self, NW, QuadrantType.SQUARE);
            }
            if (blkW == BlockType.SOLID) {
                upgrade(self, NW, QuadrantType.SQUARE); upgrade(self, SW, QuadrantType.SQUARE);
            }
            if (blkS == BlockType.SOLID && blkE == BlockType.SOLID) upgrade(self, SE, QuadrantType.INVISIBLE);
            if (blkN == BlockType.SOLID && blkE == BlockType.SOLID) upgrade(self, NE, QuadrantType.INVISIBLE);
            if (blkN == BlockType.SOLID && blkW == BlockType.SOLID) upgrade(self, NW, QuadrantType.INVISIBLE);
            if (blkS == BlockType.SOLID && blkW == BlockType.SOLID) upgrade(self, SW, QuadrantType.INVISIBLE);
        }
        BlockType blkSE = blockType(ctx, rotation, logAxis, new Geometry.Int3(1, yOff, 1));
        BlockType blkNE = blockType(ctx, rotation, logAxis, new Geometry.Int3(1, yOff, -1));
        BlockType blkNW = blockType(ctx, rotation, logAxis, new Geometry.Int3(-1, yOff, -1));
        BlockType blkSW = blockType(ctx, rotation, logAxis, new Geometry.Int3(-1, yOff, 1));

        if (lenientConnect()) {
            if (blkE == BlockType.PARALLEL && (blkSE == BlockType.PARALLEL || blkNE == BlockType.PARALLEL)) {
                upgrade(self, SE, QuadrantType.SQUARE); upgrade(self, NE, QuadrantType.SQUARE);
            }
            if (blkN == BlockType.PARALLEL && (blkNE == BlockType.PARALLEL || blkNW == BlockType.PARALLEL)) {
                upgrade(self, NE, QuadrantType.SQUARE); upgrade(self, NW, QuadrantType.SQUARE);
            }
            if (blkW == BlockType.PARALLEL && (blkNW == BlockType.PARALLEL || blkSW == BlockType.PARALLEL)) {
                upgrade(self, NW, QuadrantType.SQUARE); upgrade(self, SW, QuadrantType.SQUARE);
            }
            if (blkS == BlockType.PARALLEL && (blkSE == BlockType.PARALLEL || blkSW == BlockType.PARALLEL)) {
                upgrade(self, SW, QuadrantType.SQUARE); upgrade(self, SE, QuadrantType.SQUARE);
            }
        }

        if (blkN == BlockType.PARALLEL && blkW == BlockType.PARALLEL && (lenientConnect() || blkNW == BlockType.PARALLEL)) {
            upgrade(self, SE, QuadrantType.LARGE_RADIUS); upgrade(self, NE, QuadrantType.SQUARE); upgrade(self, SW, QuadrantType.SQUARE); upgrade(self, NW, QuadrantType.INVISIBLE);
        }
        if (blkS == BlockType.PARALLEL && blkW == BlockType.PARALLEL && (lenientConnect() || blkSW == BlockType.PARALLEL)) {
            upgrade(self, NE, QuadrantType.LARGE_RADIUS); upgrade(self, SE, QuadrantType.SQUARE); upgrade(self, NW, QuadrantType.SQUARE); upgrade(self, SW, QuadrantType.INVISIBLE);
        }
        if (blkS == BlockType.PARALLEL && blkE == BlockType.PARALLEL && (lenientConnect() || blkSE == BlockType.PARALLEL)) {
            upgrade(self, NW, QuadrantType.LARGE_RADIUS); upgrade(self, NE, QuadrantType.SQUARE); upgrade(self, SW, QuadrantType.SQUARE); upgrade(self, SE, QuadrantType.INVISIBLE);
        }
        if (blkN == BlockType.PARALLEL && blkE == BlockType.PARALLEL && (lenientConnect() || blkNE == BlockType.PARALLEL)) {
            upgrade(self, SW, QuadrantType.LARGE_RADIUS); upgrade(self, SE, QuadrantType.SQUARE); upgrade(self, NW, QuadrantType.SQUARE); upgrade(self, NE, QuadrantType.INVISIBLE);
        }
        return self;
    }

    /** Get the axis of the block */
    public Geometry.Axis blockAxis(AbstractBlockRenderingHandler.BlockContext ctx) {
        return axisFunc.apply(ctx.block(Geometry.Int3.zero), ctx.meta(Geometry.Int3.zero));
    }

    /**
     * Get the type of the block at the given offset in a rotated reference frame.
     */
    public BlockType blockType(AbstractBlockRenderingHandler.BlockContext ctx, Geometry.Rotation rotation, Geometry.Axis axis, Geometry.Int3 offset) {
        Geometry.Int3 offsetRot = offset.rotate(rotation);
        Block logBlock = ctx.block(offsetRot);
        int logMeta = ctx.meta(offsetRot);
        if (!blockPredicate.test(logBlock, logMeta)) {
            return logBlock.isOpaqueCube() ? BlockType.SOLID : BlockType.NONSOLID;
        } else {
            return axisFunc.apply(logBlock, logMeta) == axis ? BlockType.PARALLEL : BlockType.PERPENDICULAR;
        }
    }
}
