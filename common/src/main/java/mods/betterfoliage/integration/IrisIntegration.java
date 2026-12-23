package mods.betterfoliage.integration;

import mods.betterfoliage.BetterFoliageMod;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Logger;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Block ID support for Iris / Oculus shaders in Sodium-based chunk renderers.
 *
 * Iris tags every vertex written into the chunk build buffers with the shader material ID of the block being
 * rendered. Swapping that ID lets Better Foliage geometry pick up the effects (e.g. waving) of another block.
 */
public final class IrisIntegration {

    private static final Logger LOGGER = BetterFoliageMod.logger(IrisIntegration.class);

    private static final String[] IRIS_PACKAGES = {"net.irisshaders.iris", "net.coderbot.iris"};

    private static final Class<?> buffersExtClass;
    private static final MethodHandle setMaterialId;
    private static final boolean hasLightValue;
    private static final short blockRenderType;

    static {
        Class<?> extClass = null;
        MethodHandle handle = null;
        boolean lightValue = false;
        short renderType = -1;
        for (String pkg : IRIS_PACKAGES) {
            try {
                Class<?> cls = Class.forName(pkg + ".compat.sodium.impl.block_context.ChunkBuildBuffersExt");
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                try {
                    handle = lookup.findVirtual(cls, "iris$setMaterialId",
                            MethodType.methodType(void.class, BlockState.class, short.class, byte.class));
                    lightValue = true;
                } catch (NoSuchMethodException e) {
                    handle = lookup.findVirtual(cls, "iris$setMaterialId",
                            MethodType.methodType(void.class, BlockState.class, short.class));
                }
                try {
                    renderType = Class.forName(pkg + ".vertices.ExtendedDataHelper").getField("BLOCK_RENDER_TYPE").getShort(null);
                } catch (ReflectiveOperationException | LinkageError ignored) {
                }
                extClass = cls;
                break;
            } catch (ReflectiveOperationException | LinkageError e) {
                handle = null;
            }
        }
        buffersExtClass = extClass;
        setMaterialId = handle;
        hasLightValue = lightValue;
        blockRenderType = renderType;
        LOGGER.log(Level.INFO, "Iris block ID integration is " + (isAvailable() ? "enabled" : "disabled"));
    }

    private IrisIntegration() {}

    public static boolean isAvailable() {
        return buffersExtClass != null && setMaterialId != null;
    }

    /**
     * Runs the render function with the shader material ID of another block state.
     *
     * @param chunkBuffers the chunk build buffers of the Sodium-based renderer the geometry is written to
     */
    public static void renderAs(Object chunkBuffers, BlockState renderAsState, BlockState actualState, Runnable func) {
        if (!isAvailable() || !buffersExtClass.isInstance(chunkBuffers)) {
            func.run();
            return;
        }
        setMaterial(chunkBuffers, renderAsState, actualState);
        try {
            func.run();
        } finally {
            setMaterial(chunkBuffers, actualState, actualState);
        }
    }

    private static void setMaterial(Object chunkBuffers, BlockState state, BlockState lightSource) {
        try {
            if (hasLightValue) {
                setMaterialId.invoke(chunkBuffers, state, blockRenderType, (byte) lightSource.getLightEmission());
            } else {
                setMaterialId.invoke(chunkBuffers, state, blockRenderType);
            }
        } catch (Throwable e) {
            LOGGER.log(Level.WARN, "Could not set Iris block ID", e);
        }
    }
}
