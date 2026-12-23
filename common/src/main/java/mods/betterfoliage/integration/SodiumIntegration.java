package mods.betterfoliage.integration;

import com.mojang.blaze3d.vertex.PoseStack;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.render.pipeline.Layers;
import mods.betterfoliage.render.pipeline.RenderCtxBase;
import mods.betterfoliage.render.pipeline.RenderCtxVanilla;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.material.DefaultMaterials;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Renders Better Foliage models in the Sodium chunk builder, on both Fabric and NeoForge.
 */
public final class SodiumIntegration {

    /** Shading is already applied to the vertex colors */
    public static final float[] FULL_BRIGHTNESS = {1.0f, 1.0f, 1.0f, 1.0f};

    private static final ThreadLocal<SodiumVertexSink> sink = ThreadLocal.withInitial(SodiumVertexSink::new);
    private static final ThreadLocal<RandomSource> random = ThreadLocal.withInitial(RandomSource::create);

    private SodiumIntegration() {}

    public static void init() {
        if (IrisIntegration.isAvailable()) {
            ShadersModIntegration.chunkRenderAs = (buffer, renderAsState, actualState, func) -> IrisIntegration.renderAs(
                    buffer instanceof SodiumVertexSink ? ((SodiumVertexSink) buffer).getRenderer() : null,
                    renderAsState, actualState, func
            );
        }
    }

    /**
     * Renders the block in its own layer and all extra layers it needs.
     *
     * @return true if the block has a Better Foliage model and was rendered
     */
    public static boolean renderModel(
            SodiumBlockRendererExt renderer,
            BlockAndTintGetter world,
            BakedModel bakedModel,
            BlockState state,
            BlockPos pos,
            BlockPos origin
    ) {
        if (!(bakedModel instanceof SpecialRenderModel model)) {
            return false;
        }
        BlockPos blockPos = pos.immutable();
        long seed = state.getSeed(blockPos);
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        RandomSource rand = random.get();
        RenderCtxBase.reset(world, dispatcher, blockPos, rand);

        Vec3 offset = state.getOffset(world, blockPos);
        renderer.betterfoliage$setPosOffset(
                (float) (origin.getX() + offset.x),
                (float) (origin.getY() + offset.y),
                (float) (origin.getZ() + offset.z)
        );
        PoseStack poseStack = new PoseStack();
        boolean smooth = Minecraft.useAmbientOcclusion() && state.getLightEmission() == 0 && model.useAmbientOcclusion();

        SodiumVertexSink vertexSink = sink.get();
        try {
            RenderType ownLayer = ItemBlockRenderTypes.getChunkRenderType(state);
            vertexSink.begin(renderer, DefaultMaterials.forRenderLayer(ownLayer));
            renderLayer(dispatcher, world, model, state, blockPos, poseStack, vertexSink, rand, seed, smooth, ownLayer);
            for (RenderType layer : Layers.getExtraLayers(state)) {
                vertexSink.end();
                vertexSink.begin(renderer, DefaultMaterials.forRenderLayer(layer));
                renderLayer(dispatcher, world, model, state, blockPos, poseStack, vertexSink, rand, seed, smooth, layer);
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
