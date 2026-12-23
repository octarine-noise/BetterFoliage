package mods.betterfoliage.render.pipeline;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.minecraft.util.RandomSource;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class Layers {

    public static final ChunkSectionLayer tufts = ChunkSectionLayer.CUTOUT;
    public static final ChunkSectionLayer connectedGrass = ChunkSectionLayer.SOLID;
    public static final ChunkSectionLayer connectedDirt = ChunkSectionLayer.CUTOUT;
    public static final ChunkSectionLayer coral = ChunkSectionLayer.CUTOUT;

    private static final Set<Block> extendedBlocks = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private static final ThreadLocal<ChunkSectionLayer> currentLayer = new ThreadLocal<>();

    private static final ThreadLocal<RandomSource> extraLayerRandom = ThreadLocal.withInitial(RandomSource::create);

    private static final ThreadLocal<List<BlockModelPart>> extraLayerParts = ThreadLocal.withInitial(ArrayList::new);

    private Layers() {}

    public static void extendLayers(Block block) {
        extendedBlocks.add(block);
    }

    public static boolean isOriginalLayer(BlockState state, ChunkSectionLayer layer) {
        return ItemBlockRenderTypes.getChunkRenderType(state) == layer;
    }

    public static ChunkSectionLayer getCurrentLayer(BlockState state) {
        ChunkSectionLayer layer = currentLayer.get();
        return layer != null ? layer : ItemBlockRenderTypes.getChunkRenderType(state);
    }

    public static <T> T withLayer(ChunkSectionLayer layer, Supplier<T> func) {
        ChunkSectionLayer previous = currentLayer.get();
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

    public static List<ChunkSectionLayer> getExtraLayers(BlockState state) {
        Object data = RenderCtxBase.specialRenderData.get();
        if (!(data instanceof SpecialRenderData) || !extendedBlocks.contains(state.getBlock())) {
            return Collections.emptyList();
        }
        ChunkSectionLayer ownLayer = ItemBlockRenderTypes.getChunkRenderType(state);
        List<ChunkSectionLayer> result = new ArrayList<>(1);
        for (ChunkSectionLayer layer : ChunkSectionLayer.values()) {
            if (layer != ChunkSectionLayer.TRIPWIRE && layer != ownLayer
                    && ((SpecialRenderData) data).canRenderInLayer(layer)) {
                result.add(layer);
            }
        }
        return result;
    }

    public static void renderExtraLayers(
            BlockAndTintGetter region,
            BlockPos pos,
            Map<ChunkSectionLayer, BufferBuilder> startedLayers,
            SectionBufferBuilderPack buffers
    ) {
        BlockState state = region.getBlockState(pos);
        List<ChunkSectionLayer> extraLayers = getExtraLayers(state);
        if (extraLayers.isEmpty()) return;

        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        RandomSource random = extraLayerRandom.get();
        for (ChunkSectionLayer layer : extraLayers) {
            BufferBuilder buffer = startedLayers.computeIfAbsent(layer, key ->
                    new BufferBuilder(buffers.buffer(key), VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK));
            PoseStack poseStack = new PoseStack();
            poseStack.translate(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
            random.setSeed(state.getSeed(pos));
            List<BlockModelPart> parts = extraLayerParts.get();
            parts.clear();
            dispatcher.getBlockModel(state).collectParts(random, parts);
            withLayer(layer, () -> {
                dispatcher.renderBatched(state, pos, region, poseStack, buffer, true, parts);
                return null;
            });
        }
    }
}
