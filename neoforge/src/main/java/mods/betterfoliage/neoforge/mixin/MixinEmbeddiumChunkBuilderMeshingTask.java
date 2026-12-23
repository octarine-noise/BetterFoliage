package mods.betterfoliage.neoforge.mixin;

import mods.betterfoliage.neoforge.integration.EmbeddiumIntegration;
import org.embeddedt.embeddium.impl.render.chunk.compile.ChunkBuildOutput;
import org.embeddedt.embeddium.impl.render.chunk.compile.tasks.ChunkBuilderMeshingTask;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ChunkBuilderMeshingTask.class, remap = false)
public class MixinEmbeddiumChunkBuilderMeshingTask {

    @Inject(
            method = "execute(Lorg/embeddedt/embeddium/impl/render/chunk/compile/ChunkBuildContext;Lorg/embeddedt/embeddium/impl/util/task/CancellationToken;)Lorg/embeddedt/embeddium/impl/render/chunk/compile/ChunkBuildOutput;",
            at = @At("HEAD")
    )
    private void betterfoliage$onExecute(CallbackInfoReturnable<ChunkBuildOutput> cir) {
        EmbeddiumIntegration.onStartChunkBuild();
    }
}
