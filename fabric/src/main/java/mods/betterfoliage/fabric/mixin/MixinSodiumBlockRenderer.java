package mods.betterfoliage.fabric.mixin;

import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderContext;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer;
import mods.betterfoliage.fabric.integration.SodiumIntegration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BlockRenderer.class, remap = false)
public class MixinSodiumBlockRenderer {

    @Inject(method = "renderModel", at = @At("HEAD"), cancellable = true)
    private void betterfoliage$onRenderModel(BlockRenderContext ctx, ChunkBuildBuffers buffers, CallbackInfo ci) {
        if (SodiumIntegration.renderModel(ctx, buffers)) {
            ci.cancel();
        }
    }
}
