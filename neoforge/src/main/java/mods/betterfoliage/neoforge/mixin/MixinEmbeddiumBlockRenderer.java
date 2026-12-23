package mods.betterfoliage.neoforge.mixin;

import mods.betterfoliage.neoforge.integration.EmbeddiumIntegration;
import org.embeddedt.embeddium.api.render.chunk.BlockRenderContext;
import org.embeddedt.embeddium.impl.render.chunk.compile.ChunkBuildBuffers;
import org.embeddedt.embeddium.impl.render.chunk.compile.pipeline.BlockRenderer;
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
