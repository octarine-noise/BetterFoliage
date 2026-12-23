package mods.betterfoliage.render.pipeline;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ChunkBufferBuilderPack;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class Layers {

    public static final RenderType tufts = RenderType.cutout();
    public static final RenderType connectedGrass = RenderType.solid();
    public static final RenderType connectedDirt = RenderType.cutoutMipped();
    public static final RenderType coral = RenderType.cutoutMipped();

    /** Blocks that may render in additional layers, as decided per position by their {@link SpecialRenderData} */
    private static final Set<Block> extendedBlocks = Collections.newSetFromMap(new ConcurrentHashMap<>());

    /** Layer currently being rendered by the chunk builder, if it is not the block's own layer */
    private static final ThreadLocal<RenderType> currentLayer = new ThreadLocal<>();

    private static final ThreadLocal<Random> extraLayerRandom = ThreadLocal.withInitial(Random::new);

    private Layers() {}

    public static void extendLayers(Block block) {
        extendedBlocks.add(block);
    }

    /** @return true if the block renders in the given layer without Better Foliage */
    public static boolean isOriginalLayer(BlockState state, RenderType layer) {
        return ItemBlockRenderTypes.getChunkRenderType(state) == layer;
    }

    public static RenderType getCurrentLayer(BlockState state) {
        RenderType layer = currentLayer.get();
        return layer != null ? layer : ItemBlockRenderTypes.getChunkRenderType(state);
    }

    public static <T> T withLayer(RenderType layer, Supplier<T> func) {
        RenderType previous = currentLayer.get();
        currentLayer.set(layer);
        try {
            return func.get();
        } finally {
            if (previous == null) {
                currentLayer.remove();
            } else {
                currentLayer.set(previous);
            }
        }
    }

    /**
     * @return the layers other than its own that the block at the position being rendered has to be drawn in
     */
    public static List<RenderType> getExtraLayers(BlockState state) {
        Object data = RenderCtxBase.specialRenderData.get();
        if (!(data instanceof SpecialRenderData) || !extendedBlocks.contains(state.getBlock())) {
            return Collections.emptyList();
        }
        RenderType ownLayer = ItemBlockRenderTypes.getChunkRenderType(state);
        List<RenderType> result = new ArrayList<>(1);
        for (RenderType layer : RenderType.chunkBufferLayers()) {
            if (layer != ownLayer && ((SpecialRenderData) data).canRenderInLayer(layer)) {
                result.add(layer);
            }
        }
        return result;
    }

    /**
     * Renders the block into the extra layers it needs when it is rebuilt by the vanilla chunk builder, which
     * only renders every block in a single layer.
     */
    public static void renderExtraLayers(
            BlockAndTintGetter region,
            BlockPos pos,
            ChunkRenderDispatcher.CompiledChunk compiledChunk,
            ChunkBufferBuilderPack buffers
    ) {
        BlockState state = region.getBlockState(pos);
        List<RenderType> extraLayers = getExtraLayers(state);
        if (extraLayers.isEmpty()) return;

        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        for (RenderType layer : extraLayers) {
            BufferBuilder buffer = buffers.builder(layer);
            if (compiledChunk.hasLayer.add(layer)) {
                buffer.begin(7, DefaultVertexFormat.BLOCK);
            }
            PoseStack poseStack = new PoseStack();
            poseStack.translate(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
            boolean rendered = withLayer(layer, () ->
                    dispatcher.renderBatched(state, pos, region, poseStack, buffer, true, extraLayerRandom.get()));
            if (rendered) {
                compiledChunk.isCompletelyEmpty = false;
                compiledChunk.hasBlocks.add(layer);
            }
        }
    }
}
