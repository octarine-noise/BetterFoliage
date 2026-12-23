package mods.betterfoliage.chunk;

import mods.betterfoliage.util.Geometry;
import mods.betterfoliage.util.Geometry.Int3;
import mods.betterfoliage.util.Random;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.LevelReader;
import mods.betterfoliage.mixin.RenderSectionRegionAccessor;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.ColorResolver;

public final class BlockContext {

    private BlockContext() {
    }

    public interface BlockCtx {
        BlockAndTintGetter getWorld();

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
            return getWorld().getBlockState(target).isAir();
        }

        default boolean isAir(Direction dir) {
            return isAir(Geometry.offset(dir));
        }

        default Holder<Biome> getBiome() {
            BlockAndTintGetter world = getWorld();
            if (world instanceof LevelReader) {
                return ((LevelReader) world).getBiome(getPos());
            }
            if (world instanceof RenderSectionRegion) {
                return ((RenderSectionRegionAccessor) world).betterfoliage$getLevel().getBiome(getPos());
            }
            ClientLevel level = Minecraft.getInstance().level;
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
            return Block.shouldRenderFace(getState(), getWorld().getBlockState(getPos().relative(side)), side);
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
        private final BlockAndTintGetter world;
        private final BlockPos pos;
        private final BlockState state;

        public BasicBlockCtx(BlockAndTintGetter world, BlockPos pos) {
            this.world = world;
            this.pos = pos;
            this.state = world.getBlockState(pos);
        }

        @Override
        public BlockAndTintGetter getWorld() {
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