package mods.betterfoliage.client.integration;

import mods.betterfoliage.client.Client;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Level;

import java.lang.reflect.Method;

/**
 * Nothirium chunk caches are not vanilla {@code ChunkCache}s. Forestry tile-leaf
 * lookups need the wrapped world to test whether a position is loaded.
 */
@SideOnly(Side.CLIENT)
public final class NothiriumIntegration {

    private static boolean resolved;
    private static boolean available;
    private static Class<?> sectionRenderCache;
    private static Method getWorld;

    private NothiriumIntegration() {}

    public static boolean isAvailable() {
        resolve();
        return available;
    }

    public static boolean isCacheNothirium(IBlockAccess access) {
        resolve();
        return available && access != null && sectionRenderCache.isInstance(access);
    }

    public static boolean isBlockLoadedSafe(IBlockAccess access, BlockPos pos) {
        if (!isCacheNothirium(access) || pos == null) return false;
        try {
            Object world = getWorld.invoke(access);
            return world instanceof World && ((World) world).isBlockLoaded(pos, false);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void resolve() {
        if (resolved) return;
        resolved = true;
        try {
            sectionRenderCache = Class.forName("meldexun.nothirium.mc.renderer.chunk.SectionRenderCache");
            getWorld = sectionRenderCache.getMethod("getWorld");
            available = getWorld != null;
            if (available) Client.log(Level.INFO, "Nothirium chunk cache support is enabled");
        } catch (Throwable t) {
            available = false;
        }
    }
}
