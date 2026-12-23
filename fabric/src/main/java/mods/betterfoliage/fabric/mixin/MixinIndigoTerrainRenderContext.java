package mods.betterfoliage.fabric.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.render.pipeline.Layers;
import mods.betterfoliage.render.pipeline.RenderCtxVanilla;
import net.fabricmc.fabric.impl.client.indigo.renderer.render.AbstractTerrainRenderContext;
import net.fabricmc.fabric.impl.client.indigo.renderer.render.TerrainRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Indigo tesselates every block of a chunk itself and skips the vanilla block rendering, so neither the block
 * renderer hook nor the extra layer hook of the chunk compiler runs. Render all layers of our models here.
 */
@Mixin(value = TerrainRenderContext.class, remap = false)
public abstract class MixinIndigoTerrainRenderContext extends AbstractTerrainRenderContext {

    @Shadow private PoseStack matrixStack;

    @Unique
    private static final ThreadLocal<RandomSource> betterfoliage$random = ThreadLocal.withInitial(RandomSource::create);

    @Inject(method = "bufferModel", at = @At("HEAD"), cancellable = true)
    private void betterfoliage$onBufferModel(BlockStateModel model, BlockState state, BlockPos pos, CallbackInfo ci) {
        if (!(model instanceof SpecialRenderModel special)) return;

        RandomSource random = betterfoliage$random.get();
        long seed = state.getSeed(pos);
        boolean smooth = Minecraft.useAmbientOcclusion() && special.useAmbientOcclusion();
        ModelBlockRenderer renderer = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        List<ChunkSectionLayer> layers = new ArrayList<>(2);
        layers.add(ItemBlockRenderTypes.getChunkRenderType(state));
        layers.addAll(Layers.getExtraLayers(state));

        matrixStack.pushPose();
        try {
            matrixStack.translate(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
            var offset = state.getOffset(pos);
            matrixStack.translate(offset.x, offset.y, offset.z);
            for (ChunkSectionLayer layer : layers) {
                random.setSeed(seed);
                RenderCtxVanilla.render(
                        renderer, blockInfo.blockView, special, state, pos, matrixStack, getVertexConsumer(layer),
                        true, random, seed, OverlayTexture.NO_OVERLAY, smooth, layer
                );
            }
        } finally {
            matrixStack.popPose();
        }
        ci.cancel();
    }
}
