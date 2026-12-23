package mods.betterfoliage.chunk;

import mods.betterfoliage.util.Geometry;
import mods.betterfoliage.util.Geometry.Int3;
import mods.betterfoliage.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.ChunkRenderCache;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraft.world.IWorldReader;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.level.ColorResolver;

public final class BlockContext {

    private BlockContext() {
    }

    public interface BlockCtx {
        IBlockDisplayReader getWorld();

        BlockPos getPos();

        default long getSeed() {
            return getState().getSeed(getPos());
        }

        default BlockCtx offset(Direction dir) {
            return offset(Geometry.offset(dir));
        }

        BlockCtx offset(Int3 offset);

        default BlockState getState() {
            return getWorld().getBlockState(getPos());
        }

        default BlockState state(Int3 offset) {
            return getWorld().getBlockState(Geometry.plus(getPos(), offset));
        }

        default BlockState state(Direction dir) {
            return state(Geometry.offset(dir));
        }

        default boolean isAir(Int3 offset) {
            BlockPos target = Geometry.plus(getPos(), offset);
            return getWorld().getBlockState(target).isAir(getWorld(), target);
        }

        default boolean isAir(Direction dir) {
            return isAir(Geometry.offset(dir));
        }

        default Biome getBiome() {
            IBlockDisplayReader world = getWorld();
            if (world instanceof IWorldReader) {
                return ((IWorldReader) world).getBiome(getPos());
            }
            if (world instanceof ChunkRenderCache) {
                return ((ChunkRenderCache) world).level.getBiome(getPos());
            }
            ClientWorld level = Minecraft.getInstance().level;
            return level != null ? level.getBiome(getPos()) : null;
        }

        default boolean isFullBlock() {
            return getState().isCollisionShapeFullBlock(getWorld(), getPos());
        }

        default boolean isNeighborSturdy(Direction dir) {
            BlockCtx neighbor = offset(dir);
            return neighbor.getState().isFaceSturdy(neighbor.getWorld(), neighbor.getPos(), dir.getOpposite());
        }

        default boolean shouldSideBeRendered(Direction side) {
            return Block.shouldRenderFace(getState(), getWorld(), getPos(), side);
        }

        default int semiRandom(int seed) {
            return Random.semiRandom(getPos(), seed);
        }

        default Integer[] semiRandomArray(int num) {
            Integer[] result = new Integer[num];
            for (int i = 0; i < num; i++) {
                result[i] = semiRandom(i);
            }
            return result;
        }

        default int color(ColorResolver resolver) {
            return getWorld().getBlockTint(getPos(), resolver);
        }
    }

    public static final class BasicBlockCtx implements BlockCtx {
        private final IBlockDisplayReader world;
        private final BlockPos pos;
        private final BlockState state;

        public BasicBlockCtx(IBlockDisplayReader world, BlockPos pos) {
            this.world = world;
            this.pos = pos;
            this.state = world.getBlockState(pos);
        }

        @Override
        public IBlockDisplayReader getWorld() {
            return world;
        }

        @Override
        public BlockPos getPos() {
            return pos;
        }

        @Override
        public BlockState getState() {
            return state;
        }

        @Override
        public BlockCtx offset(Int3 offset) {
            return new BasicBlockCtx(world, Geometry.plus(pos, offset));
        }
    }
}