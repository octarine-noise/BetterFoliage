package mods.betterfoliage.forge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.render.pipeline.Layers;
import mods.betterfoliage.render.pipeline.RenderCtxVanilla;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Renders special models with the Better Foliage pipeline, bypassing both the vanilla and the Forge lighting pipeline.
 */
@Mixin(ModelBlockRenderer.class)
public class MixinBlockModelRenderer {

    private static final String renderModel = "tesselateBlock(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/client/resources/model/BakedModel;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZLnet/minecraft/util/RandomSource;JILnet/minecraftforge/client/model/data/ModelData;Lnet/minecraft/client/renderer/RenderType;)V";
    private static final String renderModelFlat = "Lnet/minecraft/client/renderer/block/ModelBlockRenderer;tesselateWithoutAO(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/client/resources/model/BakedModel;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZLnet/minecraft/util/RandomSource;JILnet/minecraftforge/client/model/data/ModelData;Lnet/minecraft/client/renderer/RenderType;)V";
    private static final String renderModelSmooth = "Lnet/minecraft/client/renderer/block/ModelBlockRenderer;tesselateWithAO(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/client/resources/model/BakedModel;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZLnet/minecraft/util/RandomSource;JILnet/minecraftforge/client/model/data/ModelData;Lnet/minecraft/client/renderer/RenderType;)V";

    @Redirect(method = renderModel, at = @At(value = "INVOKE", target = renderModelSmooth), remap = false)
    public void onRenderModelSmooth(ModelBlockRenderer renderer, BlockAndTintGetter world, BakedModel model, BlockState state, BlockPos pos, PoseStack matrixStack, VertexConsumer buffer, boolean checkSides, RandomSource random, long seed, int combinedOverlay, ModelData modelData, RenderType renderType) {
        if (model instanceof SpecialRenderModel) {
            RenderCtxVanilla.render(renderer, world, (SpecialRenderModel) model, state, pos, matrixStack, buffer, checkSides, random, seed, combinedOverlay, true, layer(state, renderType));
        } else {
            renderer.tesselateWithAO(world, model, state, pos, matrixStack, buffer, checkSides, random, seed, combinedOverlay, modelData, renderType);
        }
    }

    @Redirect(method = renderModel, at = @At(value = "INVOKE", target = renderModelFlat), remap = false)
    public void onRenderModelFlat(ModelBlockRenderer renderer, BlockAndTintGetter world, BakedModel model, BlockState state, BlockPos pos, PoseStack matrixStack, VertexConsumer buffer, boolean checkSides, RandomSource random, long seed, int combinedOverlay, ModelData modelData, RenderType renderType) {
        if (model instanceof SpecialRenderModel) {
            RenderCtxVanilla.render(renderer, world, (SpecialRenderModel) model, state, pos, matrixStack, buffer, checkSides, random, seed, combinedOverlay, false, layer(state, renderType));
        } else {
            renderer.tesselateWithoutAO(world, model, state, pos, matrixStack, buffer, checkSides, random, seed, combinedOverlay, modelData, renderType);
        }
    }

    private static RenderType layer(BlockState state, RenderType renderType) {
        return renderType != null ? renderType : Layers.getCurrentLayer(state);
    }
}
