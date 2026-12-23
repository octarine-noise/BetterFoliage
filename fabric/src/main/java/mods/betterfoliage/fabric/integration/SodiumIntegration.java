package mods.betterfoliage.fabric.integration;

import com.mojang.blaze3d.vertex.PoseStack;
import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderContext;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.material.DefaultMaterials;
import mods.betterfoliage.integration.IrisIntegration;
import mods.betterfoliage.integration.ShadersModIntegration;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.render.pipeline.Layers;
import mods.betterfoliage.render.pipeline.RenderCtxBase;
import mods.betterfoliage.render.pipeline.RenderCtxVanilla;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

/**
 * Renders Better Foliage models in the Sodium chunk builder.
 */
public final class SodiumIntegration {

    private static final ThreadLocal<SodiumVertexSink> sink = ThreadLocal.withInitial(SodiumVertexSink::new);
    private static final ThreadLocal<RandomSource> random = ThreadLocal.withInitial(RandomSource::create);

    private SodiumIntegration() {}

    public static void init() {
        ShadersModIntegration.oculusRenderAs = (buffer, renderAsState, actualState, func) -> IrisIntegration.renderAs(
                buffer instanceof SodiumVertexSink ? ((SodiumVertexSink) buffer).getBuffers() : null,
                renderAsState, actualState, func
        );
    }

    /**
     * Renders the block in its own layer and all extra layers it needs.
     *
     * @return true if the block has a Better Foliage model and was rendered
     */
    public static boolean renderModel(BlockRenderContext ctx, ChunkBuildBuffers buffers) {
        if (!(ctx.model() instanceof SpecialRenderModel model)) {
            return false;
        }
        BlockAndTintGetter world = ctx.world();
        BlockState state = ctx.state();
        BlockPos pos = ctx.pos().immutable();
        long seed = ctx.seed();
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        RandomSource rand = random.get();
        RenderCtxBase.reset(world, dispatcher, pos, rand);

        PoseStack poseStack = new PoseStack();
        Vector3fc origin = ctx.origin();
        poseStack.translate(origin.x(), origin.y(), origin.z());
        Vec3 offset = state.getOffset(world, pos);
        poseStack.translate(offset.x, offset.y, offset.z);
        boolean smooth = Minecraft.useAmbientOcclusion() && state.getLightEmission() == 0 && model.useAmbientOcclusion();

        SodiumVertexSink vertexSink = sink.get();
        try {
            RenderType ownLayer = ItemBlockRenderTypes.getChunkRenderType(state);
            vertexSink.begin(buffers, DefaultMaterials.forBlockState(state));
            renderLayer(dispatcher, world, model, state, pos, poseStack, vertexSink, rand, seed, smooth, ownLayer);
            for (RenderType layer : Layers.getExtraLayers(state)) {
                vertexSink.begin(buffers, DefaultMaterials.forRenderLayer(layer));
                renderLayer(dispatcher, world, model, state, pos, poseStack, vertexSink, rand, seed, smooth, layer);
            }
        } finally {
            vertexSink.end();
        }
        return true;
    }

    private static void renderLayer(
            BlockRenderDispatcher dispatcher,
            BlockAndTintGetter world,
            SpecialRenderModel model,
            BlockState state,
            BlockPos pos,
            PoseStack poseStack,
            SodiumVertexSink vertexSink,
            RandomSource rand,
            long seed,
            boolean smooth,
            RenderType layer
    ) {
        rand.setSeed(seed);
        RenderCtxVanilla.render(
                dispatcher.getModelRenderer(), world, model, state, pos, poseStack, vertexSink,
                true, rand, seed, OverlayTexture.NO_OVERLAY, smooth, layer
        );
    }
}
