package mods.betterfoliage.render.pipeline;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import mods.betterfoliage.chunk.BlockContext;
import mods.betterfoliage.model.HalfBaked.HalfBakedQuad;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.BlockModelRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.client.model.data.IModelData;

import java.util.Random;

public class RenderCtxVanilla extends RenderCtxBase {

    public final BlockModelRenderer renderer;
    public final IVertexBuilder buffer;
    public final int combinedOverlay;
    public final long randomSeed;
    public final boolean useAO;

    public RenderCtxVanilla(
            BlockModelRenderer renderer,
            BlockContext.BlockCtx blockCtx,
            IVertexBuilder buffer,
            int combinedOverlay,
            MatrixStack matrixStack,
            boolean checkSides,
            Random random,
            long randomSeed,
            IModelData modelData,
            boolean useAO) {
        super(blockCtx, matrixStack, checkSides, random, modelData);
        this.renderer = renderer;
        this.buffer = buffer;
        this.combinedOverlay = combinedOverlay;
        this.randomSeed = randomSeed;
        this.useAO = useAO;
    }

    @Override
    public IVertexBuilder getBuffer() {
        return buffer;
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
                lightingData.packedLight,
                combinedOverlay,
                true);
    }

    public static boolean render(
            BlockModelRenderer renderer,
            IBlockDisplayReader world,
            SpecialRenderModel model,
            BlockState state,
            BlockPos pos,
            MatrixStack matrixStack,
            IVertexBuilder buffer,
            boolean checkSides,
            Random random,
            long seed,
            int combinedOverlay,
            IModelData modelData,
            boolean smooth) {
        BlockContext.BasicBlockCtx blockCtx = new BlockContext.BasicBlockCtx(world, pos);
        RenderCtxVanilla ctx = new RenderCtxVanilla(
                renderer, blockCtx, buffer, combinedOverlay, matrixStack, checkSides, random, seed, modelData, smooth);
        model.renderLayer(ctx, specialRenderData.get(), MinecraftForgeClient.getRenderLayer());
        return ctx.hasRendered;
    }
}