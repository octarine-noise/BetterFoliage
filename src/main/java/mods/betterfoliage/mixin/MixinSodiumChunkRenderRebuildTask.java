package mods.betterfoliage.mixin;

import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import me.jellysquid.mods.sodium.client.render.chunk.compile.buffers.ChunkModelBuffers;
import me.jellysquid.mods.sodium.client.render.chunk.tasks.ChunkRenderRebuildTask;
import me.jellysquid.mods.sodium.client.render.pipeline.BlockRenderer;
import me.jellysquid.mods.sodium.client.render.pipeline.context.ChunkRenderCacheLocal;
import me.jellysquid.mods.sodium.client.util.task.CancellationSource;
import mods.betterfoliage.integration.SodiumIntegration;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Sodium equivalent of {@link MixinVanillaChunkRendererDispatcher}: prepares the render data of every block
 * before it is rendered, and renders Better Foliage models in place of Sodium.
 */
@Mixin(value = ChunkRenderRebuildTask.class, remap = false)
public class MixinSodiumChunkRenderRebuildTask {

    private static final String setPos = "Lnet/minecraft/core/BlockPos$MutableBlockPos;set(III)Lnet/minecraft/core/BlockPos$MutableBlockPos;";
    private static final String renderModel = "Lme/jellysquid/mods/sodium/client/render/pipeline/BlockRenderer;renderModel(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/client/resources/model/BakedModel;Lme/jellysquid/mods/sodium/client/render/chunk/compile/buffers/ChunkModelBuffers;ZJ)Z";

    @Redirect(method = "performBuild", at = @At(value = "INVOKE", target = setPos, ordinal = 0, remap = true))
    BlockPos.MutableBlockPos onSetBlockPos(
            BlockPos.MutableBlockPos pos, int x, int y, int z,
            ChunkRenderCacheLocal cache, ChunkBuildBuffers buffers, CancellationSource cancellationSource
    ) {
        pos.set(x, y, z);
        SodiumIntegration.prepareBlock(cache.getWorldSlice(), pos, buffers);
        return pos;
    }

    @Redirect(method = "performBuild", at = @At(value = "INVOKE", target = renderModel, remap = true))
    boolean onRenderModel(
            BlockRenderer renderer, BlockAndTintGetter world, BlockState state, BlockPos pos, BakedModel model,
            ChunkModelBuffers buffers, boolean cull, long seed
    ) {
        if (SodiumIntegration.renderModel(world, state, pos, model, buffers, cull, seed)) {
            return true;
        }
        return renderer.renderModel(world, state, pos, model, buffers, cull, seed);
    }
}
