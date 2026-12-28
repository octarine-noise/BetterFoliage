package mods.betterfoliage.client.integration;

import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.Hooks;
import mods.betterfoliage.client.render.Utils;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Newer Celeritas builds mesh through {@code VintageBlockRenderer.renderBlock}
 * instead of {@code BlockRendererDispatcher.renderBlock}. Extra foliage still
 * writes into the vintage {@code BufferBuilder} for that layer.
 */
@SideOnly(Side.CLIENT)
public final class CeleritasIntegration {

    private static boolean resolved;
    private static Method renderBlock;
    private static Method getBufferForLayer;
    private static Field contextField;

    private CeleritasIntegration() {}

    public static void renderBlock(
        Object vintageRenderer,
        IBlockState state,
        BlockPos pos,
        IBlockAccess blockAccess,
        BlockRenderLayer layer
    ) {
        resolve();
        BufferBuilder buffer = bufferFor(vintageRenderer, layer);
        BlockRendererDispatcher dispatcher = Minecraft.getMinecraft().getBlockRendererDispatcher();
        boolean doBaseRender = Utils.canRenderInLayer(state, layer)
            || (layer == Hooks.targetCutoutLayer() && Utils.canRenderInLayer(state, Hooks.otherCutoutLayer()));
        AbstractBlockRenderingHandler.BlockContext ctx = AbstractBlockRenderingHandler.blockContext();
        ctx.set(blockAccess, pos);
        try {
            for (AbstractBlockRenderingHandler renderer : Client.renderers) {
                if (renderer.isEligible(ctx)) {
                    if (doBaseRender
                        || (renderer.addToCutout() && layer == Hooks.targetCutoutLayer())
                        || (renderer.addToTranslucent() && layer == BlockRenderLayer.TRANSLUCENT)) {
                        if (buffer != null) {
                            renderer.render(ctx, dispatcher, buffer, layer);
                            return;
                        }
                        break;
                    }
                }
            }
        } catch (Throwable t) {
            Client.logRenderError(state, pos);
        }
        if (doBaseRender) invokeOriginal(vintageRenderer, state, pos, blockAccess, layer);
    }

    private static BufferBuilder bufferFor(Object vintageRenderer, BlockRenderLayer layer) {
        if (vintageRenderer == null || contextField == null || getBufferForLayer == null || layer == null) return null;
        try {
            Object context = contextField.get(vintageRenderer);
            if (context == null) return null;
            Object buffer = getBufferForLayer.invoke(context, layer);
            return buffer instanceof BufferBuilder ? (BufferBuilder) buffer : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void invokeOriginal(
        Object vintageRenderer,
        IBlockState state,
        BlockPos pos,
        IBlockAccess blockAccess,
        BlockRenderLayer layer
    ) {
        if (renderBlock == null || vintageRenderer == null) return;
        try {
            renderBlock.invoke(vintageRenderer, state, pos, blockAccess, layer);
        } catch (Throwable ignored) {
        }
    }

    private static void resolve() {
        if (resolved) return;
        resolved = true;
        try {
            Class<?> rendererClass = Class.forName("org.taumc.celeritas.impl.render.terrain.compile.pipeline.VintageBlockRenderer");
            Class<?> accessClass = Class.forName("org.taumc.celeritas.impl.world.cloned.CeleritasBlockAccess");
            Class<?> contextClass = Class.forName("org.taumc.celeritas.impl.render.terrain.compile.VintageChunkBuildContext");
            renderBlock = rendererClass.getMethod("renderBlock", IBlockState.class, BlockPos.class, accessClass, BlockRenderLayer.class);
            contextField = rendererClass.getDeclaredField("context");
            contextField.setAccessible(true);
            getBufferForLayer = contextClass.getMethod("getBufferForLayer", BlockRenderLayer.class);
        } catch (Throwable ignored) {
            renderBlock = null;
            contextField = null;
            getBufferForLayer = null;
        }
    }
}
