package mods.betterfoliage.mixin;

import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import me.jellysquid.mods.sodium.client.render.chunk.compile.buffers.ChunkModelBuffers;
import me.jellysquid.mods.sodium.client.render.chunk.tasks.ChunkRenderRebuildTask;
import me.jellysquid.mods.sodium.client.render.pipeline.BlockRenderer;
import me.jellysquid.mods.sodium.client.render.pipeline.context.ChunkRenderCacheLocal;
import me.jellysquid.mods.sodium.client.util.task.CancellationSource;
import mods.betterfoliage.integration.RubidiumIntegration;
import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraftforge.client.model.data.IModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Rubidium equivalent of {@link MixinVanillaChunkRendererDispatcher}: prepares the render data of every block
 * before Rubidium asks which layers it renders in, and renders Better Foliage models in place of Rubidium.
 */
@Mixin(value = ChunkRenderRebuildTask.class, remap = false)
public class MixinRubidiumChunkRenderRebuildTask {

    private static final String setPos = "Lnet/minecraft/util/math/BlockPos$Mutable;set(III)Lnet/minecraft/util/math/BlockPos$Mutable;";
    private static final String renderModel = "Lme/jellysquid/mods/sodium/client/render/pipeline/BlockRenderer;renderModel(Lnet/minecraft/world/IBlockDisplayReader;Lnet/minecraft/block/BlockState;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/client/renderer/model/IBakedModel;Lme/jellysquid/mods/sodium/client/render/chunk/compile/buffers/ChunkModelBuffers;ZJLnet/minecraftforge/client/model/data/IModelData;)Z";

    @Redirect(method = "performBuild", at = @At(value = "INVOKE", target = setPos, ordinal = 0, remap = true))
    BlockPos.Mutable onSetBlockPos(
            BlockPos.Mutable pos, int x, int y, int z,
            ChunkRenderCacheLocal cache, ChunkBuildBuffers buffers, CancellationSource cancellationSource
    ) {
        pos.set(x, y, z);
        RubidiumIntegration.prepareBlock(cache.getWorldSlice(), pos, buffers);
        return pos;
    }

    @Redirect(method = "performBuild", at = @At(value = "INVOKE", target = renderModel))
    boolean onRenderModel(
            BlockRenderer renderer, IBlockDisplayReader world, BlockState state, BlockPos pos, IBakedModel model,
            ChunkModelBuffers buffers, boolean cull, long seed, IModelData modelData
    ) {
        if (RubidiumIntegration.renderModel(world, state, pos, model, buffers, seed, modelData)) {
            return true;
        }
        return renderer.renderModel(world, state, pos, model, buffers, cull, seed, modelData);
    }
}
