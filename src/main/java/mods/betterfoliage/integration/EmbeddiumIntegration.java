package mods.betterfoliage.integration;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import me.jellysquid.mods.sodium.client.compat.ccl.SinkingVertexBuilder;
import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import me.jellysquid.mods.sodium.client.render.chunk.compile.buffers.ChunkModelBuffers;
import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.render.pipeline.RenderCtxBase;
import mods.betterfoliage.render.pipeline.RenderCtxVanilla;
import net.minecraft.block.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderTypeLookup;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.state.StateHolder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.fml.ModList;
import org.apache.logging.log4j.Logger;
import org.embeddedt.embeddium.api.BlockRendererRegistry;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Renders Better Foliage models inside Embeddium's chunk builder, which bypasses the vanilla BlockModelRenderer.
 * Only touched when Embeddium is loaded.
 */
public final class EmbeddiumIntegration {

    private static final Logger LOGGER = BetterFoliageMod.logger(EmbeddiumIntegration.class);

    private static final ThreadLocal<Random> prepareRandom = ThreadLocal.withInitial(Random::new);
    private static final ThreadLocal<ChunkBuildBuffers> currentBuffers = new ThreadLocal<>();

    /** Oculus' ChunkBuildBuffersExt.iris$setMaterialId, null if Oculus is not loaded */
    private static Method setMaterialId;

    private static final BlockRendererRegistry.Renderer renderer = (state, pos, world, buffer, random, modelData) -> {
        IBakedModel model = getModel(state);
        if (!(model instanceof SpecialRenderModel)) {
            return BlockRendererRegistry.RenderResult.PASS;
        }
        long seed = state.getSeed(pos);
        random.setSeed(seed);
        RenderCtxVanilla.render(
                Minecraft.getInstance().getBlockRenderer().getModelRenderer(),
                world, (SpecialRenderModel) model, state, pos,
                new MatrixStack(), buffer, true, random, seed,
                OverlayTexture.NO_OVERLAY, modelData, true
        );
        return BlockRendererRegistry.RenderResult.OVERRIDE;
    };

    private EmbeddiumIntegration() {}

    public static void init() {
        BlockRendererRegistry.instance().registerRenderPopulator((renderers, state, pos, world) -> {
            if (getModel(state) instanceof SpecialRenderModel) {
                renderers.add(renderer);
            }
        });
        LOGGER.info("Embeddium integration is enabled");

        if (ModList.get().isLoaded("oculus")) {
            try {
                setMaterialId = Class.forName("net.coderbot.iris.compat.sodium.impl.block_context.ChunkBuildBuffersExt")
                        .getMethod("iris$setMaterialId", BlockState.class, short.class);
                ShadersModIntegration.oculusRenderAs = EmbeddiumIntegration::renderAs;
            } catch (ReflectiveOperationException e) {
                LOGGER.warn("Oculus is present, but its block ID hook was not found", e);
            }
        }
        LOGGER.info("Oculus shader wind integration is " + (setMaterialId != null ? "enabled" : "disabled"));
    }

    public static void prepareBlock(IBlockDisplayReader world, BlockPos pos, ChunkBuildBuffers buffers) {
        currentBuffers.set(buffers);
        if (getModel(world.getBlockState(pos)) instanceof SpecialRenderModel) {
            RenderCtxBase.reset(world, Minecraft.getInstance().getBlockRenderer(), pos.immutable(), prepareRandom.get());
        } else {
            RenderCtxBase.specialRenderData.set(null);
        }
    }

    /**
     * Render layers of the block last passed to {@link #prepareBlock}, or null to use Embeddium's cached value.
     */
    public static List<RenderType> getLayers(StateHolder<?, ?> state) {
        if (!(state instanceof BlockState) || !(getModel((BlockState) state) instanceof SpecialRenderModel)) {
            return null;
        }
        List<RenderType> layers = new ArrayList<>(2);
        for (RenderType layer : RenderType.chunkBufferLayers()) {
            if (RenderTypeLookup.canRenderInLayer((BlockState) state, layer)) {
                layers.add(layer);
            }
        }
        return layers;
    }

    /**
     * Oculus equivalent of {@link ShadersModIntegration#renderAs}: give the geometry drawn by func the shader block ID
     * of renderAsState. Oculus applies the block ID when vertices are flushed from the Embeddium buffer, so the
     * geometry has to be flushed separately from the rest of the block.
     */
    public static void renderAs(IVertexBuilder buffer, BlockState renderAsState, BlockState actualState, Runnable func) {
        ChunkBuildBuffers buffers = currentBuffers.get();
        if (setMaterialId == null || buffers == null || !(buffer instanceof SinkingVertexBuilder)) {
            func.run();
            return;
        }
        SinkingVertexBuilder sink = (SinkingVertexBuilder) buffer;
        ChunkModelBuffers modelBuffers = buffers.get(MinecraftForgeClient.getRenderLayer());
        flush(sink, modelBuffers);
        setMaterialId(buffers, renderAsState);
        try {
            func.run();
            flush(sink, modelBuffers);
        } finally {
            setMaterialId(buffers, actualState);
        }
    }

    private static void flush(SinkingVertexBuilder sink, ChunkModelBuffers modelBuffers) {
        sink.flush(modelBuffers);
        sink.reset();
    }

    private static void setMaterialId(ChunkBuildBuffers buffers, BlockState state) {
        try {
            setMaterialId.invoke(buffers, state, (short) -1);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private static IBakedModel getModel(BlockState state) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
    }
}
