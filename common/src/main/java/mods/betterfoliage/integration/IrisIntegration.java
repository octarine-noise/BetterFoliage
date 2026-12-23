package mods.betterfoliage.integration;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import mods.betterfoliage.BetterFoliageMod;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Logger;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Block ID support for Iris shaders in the Sodium chunk renderer.
 *
 * Iris tags every vertex written by the Sodium block renderer with the shader material ID of the block being
 * rendered. Overriding that ID lets Better Foliage geometry pick up the effects (e.g. waving) of another block.
 */
public final class IrisIntegration {

    private static final Logger LOGGER = BetterFoliageMod.logger(IrisIntegration.class);

    private static final Class<?> vertexEncoderClass;
    private static final MethodHandle overrideBlock;
    private static final MethodHandle restoreBlock;
    private static final Object renderingSettings;
    private static final MethodHandle getBlockStateIds;

    static {
        Class<?> encoderClass = null;
        MethodHandle override = null;
        MethodHandle restore = null;
        Object settings = null;
        MethodHandle blockStateIds = null;
        try {
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            encoderClass = Class.forName("net.irisshaders.iris.vertices.sodium.terrain.VertexEncoderInterface");
            override = lookup.findVirtual(encoderClass, "overrideBlock", MethodType.methodType(void.class, int.class));
            restore = lookup.findVirtual(encoderClass, "restoreBlock", MethodType.methodType(void.class));
            Class<?> settingsClass = Class.forName("net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings");
            settings = settingsClass.getField("INSTANCE").get(null);
            blockStateIds = lookup.findVirtual(settingsClass, "getBlockStateIds", MethodType.methodType(Object2IntMap.class));
        } catch (ReflectiveOperationException | LinkageError e) {
            encoderClass = null;
        }
        vertexEncoderClass = encoderClass;
        overrideBlock = override;
        restoreBlock = restore;
        renderingSettings = settings;
        getBlockStateIds = blockStateIds;
        LOGGER.log(Level.INFO, "Iris block ID integration is " + (isAvailable() ? "enabled" : "disabled"));
    }

    private IrisIntegration() {}

    public static boolean isAvailable() {
        return vertexEncoderClass != null;
    }

    /**
     * Runs the render function with the shader material ID of another block state.
     *
     * @param renderer the Sodium block renderer the geometry is written by
     */
    @SuppressWarnings("unchecked")
    public static void renderAs(Object renderer, BlockState renderAsState, BlockState actualState, Runnable func) {
        if (!isAvailable() || !vertexEncoderClass.isInstance(renderer)) {
            func.run();
            return;
        }
        int blockId;
        try {
            Object2IntMap<BlockState> ids = (Object2IntMap<BlockState>) getBlockStateIds.invoke(renderingSettings);
            if (ids == null || !ids.containsKey(renderAsState)) {
                func.run();
                return;
            }
            blockId = ids.getInt(renderAsState);
            overrideBlock.invoke(renderer, blockId);
        } catch (Throwable e) {
            LOGGER.log(Level.WARN, "Could not set Iris block ID", e);
            func.run();
            return;
        }
        try {
            func.run();
        } finally {
            try {
                // Iris 1.10 restoreBlock only restores while lastBlockId is set. After the first
                // restore it stays -1, so later overrides leak into the next geometry of this block.
                // Grass blocks are cutout in 1.21.11, so connected grass is emitted after the tufts.
                restoreBlock.invoke(renderer);
                @SuppressWarnings("unchecked")
                Object2IntMap<BlockState> ids = (Object2IntMap<BlockState>) getBlockStateIds.invoke(renderingSettings);
                int restoredId = ids != null && ids.containsKey(actualState) ? ids.getInt(actualState) : -1;
                overrideBlock.invoke(renderer, restoredId);
            } catch (Throwable e) {
                LOGGER.log(Level.WARN, "Could not restore Iris block ID", e);
            }
        }
    }
}
