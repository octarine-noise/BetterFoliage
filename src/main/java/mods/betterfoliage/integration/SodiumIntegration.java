package mods.betterfoliage.integration;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.jellysquid.mods.sodium.client.model.quad.properties.ModelQuadFacing;
import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import me.jellysquid.mods.sodium.client.render.chunk.compile.buffers.ChunkModelBuffers;
import me.jellysquid.mods.sodium.client.render.chunk.format.ModelVertexSink;
import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.render.pipeline.Layers;
import mods.betterfoliage.render.pipeline.RenderCtxBase;
import mods.betterfoliage.render.pipeline.RenderCtxVanilla;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.logging.log4j.Logger;

import java.lang.reflect.Method;
import java.util.Random;

/**
 * Renders Better Foliage models inside Sodium's chunk builder, which bypasses the vanilla BlockModelRenderer.
 * Sodium has no block renderer API, so the models are drawn from a redirect of its BlockRenderer call.
 */
public final class SodiumIntegration {

    private static final Logger LOGGER = BetterFoliageMod.logger(SodiumIntegration.class);

    private static final String[] IRIS_BUFFERS_EXT = {
            "net.coderbot.iris.compat.sodium.impl.block_context.ChunkBuildBuffersExt",
            "net.coderbot.iris.compat.sodium.impl.block_id.ChunkBuildBuffersExt"
    };

    private static final ThreadLocal<Random> prepareRandom = ThreadLocal.withInitial(Random::new);
    private static final ThreadLocal<Random> renderRandom = ThreadLocal.withInitial(Random::new);
    private static final ThreadLocal<ChunkBuildBuffers> currentBuffers = new ThreadLocal<>();
    private static final ThreadLocal<SinkVertexConsumer> sinks = ThreadLocal.withInitial(SinkVertexConsumer::new);

    /** Iris' ChunkBuildBuffersExt.iris$setMaterialId, null if Iris is not loaded */
    private static Method setMaterialId;

    private SodiumIntegration() {}

    public static void init() {
        LOGGER.info("Sodium integration is enabled");

        if (FabricLoader.getInstance().isModLoaded("iris")) {
            for (String className : IRIS_BUFFERS_EXT) {
                try {
                    setMaterialId = Class.forName(className).getMethod("iris$setMaterialId", BlockState.class, short.class);
                    ShadersModIntegration.oculusRenderAs = SodiumIntegration::renderAs;
                    break;
                } catch (ReflectiveOperationException ignored) {
                }
            }
            if (setMaterialId == null) {
                LOGGER.warn("Iris is present, but its block ID hook was not found");
            }
        }
        LOGGER.info("Iris shader wind integration is " + (setMaterialId != null ? "enabled" : "disabled"));
    }

    /**
     * Must run before the block is rendered, since Better Foliage decides per position what and in which layers
     * to render.
     */
    public static void prepareBlock(BlockAndTintGetter world, BlockPos pos, ChunkBuildBuffers buffers) {
        currentBuffers.set(buffers);
        if (getModel(world.getBlockState(pos)) instanceof SpecialRenderModel) {
            RenderCtxBase.reset(world, Minecraft.getInstance().getBlockRenderer(), pos.immutable(), prepareRandom.get());
        } else {
            RenderCtxBase.specialRenderData.set(null);
        }
    }

    /**
     * Renders the block in its own layer into the given buffers, and into any extra layers it needs.
     * @return false if the model is not a Better Foliage model and has to be rendered by Sodium
     */
    public static boolean renderModel(
            BlockAndTintGetter world, BlockState state, BlockPos pos, BakedModel model,
            ChunkModelBuffers buffers, boolean cull, long seed
    ) {
        if (!(model instanceof SpecialRenderModel)) {
            return false;
        }
        SpecialRenderModel specialModel = (SpecialRenderModel) model;
        boolean rendered = renderLayer(world, state, pos, specialModel, buffers, cull, seed);

        ChunkBuildBuffers allBuffers = currentBuffers.get();
        if (allBuffers != null) {
            for (RenderType layer : Layers.getExtraLayers(state)) {
                ChunkModelBuffers layerBuffers = allBuffers.get(layer);
                rendered |= Layers.withLayer(layer, () ->
                        renderLayer(world, state, pos, specialModel, layerBuffers, cull, seed));
            }
        }
        return rendered;
    }

    private static boolean renderLayer(
            BlockAndTintGetter world, BlockState state, BlockPos pos, SpecialRenderModel model,
            ChunkModelBuffers buffers, boolean cull, long seed
    ) {
        SinkVertexConsumer sink = sinks.get();
        sink.begin(buffers);
        Random random = renderRandom.get();
        random.setSeed(seed);
        boolean smooth = Minecraft.useAmbientOcclusion()
                && state.getLightEmission() == 0
                && model.useAmbientOcclusion();
        try {
            return RenderCtxVanilla.render(
                    Minecraft.getInstance().getBlockRenderer().getModelRenderer(),
                    world, model, state, pos,
                    new PoseStack(), sink, cull, random, seed,
                    OverlayTexture.NO_OVERLAY, smooth
            );
        } finally {
            sink.end();
        }
    }

    /**
     * Iris equivalent of {@link ShadersModIntegration#renderAs}: give the geometry drawn by func the shader block ID
     * of renderAsState.
     */
    public static void renderAs(VertexConsumer buffer, BlockState renderAsState, BlockState actualState, Runnable func) {
        ChunkBuildBuffers buffers = currentBuffers.get();
        if (setMaterialId == null || buffers == null || !(buffer instanceof SinkVertexConsumer)) {
            func.run();
            return;
        }
        SinkVertexConsumer sink = (SinkVertexConsumer) buffer;
        sink.flush();
        setMaterialId(buffers, renderAsState);
        try {
            func.run();
            sink.flush();
        } finally {
            setMaterialId(buffers, actualState);
        }
    }

    private static void setMaterialId(ChunkBuildBuffers buffers, BlockState state) {
        try {
            setMaterialId.invoke(buffers, state, (short) -1);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private static BakedModel getModel(BlockState state) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
    }

    /**
     * Writes the vertices it receives into a Sodium chunk vertex sink. Positions are relative to the block,
     * like the ones Sodium's own block renderer writes.
     */
    public static final class SinkVertexConsumer implements VertexConsumer {
        private ModelVertexSink sink;
        private float x, y, z, u, v;
        private int color = -1;
        private int light;
        private int quadVertex;

        void begin(ChunkModelBuffers buffers) {
            sink = buffers.getSink(ModelQuadFacing.UNASSIGNED);
            quadVertex = 0;
        }

        void flush() {
            if (sink != null) sink.flush();
        }

        void end() {
            flush();
            sink = null;
        }

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            this.x = (float) x;
            this.y = (float) y;
            this.z = (float) z;
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            color = (red & 255) | (green & 255) << 8 | (blue & 255) << 16 | (alpha & 255) << 24;
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            this.u = u;
            this.v = v;
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            light = (u & 0xFFFF) | (v & 0xFFFF) << 16;
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            return this;
        }

        /**
         * Growing the buffer moves the sink's write pointer back to the last flushed position, so a whole quad has to
         * be reserved up front and flushed before the next one is reserved.
         */
        @Override
        public void endVertex() {
            if (quadVertex == 0) sink.ensureCapacity(4);
            sink.writeQuad(x, y, z, color, u, v, light);
            if (++quadVertex == 4) {
                sink.flush();
                quadVertex = 0;
            }
        }
    }
}
