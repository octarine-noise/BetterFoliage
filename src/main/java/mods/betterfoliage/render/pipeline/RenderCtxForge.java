package mods.betterfoliage.render.pipeline;

import com.mojang.blaze3d.vertex.IVertexBuilder;
import com.mojang.blaze3d.matrix.MatrixStack;
import mods.betterfoliage.chunk.BlockContext;
import mods.betterfoliage.model.HalfBaked.HalfBakedQuad;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.render.lighting.ForgeVertexLighter;
import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.client.model.data.IModelData;
import net.minecraftforge.client.model.pipeline.VertexLighterFlat;

import java.util.Random;

public class RenderCtxForge extends RenderCtxBase implements ForgeVertexLighter {

    public final VertexLighterFlat lighter;
    public final IVertexBuilder buffer;
    public int vIdx = 0;

    public RenderCtxForge(
            BlockContext.BlockCtx blockCtx,
            VertexLighterFlat lighter,
            MatrixStack matrixStack,
            boolean checkSides,
            Random random,
            IModelData modelData,
            IVertexBuilder buffer) {
        super(blockCtx, matrixStack, checkSides, random, modelData);
        this.lighter = lighter;
        this.buffer = buffer;
    }

    @Override
    public IVertexBuilder getBuffer() {
        return buffer;
    }

    @Override
    public void renderQuad(HalfBakedQuad quad) {
        vertexLighter.updateLightmapAndColor(quad, lightingData);
        quad.baked.pipe(lighter);
    }

    @Override
    public void updateVertexLightmap(float[] normal, float[] lightmap, float x, float y, float z) {
        int packedLight = lightingData.packedLight[vIdx];
        lightmap[0] = LightTexture.block(packedLight) / (float) 0xF;
        lightmap[1] = LightTexture.sky(packedLight) / (float) 0xF;
    }

    @Override
    public void updateVertexColor(
            float[] normal,
            float[] color,
            float x,
            float y,
            float z,
            float tint,
            int multiplier) {
        color[0] = lightingData.tint[0] * lightingData.colorMultiplier[vIdx];
        color[1] = lightingData.tint[1] * lightingData.colorMultiplier[vIdx];
        color[2] = lightingData.tint[2] * lightingData.colorMultiplier[vIdx];
        vIdx++;
    }

    public static boolean render(
            VertexLighterFlat lighter,
            IBlockDisplayReader world,
            SpecialRenderModel model,
            BlockState state,
            BlockPos pos,
            MatrixStack matrixStack,
            boolean checkSides,
            Random random,
            long seed,
            IModelData modelData,
            IVertexBuilder buffer) {
        BlockContext.BasicBlockCtx blockCtx = new BlockContext.BasicBlockCtx(world, pos);
        RenderCtxForge ctx = new RenderCtxForge(blockCtx, lighter, matrixStack, checkSides, random, modelData, buffer);
        lighter.setWorld(world);
        lighter.setState(state);
        lighter.setBlockPos(pos);
        lighter.updateBlockInfo();

        ((ForgeVertexLighter.ForgeVertexLighterAccess) lighter).setVertexLighter(ctx);
        model.renderLayer(ctx, specialRenderData.get(), MinecraftForgeClient.getRenderLayer());
        lighter.resetBlockInfo();
        return ctx.hasRendered;
    }
}