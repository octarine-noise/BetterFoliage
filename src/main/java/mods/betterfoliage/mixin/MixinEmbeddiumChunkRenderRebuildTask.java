package mods.betterfoliage.mixin;

import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import me.jellysquid.mods.sodium.client.render.chunk.tasks.ChunkRenderRebuildTask;
import me.jellysquid.mods.sodium.client.render.pipeline.context.ChunkRenderCacheLocal;
import me.jellysquid.mods.sodium.client.util.task.CancellationSource;
import mods.betterfoliage.integration.EmbeddiumIntegration;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Embeddium equivalent of {@link MixinVanillaChunkRendererDispatcher}: prepares the render data of every block
 * before Embeddium asks which layers it renders in.
 */
@Mixin(value = ChunkRenderRebuildTask.class, remap = false)
public class MixinEmbeddiumChunkRenderRebuildTask {

    private static final String setPos = "Lnet/minecraft/util/math/BlockPos$Mutable;set(III)Lnet/minecraft/util/math/BlockPos$Mutable;";

    @Redirect(method = "performBuild", at = @At(value = "INVOKE", target = setPos, ordinal = 0, remap = true))
    BlockPos.Mutable onSetBlockPos(
            BlockPos.Mutable pos, int x, int y, int z,
            ChunkRenderCacheLocal cache, ChunkBuildBuffers buffers, CancellationSource cancellationSource
    ) {
        pos.set(x, y, z);
        EmbeddiumIntegration.prepareBlock(cache.getLocalSlice(), pos, buffers);
        return pos;
    }
}
