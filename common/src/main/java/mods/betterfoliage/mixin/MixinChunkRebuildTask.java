package mods.betterfoliage.mixin;

import mods.betterfoliage.render.pipeline.RenderCtxBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Prepares the render data of Better Foliage models when the vanilla chunk builder starts on a block.
 */
@Mixin(targets = "net.minecraft.client.renderer.chunk.ChunkRenderDispatcher$RenderChunk$RebuildTask")
public class MixinChunkRebuildTask {

    @Unique
    private static final ThreadLocal<RandomSource> betterfoliage$random = ThreadLocal.withInitial(RandomSource::create);

    @Redirect(
            method = "compile",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/chunk/RenderChunkRegion;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;",
                    ordinal = 0
            )
    )
    private BlockState onStartBlockRender(RenderChunkRegion region, BlockPos pos) {
        RenderCtxBase.reset(region, Minecraft.getInstance().getBlockRenderer(), pos.immutable(), betterfoliage$random.get());
        return region.getBlockState(pos);
    }
}
