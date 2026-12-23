package mods.betterfoliage.fabric.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import mods.betterfoliage.render.pipeline.Layers;
import net.minecraft.client.renderer.ChunkBufferBuilderPack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/**
 * The vanilla chunk builder renders every block in a single layer, render the ones that need more here.
 */
@Mixin(targets = "net.minecraft.client.renderer.chunk.ChunkRenderDispatcher$RenderChunk$RebuildTask")
public class MixinChunkRebuildTaskFabric {

    @Inject(method = "compile", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V", shift = At.Shift.AFTER))
    private void onEndBlockRender(
            float x, float y, float z, ChunkBufferBuilderPack buffers, CallbackInfoReturnable<?> cir,
            @Local RenderChunkRegion region,
            @Local(ordinal = 2) BlockPos pos,
            @Local Set<RenderType> startedLayers
    ) {
        Layers.renderExtraLayers(region, pos, startedLayers, buffers);
    }
}
