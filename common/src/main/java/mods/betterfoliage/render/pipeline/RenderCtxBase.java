package mods.betterfoliage.render.pipeline;

import com.mojang.blaze3d.vertex.PoseStack;
import mods.betterfoliage.chunk.BlockContext;
import mods.betterfoliage.model.HalfBaked.HalfBakedQuad;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.render.lighting.VanillaVertexLighter.VanillaFullBlockLighting;
import mods.betterfoliage.render.lighting.VanillaVertexLighter.VanillaQuadLighting;
import mods.betterfoliage.render.lighting.VanillaVertexLighter;
import mods.betterfoliage.util.Geometry;
import mods.betterfoliage.util.Geometry.Int3;
import net.minecraft.world.level.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.ColorResolver;

import net.minecraft.util.RandomSource;
import java.util.function.Function;

public abstract class RenderCtxBase implements BlockContext.BlockCtx {

    protected final BlockContext.BlockCtx blockCtx;
    public final PoseStack matrixStack;
    public boolean checkSides;
    public final RandomSource random;

    public boolean hasRendered = false;
    public Object modelRenderData = null;

    public VanillaVertexLighter vertexLighter = VanillaFullBlockLighting.INSTANCE;
    protected final VanillaQuadLighting lightingData;

    public static final ThreadLocal<VanillaQuadLighting> lightingDataLocal =
            ThreadLocal.withInitial(new java.util.function.Supplier<VanillaQuadLighting>() {
                @Override
                public VanillaQuadLighting get() {
                    return new VanillaQuadLighting();
                }
            });
    public static final ThreadLocal<Object> specialRenderData = new ThreadLocal<Object>();

    protected RenderCtxBase(
            BlockContext.BlockCtx blockCtx,
            PoseStack matrixStack,
            boolean checkSides,
            RandomSource random) {
        this.blockCtx = blockCtx;
        this.matrixStack = matrixStack;
        this.checkSides = checkSides;
        this.random = random;
        this.lightingData = lightingDataLocal.get();
        this.lightingData.getCalc().reset(this);
        this.lightingData.setBlockColors(Minecraft.getInstance().getBlockColors());
    }

    public abstract void renderQuad(HalfBakedQuad quad);

    public <T> boolean withRenderData(Class<T> type, Function<T, Boolean> renderFunc) {
        if (!type.isInstance(modelRenderData)) {
            return false;
        }
        return renderFunc.apply(type.cast(modelRenderData));
    }

    public boolean shouldRender(Direction side) {
        return side == null || !checkSides || Block.shouldRenderFace(getState(), getWorld(), getPos(), side, getPos().relative(side));
    }

    public void renderQuads(Iterable<HalfBakedQuad> quads) {
        for (HalfBakedQuad quad : quads) {
            if (shouldRender(quad.raw.face)) {
                renderQuad(quad);
                hasRendered = true;
            }
        }
    }

    public void renderMasquerade(Int3 offset, Runnable func) {
        lightingData.getCalc().blockPos = Geometry.plus(lightingData.getCalc().blockPos, offset);
        func.run();
        lightingData.getCalc().blockPos = getPos();
    }

    public static void reset(
            BlockAndTintGetter chunkRenderCache,
            BlockRenderDispatcher blockRendererDispatcher,
            BlockPos pos,
            RandomSource random) {
        BlockContext.BasicBlockCtx blockCtx = new BlockContext.BasicBlockCtx(chunkRenderCache, pos);
        net.minecraft.client.resources.model.BakedModel model =
                blockRendererDispatcher.getBlockModelShaper().getBlockModel(blockCtx.getState());
        random.setSeed(blockCtx.getSeed());
        Object data = model instanceof SpecialRenderModel
                ? ((SpecialRenderModel) model).prepare(blockCtx, random)
                : null;
        specialRenderData.set(data);
    }

    @Override
    public BlockAndTintGetter getWorld() {
        return blockCtx.getWorld();
    }

    @Override
    public BlockPos getPos() {
        return blockCtx.getPos();
    }

    @Override
    public long getSeed() {
        return blockCtx.getSeed();
    }

    @Override
    public BlockContext.BlockCtx offset(Direction dir) {
        return blockCtx.offset(dir);
    }

    @Override
    public BlockContext.BlockCtx offset(Int3 offset) {
        return blockCtx.offset(offset);
    }

    @Override
    public net.minecraft.world.level.block.state.BlockState getState() {
        return blockCtx.getState();
    }

    @Override
    public net.minecraft.world.level.block.state.BlockState state(Int3 offset) {
        return blockCtx.state(offset);
    }

    @Override
    public net.minecraft.world.level.block.state.BlockState state(Direction dir) {
        return blockCtx.state(dir);
    }

    @Override
    public boolean isAir(Int3 offset) {
        return blockCtx.isAir(offset);
    }

    @Override
    public boolean isAir(Direction dir) {
        return blockCtx.isAir(dir);
    }

    @Override
    public net.minecraft.core.Holder<Biome> getBiome() {
        return blockCtx.getBiome();
    }

    @Override
    public boolean isFullBlock() {
        return blockCtx.isFullBlock();
    }

    @Override
    public boolean isNeighborSturdy(Direction dir) {
        return blockCtx.isNeighborSturdy(dir);
    }

    @Override
    public boolean shouldSideBeRendered(Direction side) {
        return blockCtx.shouldSideBeRendered(side);
    }

    @Override
    public int semiRandom(int seed) {
        return blockCtx.semiRandom(seed);
    }

    @Override
    public Integer[] semiRandomArray(int num) {
        return blockCtx.semiRandomArray(num);
    }

    @Override
    public int color(ColorResolver resolver) {
        return blockCtx.color(resolver);
    }
}