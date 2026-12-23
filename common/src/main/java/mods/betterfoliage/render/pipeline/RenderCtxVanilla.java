package mods.betterfoliage.render.pipeline;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mods.betterfoliage.chunk.BlockContext;
import mods.betterfoliage.model.HalfBaked.HalfBakedQuad;
import mods.betterfoliage.model.Quads;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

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
        // Baked quads carry no vertex colour, so apply the quad's own colour (the same on all corners) here
        Quads.Color color = quad.raw.verts[0].color;
        buffer.putBulkData(
                matrixStack.last(),
                quad.baked,
                lightingData.colorMultiplier,
                lightingData.tint[0] * color.red / 255.0f,
                lightingData.tint[1] * color.green / 255.0f,
                lightingData.tint[2] * color.blue / 255.0f,
                1.0f,
                lightingData.packedLight,
                combinedOverlay);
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
            ChunkSectionLayer layer) {
        BlockContext.BasicBlockCtx blockCtx = new BlockContext.BasicBlockCtx(world, pos);
        RenderCtxVanilla ctx = new RenderCtxVanilla(
                renderer, blockCtx, buffer, combinedOverlay, matrixStack, checkSides, random, seed, smooth);
        model.renderLayer(ctx, specialRenderData.get(), layer);
        return ctx.hasRendered;
    }
}
