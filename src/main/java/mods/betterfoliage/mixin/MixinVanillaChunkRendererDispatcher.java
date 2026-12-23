package mods.betterfoliage.mixin;

import mods.betterfoliage.render.pipeline.Layers;
import mods.betterfoliage.render.pipeline.RenderCtxBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ChunkBufferBuilderPack;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Random;
import java.util.Set;

@Mixin(targets = "net.minecraft.client.renderer.chunk.ChunkRenderDispatcher$RenderChunk$RebuildTask")
public class MixinVanillaChunkRendererDispatcher {

    private static final String compile = "Lnet/minecraft/client/renderer/chunk/ChunkRenderDispatcher$RenderChunk$RebuildTask;compile(FFFLnet/minecraft/client/renderer/chunk/ChunkRenderDispatcher$CompiledChunk;Lnet/minecraft/client/renderer/ChunkBufferBuilderPack;)Ljava/util/Set;";
    private static final String getBlockState = "Lnet/minecraft/client/renderer/chunk/RenderChunkRegion;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;";
    private static final String popPose = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V";

    @Unique
    private static final ThreadLocal<Random> betterfoliage$random = ThreadLocal.withInitial(Random::new);

    @Unique
    private RenderChunkRegion betterfoliage$region;

    @Unique
    private BlockPos betterfoliage$pos;

    @Redirect(method = compile, at = @At(value = "INVOKE", target = getBlockState))
    BlockState onStartBlockRender(RenderChunkRegion region, BlockPos pos) {
        BlockPos immutablePos = pos.immutable();
        betterfoliage$region = region;
        betterfoliage$pos = immutablePos;
        RenderCtxBase.reset(region, Minecraft.getInstance().getBlockRenderer(), immutablePos, betterfoliage$random.get());
        return region.getBlockState(pos);
    }

    /**
     * The vanilla chunk builder renders every block in a single layer, render the ones that need more here.
     */
    @Inject(method = compile, at = @At(value = "INVOKE", target = popPose))
    void onEndBlockRender(
            float x, float y, float z,
            ChunkRenderDispatcher.CompiledChunk compiledChunk, ChunkBufferBuilderPack buffers,
            CallbackInfoReturnable<Set<?>> cir
    ) {
        Layers.renderExtraLayers(betterfoliage$region, betterfoliage$pos, compiledChunk, buffers);
    }
}
