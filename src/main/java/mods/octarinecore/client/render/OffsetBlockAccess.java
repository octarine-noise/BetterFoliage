package mods.octarinecore.client.render;

import mods.octarinecore.common.Geometry;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.Biome;

import java.util.concurrent.Callable;

public class OffsetBlockAccess implements IBlockAccess {

    public final IBlockAccess original;
    public final BlockPos modded;
    public final BlockPos target;

    public OffsetBlockAccess(IBlockAccess original, BlockPos modded, BlockPos target) {
        this.original = original;
        this.modded = modded;
        this.target = target;
    }

    public BlockPos actualPos(BlockPos pos) {
        if (pos != null && pos.getX() == modded.getX() && pos.getY() == modded.getY() && pos.getZ() == modded.getZ()) {
            return target;
        }
        return pos;
    }

    @Override
    public TileEntity getTileEntity(BlockPos pos) {
        return original.getTileEntity(actualPos(pos));
    }

    @Override
    public int getCombinedLight(BlockPos pos, int lightValue) {
        return original.getCombinedLight(actualPos(pos), lightValue);
    }

    @Override
    public IBlockState getBlockState(BlockPos pos) {
        return original.getBlockState(actualPos(pos));
    }

    @Override
    public boolean isAirBlock(BlockPos pos) {
        return original.isAirBlock(actualPos(pos));
    }

    @Override
    public Biome getBiome(BlockPos pos) {
        return original.getBiome(actualPos(pos));
    }

    @Override
    public int getStrongPower(BlockPos pos, EnumFacing direction) {
        return original.getStrongPower(actualPos(pos), direction);
    }

    @Override
    public WorldType getWorldType() {
        return original.getWorldType();
    }

    @Override
    public boolean isSideSolid(BlockPos pos, EnumFacing side, boolean _default) {
        return original.isSideSolid(actualPos(pos), side, _default);
    }

    public static <T> T withOffset(AbstractBlockRenderingHandler.BlockContext ctx, Geometry.Int3 modded, Geometry.Int3 target, Callable<T> func) {
        IBlockAccess original = ctx.world;
        ctx.world = new OffsetBlockAccess(original, Geometry.plus(ctx.pos, modded), Geometry.plus(ctx.pos, target));
        try {
            return func.call();
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            ctx.world = original;
        }
    }
}
