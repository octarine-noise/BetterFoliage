package mods.octarinecore.client.render;

import mods.betterfoliage.client.render.Utils;
import mods.octarinecore.common.Geometry;
import mods.octarinecore.client.resource.ResourceHandler;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.color.BlockColors;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.biome.Biome;

import java.util.concurrent.Callable;
import java.util.function.Predicate;

public abstract class AbstractBlockRenderingHandler extends ResourceHandler {

    private static final mods.octarinecore.Utils.ThreadLocalDelegate<BlockContext> blockContextDelegate =
        new mods.octarinecore.Utils.ThreadLocalDelegate<BlockContext>(new Callable<BlockContext>() {
            @Override
            public BlockContext call() {
                return new BlockContext();
            }
        });

    private static final mods.octarinecore.Utils.ThreadLocalDelegate<ModelRenderer> modelRendererDelegate =
        new mods.octarinecore.Utils.ThreadLocalDelegate<ModelRenderer>(new Callable<ModelRenderer>() {
            @Override
            public ModelRenderer call() {
                return new ModelRenderer();
            }
        });

    public static final ThreadLocal<BlockColors> blockColors = new ThreadLocal<BlockColors>();

    public static BlockContext blockContext() {
        return blockContextDelegate.get();
    }

    public static ModelRenderer modelRenderer() {
        return modelRendererDelegate.get();
    }

    public AbstractBlockRenderingHandler(String modId) {
        super(modId);
    }

    public boolean addToCutout() {
        return true;
    }

    public boolean addToTranslucent() {
        return false;
    }

    public abstract boolean isEligible(BlockContext ctx);

    public abstract boolean render(BlockContext ctx, BlockRendererDispatcher dispatcher, BufferBuilder renderer, BlockRenderLayer layer);

    public boolean renderWorldBlockBase(BlockContext ctx, BlockRendererDispatcher dispatcher, BufferBuilder renderer, BlockRenderLayer layer) {
        IBlockState state = ctx.blockState(Geometry.Int3.zero);
        if (layer == null || Utils.canRenderInLayer(state, layer) || (Utils.canRenderInCutout(state) && Utils.isCutout(layer))) {
            return dispatcher.renderBlock(state, ctx.pos, ctx.world, renderer);
        }
        return false;
    }

    public static class BlockData {
        public final IBlockState state;
        public final int color;
        public final int brightness;

        public BlockData(IBlockState state, int color, int brightness) {
            this.state = state;
            this.color = color;
            this.brightness = brightness;
        }
    }

    public static class BlockContext {
        public IBlockAccess world;
        public BlockPos pos = BlockPos.ORIGIN;
        private final BlockPos.MutableBlockPos scratch = new BlockPos.MutableBlockPos();
        private BlockData cachedData;
        private Integer cachedBiomeId;

        public BlockContext() {}

        public BlockContext(IBlockAccess world, BlockPos pos) {
            this.world = world;
            this.pos = pos;
        }

        public void set(IBlockAccess world, BlockPos pos) {
            this.world = world;
            this.pos = pos;
            this.cachedData = null;
            this.cachedBiomeId = null;
        }

        public Block block() {
            return block(Geometry.Int3.zero);
        }

        public Block block(Geometry.Int3 offset) {
            return blockState(offset).getBlock();
        }

        private BlockPos posAt(Geometry.Int3 offset) {
            if (offset.x == 0 && offset.y == 0 && offset.z == 0) return pos;
            return scratch.setPos(pos.getX() + offset.x, pos.getY() + offset.y, pos.getZ() + offset.z);
        }

        public IBlockState blockState(Geometry.Int3 offset) {
            return world.getBlockState(posAt(offset));
        }

        public BlockData blockData(Geometry.Int3 offset) {
            if (offset.x == 0 && offset.y == 0 && offset.z == 0) {
                if (cachedData == null) cachedData = computeBlockData(pos);
                return cachedData;
            }
            return computeBlockData(posAt(offset));
        }

        private BlockData computeBlockData(BlockPos worldPos) {
            IBlockState state = world.getBlockState(worldPos);
            return new BlockData(
                state,
                Minecraft.getMinecraft().getBlockColors().colorMultiplier(state, world, worldPos, 0),
                state.getBlock().getPackedLightmapCoords(state, world, worldPos)
            );
        }

        public int biomeId() {
            if (cachedBiomeId == null) cachedBiomeId = Biome.getIdForBiome(world.getBiome(pos));
            return cachedBiomeId;
        }

        public Geometry.Double3 blockCenter() {
            return new Geometry.Double3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        }

        public Geometry.Double3 chunkBase() {
            int cX = pos.getX() >= 0 ? pos.getX() / 16 : (pos.getX() + 1) / 16 - 1;
            int cY = pos.getY() / 16;
            int cZ = pos.getZ() >= 0 ? pos.getZ() / 16 : (pos.getZ() + 1) / 16 - 1;
            return new Geometry.Double3(cX * 16.0, cY * 16.0, cZ * 16.0);
        }

        public boolean isSurroundedBy(Predicate<IBlockState> predicate) {
            for (Geometry.Int3 offset : Geometry.forgeDirOffsets) {
                if (!predicate.test(blockState(offset))) return false;
            }
            return true;
        }

        public int random(int seed) {
            return mods.octarinecore.Utils.semiRandom(pos.getX(), pos.getY(), pos.getZ(), seed);
        }

        public int[] semiRandomArray(int num) {
            int[] result = new int[num];
            for (int i = 0; i < num; i++) result[i] = random(i);
            return result;
        }

        public int cameraDistance() {
            net.minecraft.entity.Entity camera = Minecraft.getMinecraft().getRenderViewEntity();
            if (camera == null) return 0;
            return Math.abs(pos.getX() - MathHelper.floor(camera.posX))
                + Math.abs(pos.getY() - MathHelper.floor(camera.posY))
                + Math.abs(pos.getZ() - MathHelper.floor(camera.posZ));
        }
    }
}
