package mods.betterfoliage.fabric.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexSorting;
import mods.betterfoliage.render.pipeline.Layers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/**
 * The vanilla chunk builder renders every block in a single layer, render the ones that need more here.
 */
@Mixin(SectionCompiler.class)
public class MixinChunkRebuildTaskFabric {

    @Inject(method = "compile", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V", shift = At.Shift.AFTER))
    private void onEndBlockRender(
            SectionPos sectionPos, RenderChunkRegion region, VertexSorting vertexSorting, SectionBufferBuilderPack buffers,
            CallbackInfoReturnable<SectionCompiler.Results> cir,
            @Local(ordinal = 2) BlockPos pos,
            @Local Map<RenderType, BufferBuilder> startedLayers
    ) {
        Layers.renderExtraLayers(region, pos, startedLayers, buffers);
    }
}
