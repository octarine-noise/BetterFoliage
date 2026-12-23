package mods.betterfoliage.fabric.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import net.fabricmc.fabric.impl.client.indigo.renderer.render.AbstractBlockRenderContext;
import net.fabricmc.fabric.impl.client.indigo.renderer.render.TerrainRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Indigo (the Fabric API renderer) tesselates every block of a chunk itself by default, so the vanilla
 * block renderer hooks never see the block's own layer. Render our models through the vanilla pipeline instead.
 */
@Mixin(value = TerrainRenderContext.class, remap = false)
public abstract class MixinIndigoTerrainRenderContext extends AbstractBlockRenderContext {

    @Unique
    private static final ThreadLocal<RandomSource> betterfoliage$random = ThreadLocal.withInitial(RandomSource::create);

    @Inject(method = "tessellateBlock", at = @At("HEAD"), cancellable = true)
    private void betterfoliage$onTessellateBlock(BlockState state, BlockPos pos, BakedModel model, PoseStack poseStack, CallbackInfo ci) {
        if (!(model instanceof SpecialRenderModel)) return;

        RandomSource random = betterfoliage$random.get();
        random.setSeed(state.getSeed(pos));
        Minecraft.getInstance().getBlockRenderer().renderBatched(
                state, pos, blockInfo.blockView, poseStack,
                getVertexConsumer(ItemBlockRenderTypes.getChunkRenderType(state)),
                true, random
        );
        ci.cancel();
    }
}
