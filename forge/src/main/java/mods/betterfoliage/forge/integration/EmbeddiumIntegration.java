package mods.betterfoliage.forge.integration;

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
 * Renders Better Foliage models in the Embeddium chunk builder.
 *
 * Embeddium calls the block renderer once for every render type of the model. Better Foliage models are rendered
 * completely (own layer and all extra layers) on the first call for a position, the own layer going into the
 * render type requested by Embeddium (which may be overridden by Oculus shader packs).
 */
public final class EmbeddiumIntegration {

    private static final ThreadLocal<EmbeddiumVertexSink> sink = ThreadLocal.withInitial(EmbeddiumVertexSink::new);
    private static final ThreadLocal<RandomSource> random = ThreadLocal.withInitial(RandomSource::create);
    private static final ThreadLocal<long[]> lastRenderedPos = ThreadLocal.withInitial(() -> new long[]{Long.MIN_VALUE});

    private EmbeddiumIntegration() {}

    public static void init() {
        ShadersModIntegration.oculusRenderAs = (buffer, renderAsState, actualState, func) -> IrisIntegration.renderAs(
                buffer instanceof EmbeddiumVertexSink ? ((EmbeddiumVertexSink) buffer).getBuffers() : null,
                renderAsState, actualState, func
        );
    }

    /** Called when a chunk section build starts on the current thread. */
    public static void onStartChunkBuild() {
        lastRenderedPos.get()[0] = Long.MIN_VALUE;
    }

    /**
     * @return true if the block has a Better Foliage model and was handled
     */
    public static boolean renderModel(BlockRenderContext ctx, ChunkBuildBuffers buffers) {
        if (!(ctx.model() instanceof SpecialRenderModel model)) {
            return false;
        }
        long[] lastPos = lastRenderedPos.get();
        long posKey = ctx.pos().asLong();
        if (lastPos[0] == posKey) {
            return true;
        }
        lastPos[0] = posKey;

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
        boolean smooth = Minecraft.useAmbientOcclusion() && state.getLightEmission(world, pos) == 0 && model.useAmbientOcclusion();

        RenderType ownLayer = ItemBlockRenderTypes.getChunkRenderType(state);
        RenderType targetLayer = ctx.renderLayer() != null ? ctx.renderLayer() : ownLayer;

        EmbeddiumVertexSink vertexSink = sink.get();
        try {
            vertexSink.begin(buffers, DefaultMaterials.forRenderLayer(targetLayer));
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
            EmbeddiumVertexSink vertexSink,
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
