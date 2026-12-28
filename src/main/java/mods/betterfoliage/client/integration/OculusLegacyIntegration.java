package mods.betterfoliage.client.integration;

import mods.betterfoliage.client.Client;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Level;

import java.lang.reflect.Method;

/**
 * Gives Better Foliage extras the shader block IDs Oculus Legacy expects.
 * Embeddium Legacy records one material segment per {@code beginBlock}/{@code endBlock},
 * so extras that should wave as tall grass or leaves have to close and reopen that segment.
 */
@SideOnly(Side.CLIENT)
public final class OculusLegacyIntegration {

    private OculusLegacyIntegration() {}

    private static final String CHUNK_BUFFER = "org.taumc.celeritas.impl.render.terrain.compile.ChunkBufferBuilder";

    private static boolean resolved;
    private static boolean available;
    private static Method getContext;
    private static Method contextBeginBlock;
    private static Method contextEndBlock;
    private static Method bufferBeginBlock;
    private static Method bufferEndBlock;
    private static Method getBlockStateIds;

    private static final ThreadLocal<IBlockState> restoreState = new ThreadLocal<IBlockState>();
    private static final ThreadLocal<IBlockAccess> restoreWorld = new ThreadLocal<IBlockAccess>();
    private static final ThreadLocal<BlockPos> restorePos = new ThreadLocal<BlockPos>();
    private static final ThreadLocal<Boolean> usedContext = new ThreadLocal<Boolean>() {
        @Override
        protected Boolean initialValue() {
            return Boolean.FALSE;
        }
    };

    public static boolean isAvailable() {
        resolve();
        return available;
    }

    public static boolean push(BufferBuilder buffer, IBlockState renderAs) {
        if (buffer == null || renderAs == null || !isAvailable()) return false;
        AbstractBlockRenderingHandler.BlockContext ctx = AbstractBlockRenderingHandler.blockContext();
        IBlockAccess world = ctx.world;
        BlockPos pos = ctx.pos;
        IBlockState actual = ctx.blockState(mods.octarinecore.common.Geometry.Int3.zero);
        if (world == null || pos == null) return false;

        if (CHUNK_BUFFER.equals(buffer.getClass().getName()) && getContext != null && contextBeginBlock != null && contextEndBlock != null) {
            try {
                Object context = getContext.invoke(buffer);
                contextEndBlock.invoke(context);
                contextBeginBlock.invoke(context, renderAs, world, pos);
                restoreState.set(actual != null ? actual : renderAs);
                restoreWorld.set(world);
                restorePos.set(pos);
                usedContext.set(Boolean.TRUE);
                return true;
            } catch (Throwable ignored) {
            }
        }

        if (bufferBeginBlock != null) {
            try {
                short id = resolveBlockId(renderAs);
                bufferBeginBlock.invoke(buffer, id, (short) 0, pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
                restoreState.set(actual != null ? actual : renderAs);
                restoreWorld.set(world);
                restorePos.set(pos);
                usedContext.set(Boolean.FALSE);
                return true;
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    public static void pop(BufferBuilder buffer) {
        if (buffer == null) return;
        IBlockState actual = restoreState.get();
        IBlockAccess world = restoreWorld.get();
        BlockPos pos = restorePos.get();
        try {
            if (usedContext.get() && getContext != null && contextBeginBlock != null && contextEndBlock != null
                && actual != null && world != null && pos != null) {
                Object context = getContext.invoke(buffer);
                contextEndBlock.invoke(context);
                contextBeginBlock.invoke(context, actual, world, pos);
            } else if (bufferEndBlock != null && bufferBeginBlock != null && actual != null && pos != null) {
                bufferEndBlock.invoke(buffer);
                short id = resolveBlockId(actual);
                bufferBeginBlock.invoke(buffer, id, (short) 0, pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
            }
        } catch (Throwable ignored) {
        } finally {
            restoreState.remove();
            restoreWorld.remove();
            restorePos.remove();
            usedContext.set(Boolean.FALSE);
        }
    }

    private static short resolveBlockId(IBlockState state) {
        if (getBlockStateIds == null || state == null) return -1;
        try {
            Object settings = Class.forName("net.coderbot.iris.block_rendering.BlockRenderingSettings")
                .getField("INSTANCE").get(null);
            Object map = getBlockStateIds.invoke(settings);
            if (map == null) return -1;
            Object value = map.getClass().getMethod("getOrDefault", Object.class, Object.class)
                .invoke(map, state, Integer.valueOf(-1));
            return value instanceof Number ? ((Number) value).shortValue() : -1;
        } catch (Throwable ignored) {
            return -1;
        }
    }

    private static void resolve() {
        if (resolved) return;
        resolved = true;
        try {
            Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            available = true;
        } catch (Throwable t) {
            available = false;
            return;
        }

        try {
            Class<?> chunkBuffer = Class.forName(CHUNK_BUFFER);
            getContext = chunkBuffer.getMethod("getContext");
            Class<?> context = Class.forName("org.taumc.celeritas.impl.render.terrain.compile.VintageChunkBuildContext");
            contextBeginBlock = context.getMethod("beginBlock", IBlockState.class, IBlockAccess.class, BlockPos.class);
            contextEndBlock = context.getMethod("endBlock");
        } catch (Throwable ignored) {
        }

        try {
            Class<?> sensitive = Class.forName("net.coderbot.iris.vertices.BlockSensitiveBufferBuilder");
            bufferBeginBlock = sensitive.getMethod("beginBlock", short.class, short.class, int.class, int.class, int.class);
            bufferEndBlock = sensitive.getMethod("endBlock");
        } catch (Throwable ignored) {
        }

        try {
            getBlockStateIds = Class.forName("net.coderbot.iris.block_rendering.BlockRenderingSettings")
                .getMethod("getBlockStateIds");
        } catch (Throwable ignored) {
        }

        Client.log(Level.INFO, "Oculus Legacy shader wind integration is enabled");
    }
}
