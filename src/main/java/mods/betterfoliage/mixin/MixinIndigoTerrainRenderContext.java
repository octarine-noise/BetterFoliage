package mods.betterfoliage.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.render.pipeline.RenderCtxVanilla;
import net.fabricmc.fabric.impl.client.indigo.renderer.render.ChunkRenderInfo;
import net.fabricmc.fabric.impl.client.indigo.renderer.render.TerrainBlockRenderInfo;
import net.fabricmc.fabric.impl.client.indigo.renderer.render.TerrainRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Random;

/**
 * Indigo (the Fabric API renderer) tesselates every block of a chunk itself by default, so the vanilla
 * block renderer hooks never see the block's own layer. Render our models through the vanilla pipeline instead.
 */
@Mixin(value = TerrainRenderContext.class, remap = false)
public abstract class MixinIndigoTerrainRenderContext {

    @Shadow @Final private TerrainBlockRenderInfo blockInfo;
    @Shadow @Final private ChunkRenderInfo chunkInfo;

    @Unique
    private static final ThreadLocal<Random> betterfoliage$random = ThreadLocal.withInitial(Random::new);

    @Inject(method = "tesselateBlock", at = @At("HEAD"), cancellable = true)
    private void onTesselateBlock(BlockState state, BlockPos pos, BakedModel model, PoseStack matrixStack, CallbackInfoReturnable<Boolean> cir) {
        if (!(model instanceof SpecialRenderModel)) return;

        long seed = state.getSeed(pos);
        Random random = betterfoliage$random.get();
        random.setSeed(seed);
        boolean smooth = Minecraft.useAmbientOcclusion() && state.getLightEmission() == 0 && model.useAmbientOcclusion();
        RenderCtxVanilla.render(
                Minecraft.getInstance().getBlockRenderer().getModelRenderer(),
                blockInfo.blockView,
                (SpecialRenderModel) model,
                state,
                pos.immutable(),
                matrixStack,
                chunkInfo.getInitializedBuffer(ItemBlockRenderTypes.getChunkRenderType(state)),
                true,
                random,
                seed,
                OverlayTexture.NO_OVERLAY,
                smooth
        );
        cir.setReturnValue(false);
    }
}
