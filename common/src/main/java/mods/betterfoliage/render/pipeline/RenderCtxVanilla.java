package mods.betterfoliage.render.pipeline;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mods.betterfoliage.chunk.BlockContext;
import mods.betterfoliage.model.HalfBaked.HalfBakedQuad;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;

import net.minecraft.util.RandomSource;

public class RenderCtxVanilla extends RenderCtxBase {

    public final ModelBlockRenderer renderer;
    public final VertexConsumer buffer;
    public final int combinedOverlay;
    public final long randomSeed;
    public final boolean useAO;

    public RenderCtxVanilla(
            ModelBlockRenderer renderer,
            BlockContext.BlockCtx blockCtx,
            VertexConsumer buffer,
            int combinedOverlay,
            PoseStack matrixStack,
            boolean checkSides,
            RandomSource random,
            long randomSeed,
            boolean useAO) {
        super(blockCtx, matrixStack, checkSides, random);
        this.renderer = renderer;
        this.buffer = buffer;
        this.combinedOverlay = combinedOverlay;
        this.randomSeed = randomSeed;
        this.useAO = useAO;
    }

    @Override
    public void renderQuad(HalfBakedQuad quad) {
        vertexLighter.updateLightmapAndColor(quad, lightingData);
        buffer.putBulkData(
                matrixStack.last(),
                quad.baked,
                lightingData.colorMultiplier,
                lightingData.tint[0],
                lightingData.tint[1],
                lightingData.tint[2],
                1.0f,
                lightingData.packedLight,
                combinedOverlay,
                true);
    }

    public static boolean render(
            ModelBlockRenderer renderer,
            BlockAndTintGetter world,
            SpecialRenderModel model,
            BlockState state,
            BlockPos pos,
            PoseStack matrixStack,
            VertexConsumer buffer,
            boolean checkSides,
            RandomSource random,
            long seed,
            int combinedOverlay,
            boolean smooth,
            RenderType layer) {
        BlockContext.BasicBlockCtx blockCtx = new BlockContext.BasicBlockCtx(world, pos);
        RenderCtxVanilla ctx = new RenderCtxVanilla(
                renderer, blockCtx, buffer, combinedOverlay, matrixStack, checkSides, random, seed, smooth);
        model.renderLayer(ctx, specialRenderData.get(), layer);
        return ctx.hasRendered;
    }
}