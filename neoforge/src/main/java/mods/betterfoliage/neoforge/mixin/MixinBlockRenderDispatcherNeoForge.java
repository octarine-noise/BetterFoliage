package mods.betterfoliage.neoforge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.render.pipeline.Layers;
import mods.betterfoliage.render.pipeline.RenderCtxVanilla;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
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
import java.util.function.Function;

/**
 * NeoForge chunk compiles call the layer-function renderBatched overload directly.
 */
@Mixin(BlockRenderDispatcher.class)
public class MixinBlockRenderDispatcherNeoForge {

    @Unique
    private static final ThreadLocal<RandomSource> betterfoliage$random = ThreadLocal.withInitial(RandomSource::create);

    @Inject(
            method = "renderBatched(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/BlockAndTintGetter;Lcom/mojang/blaze3d/vertex/PoseStack;Ljava/util/function/Function;ZLjava/util/List;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void betterfoliage$onRenderBatched(
            BlockState state,
            BlockPos pos,
            BlockAndTintGetter level,
            PoseStack poseStack,
            Function<ChunkSectionLayer, VertexConsumer> buffers,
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
        ChunkSectionLayer layer = Layers.getCurrentLayer(state);
        RenderCtxVanilla.render(
                ((BlockRenderDispatcher) (Object) this).getModelRenderer(),
                level, special, state, pos, poseStack, buffers.apply(layer), checkSides, random, seed,
                OverlayTexture.NO_OVERLAY, smooth, layer
        );
        ci.cancel();
    }
}
