package mods.betterfoliage.integration;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import me.jellysquid.mods.sodium.client.render.chunk.compile.buffers.ChunkModelBuffers;
import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.render.pipeline.RenderCtxBase;
import mods.betterfoliage.render.pipeline.RenderCtxVanilla;
import net.minecraft.block.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.client.model.data.IModelData;
import net.minecraftforge.fml.ModList;
import org.apache.logging.log4j.Logger;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.util.Random;

/**
 * Renders Better Foliage models inside Rubidium's chunk builder, which bypasses the vanilla BlockModelRenderer.
 * Rubidium has no block renderer API, so the models are drawn from a redirect of its BlockRenderer call.
 * Only touched when Rubidium is loaded without Embeddium.
 */
public final class RubidiumIntegration {

    private static final Logger LOGGER = BetterFoliageMod.logger(RubidiumIntegration.class);

    // Lives in a different package than Embeddium's copy, which is the one on the compile classpath
    private static final String SINKING_VERTEX_BUILDER = "me.jellysquid.mods.sodium.client.compat.SinkingVertexBuilder";

    private static final ThreadLocal<Random> prepareRandom = ThreadLocal.withInitial(Random::new);
    private static final ThreadLocal<Random> renderRandom = ThreadLocal.withInitial(Random::new);
    private static final ThreadLocal<ChunkBuildBuffers> currentBuffers = new ThreadLocal<>();

    private static Class<?> sinkClass;
    private static MethodHandle sinkGetInstance;
    private static MethodHandle sinkReset;
    private static MethodHandle sinkFlush;

    /** Oculus' ChunkBuildBuffersExt.iris$setMaterialId, null if Oculus is not loaded */
    private static Method setMaterialId;

    private RubidiumIntegration() {}

    public static void init() {
        try {
            sinkClass = Class.forName(SINKING_VERTEX_BUILDER);
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            sinkGetInstance = lookup.findStatic(sinkClass, "getInstance", MethodType.methodType(sinkClass))
                    .asType(MethodType.methodType(Object.class));
            sinkReset = lookup.findVirtual(sinkClass, "reset", MethodType.methodType(void.class))
                    .asType(MethodType.methodType(void.class, Object.class));
            sinkFlush = lookup.findVirtual(sinkClass, "flush", MethodType.methodType(void.class, ChunkModelBuffers.class))
                    .asType(MethodType.methodType(void.class, Object.class, ChunkModelBuffers.class));
        } catch (ReflectiveOperationException e) {
            LOGGER.error("Rubidium is present, but its vertex sink was not found; Better Foliage models will not render", e);
            sinkClass = null;
            return;
        }
        LOGGER.info("Rubidium integration is enabled");

        if (ModList.get().isLoaded("oculus")) {
            try {
                setMaterialId = Class.forName("net.coderbot.iris.compat.sodium.impl.block_context.ChunkBuildBuffersExt")
                        .getMethod("iris$setMaterialId", BlockState.class, short.class);
                ShadersModIntegration.oculusRenderAs = RubidiumIntegration::renderAs;
            } catch (ReflectiveOperationException e) {
                LOGGER.warn("Oculus is present, but its block ID hook was not found", e);
            }
        }
        LOGGER.info("Oculus shader wind integration is " + (setMaterialId != null ? "enabled" : "disabled"));
    }

    /**
     * Must run before Rubidium asks which layers the block renders in, since Better Foliage decides that per position.
     */
    public static void prepareBlock(IBlockDisplayReader world, BlockPos pos, ChunkBuildBuffers buffers) {
        currentBuffers.set(buffers);
        if (getModel(world.getBlockState(pos)) instanceof SpecialRenderModel) {
            RenderCtxBase.reset(world, Minecraft.getInstance().getBlockRenderer(), pos.immutable(), prepareRandom.get());
        } else {
            RenderCtxBase.specialRenderData.set(null);
        }
    }

    /**
     * @return false if the model is not a Better Foliage model and has to be rendered by Rubidium
     */
    public static boolean renderModel(
            IBlockDisplayReader world, BlockState state, BlockPos pos, IBakedModel model,
            ChunkModelBuffers buffers, long seed, IModelData modelData
    ) {
        if (sinkClass == null || !(model instanceof SpecialRenderModel)) {
            return false;
        }
        Object sink = getSink();
        reset(sink);
        Random random = renderRandom.get();
        random.setSeed(seed);
        boolean smooth = Minecraft.useAmbientOcclusion()
                && state.getLightValue(world, pos) == 0
                && model.useAmbientOcclusion();
        try {
            RenderCtxVanilla.render(
                    Minecraft.getInstance().getBlockRenderer().getModelRenderer(),
                    world, (SpecialRenderModel) model, state, pos,
                    new MatrixStack(), (IVertexBuilder) sink, true, random, seed,
                    OverlayTexture.NO_OVERLAY, modelData, smooth
            );
            flush(sink, buffers);
        } finally {
            reset(sink);
        }
        return true;
    }

    /**
     * Oculus equivalent of {@link ShadersModIntegration#renderAs}: give the geometry drawn by func the shader block ID
     * of renderAsState. Oculus applies the block ID when vertices are flushed from the vertex sink, so the
     * geometry has to be flushed separately from the rest of the block.
     */
    public static void renderAs(IVertexBuilder buffer, BlockState renderAsState, BlockState actualState, Runnable func) {
        ChunkBuildBuffers buffers = currentBuffers.get();
        if (setMaterialId == null || buffers == null || !sinkClass.isInstance(buffer)) {
            func.run();
            return;
        }
        ChunkModelBuffers modelBuffers = buffers.get(MinecraftForgeClient.getRenderLayer());
        flushAndReset(buffer, modelBuffers);
        setMaterialId(buffers, renderAsState);
        try {
            func.run();
            flushAndReset(buffer, modelBuffers);
        } finally {
            setMaterialId(buffers, actualState);
        }
    }

    private static void flushAndReset(Object sink, ChunkModelBuffers modelBuffers) {
        flush(sink, modelBuffers);
        reset(sink);
    }

    private static Object getSink() {
        try {
            return (Object) sinkGetInstance.invokeExact();
        } catch (Throwable e) {
            throw rethrow(e);
        }
    }

    private static void reset(Object sink) {
        try {
            sinkReset.invokeExact(sink);
        } catch (Throwable e) {
            throw rethrow(e);
        }
    }

    private static void flush(Object sink, ChunkModelBuffers modelBuffers) {
        try {
            sinkFlush.invokeExact(sink, modelBuffers);
        } catch (Throwable e) {
            throw rethrow(e);
        }
    }

    private static RuntimeException rethrow(Throwable e) {
        if (e instanceof RuntimeException) return (RuntimeException) e;
        if (e instanceof Error) throw (Error) e;
        return new RuntimeException(e);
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
