package mods.betterfoliage.forge.mixin;

import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderContext;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer;
import mods.betterfoliage.forge.integration.EmbeddiumIntegration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BlockRenderer.class, remap = false)
public class MixinEmbeddiumBlockRenderer {

    @Inject(method = "renderModel", at = @At("HEAD"), cancellable = true)
    private void betterfoliage$onRenderModel(BlockRenderContext ctx, ChunkBuildBuffers buffers, CallbackInfo ci) {
        if (EmbeddiumIntegration.renderModel(ctx, buffers)) {
            ci.cancel();
        }
    }
}
