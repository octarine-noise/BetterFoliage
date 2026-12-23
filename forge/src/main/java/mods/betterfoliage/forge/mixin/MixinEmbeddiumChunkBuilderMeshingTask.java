package mods.betterfoliage.forge.mixin;

import me.jellysquid.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask;
import mods.betterfoliage.forge.integration.EmbeddiumIntegration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ChunkBuilderMeshingTask.class, remap = false)
public class MixinEmbeddiumChunkBuilderMeshingTask {

    @Inject(method = "execute", at = @At("HEAD"))
    private void betterfoliage$onExecute(CallbackInfoReturnable<?> cir) {
        EmbeddiumIntegration.onStartChunkBuild();
    }
}
