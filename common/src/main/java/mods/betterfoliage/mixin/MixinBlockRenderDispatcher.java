package mods.betterfoliage.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.render.pipeline.Layers;
import mods.betterfoliage.render.pipeline.RenderCtxVanilla;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(BlockRenderDispatcher.class)
public class MixinBlockRenderDispatcher {

    @Unique
    private static final ThreadLocal<RandomSource> betterfoliage$random = ThreadLocal.withInitial(RandomSource::create);

    @Inject(method = "renderBatched(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/BlockAndTintGetter;Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZLjava/util/List;)V", at = @At("HEAD"), cancellable = true)
    private void betterfoliage$onRenderBatched(
            BlockState state,
            BlockPos pos,
            BlockAndTintGetter level,
            PoseStack poseStack,
            VertexConsumer consumer,
            boolean checkSides,
            List<BlockModelPart> parts,
            CallbackInfo ci
    ) {
        BlockStateModel model = ((BlockRenderDispatcher) (Object) this).getBlockModel(state);
        if (!(model instanceof SpecialRenderModel special)) {
            return;
        }
        RandomSource random = betterfoliage$random.get();
        long seed = state.getSeed(pos);
        random.setSeed(seed);
        boolean smooth = Minecraft.useAmbientOcclusion() && special.useAmbientOcclusion();
        RenderCtxVanilla.render(
                ((BlockRenderDispatcher) (Object) this).getModelRenderer(),
                level, special, state, pos, poseStack, consumer, checkSides, random, seed,
                OverlayTexture.NO_OVERLAY, smooth, Layers.getCurrentLayer(state)
        );
        ci.cancel();
    }
}
