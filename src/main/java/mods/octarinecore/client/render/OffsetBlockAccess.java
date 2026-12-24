package mods.octarinecore.client.render;

import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.function.Supplier;

import static mods.octarinecore.client.render.AbstractBlockRenderingHandler.renderBlocks;

public class OffsetBlockAccess implements IBlockAccess {
    public final IBlockAccess original;
    public final int xModded;
    public final int yModded;
    public final int zModded;
    public final int xTarget;
    public final int yTarget;
    public final int zTarget;

    public OffsetBlockAccess(IBlockAccess original, int xModded, int yModded, int zModded, int xTarget, int yTarget, int zTarget) {
        this.original = original;
        this.xModded = xModded;
        this.yModded = yModded;
        this.zModded = zModded;
        this.xTarget = xTarget;
        this.yTarget = yTarget;
        this.zTarget = zTarget;
    }

    public interface OffsetFunc<T> {
        T apply(int x, int y, int z);
    }

    public <T> T withOffset(int x, int y, int z, OffsetFunc<T> func) {
        if (x == xModded && y == yModded && z == zModded) {
            return func.apply(xTarget, yTarget, zTarget);
        } else {
            return func.apply(x, y, z);
        }
    }

    @Override
    public Block getBlock(int x, int y, int z) {
        return withOffset(x, y, z, (xAct, yAct, zAct) -> original.getBlock(xAct, yAct, zAct));
    }

    @Override
    public TileEntity getTileEntity(int x, int y, int z) {
        return withOffset(x, y, z, (xAct, yAct, zAct) -> original.getTileEntity(xAct, yAct, zAct));
    }

    @Override
    public int getLightBrightnessForSkyBlocks(int x, int y, int z, int side) {
        return withOffset(x, y, z, (xAct, yAct, zAct) -> original.getLightBrightnessForSkyBlocks(xAct, yAct, zAct, side));
    }

    @Override
    public int getBlockMetadata(int x, int y, int z) {
        return withOffset(x, y, z, (xAct, yAct, zAct) -> original.getBlockMetadata(xAct, yAct, zAct));
    }

    @Override
    public boolean isSideSolid(int x, int y, int z, ForgeDirection side, boolean _default) {
        return withOffset(x, y, z, (xAct, yAct, zAct) -> original.isSideSolid(xAct, yAct, zAct, side, _default));
    }

    @Override
    public boolean isAirBlock(int x, int y, int z) {
        return withOffset(x, y, z, (xAct, yAct, zAct) -> original.isAirBlock(xAct, yAct, zAct));
    }

    @Override
    public BiomeGenBase getBiomeGenForCoords(int x, int z) {
        return withOffset(x, 0, z, (xAct, yAct, zAct) -> original.getBiomeGenForCoords(xAct, zAct));
    }

    @Override
    public int getHeight() {
        return original.getHeight();
    }

    @Override
    public boolean extendedLevelsInChunkCache() {
        return original.extendedLevelsInChunkCache();
    }

    @Override
    public int isBlockProvidingPowerTo(int x, int y, int z, int side) {
        return withOffset(x, y, z, (xAct, yAct, zAct) -> original.isBlockProvidingPowerTo(xAct, yAct, zAct, side));
    }

    public static <T> T withOffset(AbstractBlockRenderingHandler.BlockContext ctx, Geometry.Int3 modded, Geometry.Int3 target, Supplier<T> func) {
        IBlockAccess original = ctx.world;
        ctx.world = new OffsetBlockAccess(original, ctx.x + modded.x, ctx.y + modded.y, ctx.z + modded.z, ctx.x + target.x, ctx.y + target.y, ctx.z + target.z);
        renderBlocks().blockAccess = ctx.world;
        T result = func.get();
        ctx.world = original;
        renderBlocks().blockAccess = original;
        return result;
    }

    public static void withOffset(AbstractBlockRenderingHandler.BlockContext ctx, Geometry.Int3 modded, Geometry.Int3 target, Runnable func) {
        withOffset(ctx, modded, target, () -> {
            func.run();
            return null;
        });
    }
}
