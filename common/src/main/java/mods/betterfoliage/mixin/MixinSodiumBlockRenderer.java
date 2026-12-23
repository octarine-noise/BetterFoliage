package mods.betterfoliage.mixin;

import mods.betterfoliage.integration.SodiumBlockRendererExt;
import mods.betterfoliage.integration.SodiumIntegration;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.material.Material;
import net.caffeinemc.mods.sodium.client.render.frapi.mesh.MutableQuadViewImpl;
import net.caffeinemc.mods.sodium.client.render.frapi.render.AbstractBlockRenderContext;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BlockRenderer.class, remap = false)
public abstract class MixinSodiumBlockRenderer extends AbstractBlockRenderContext implements SodiumBlockRendererExt {

    @Shadow @Final private Vector3f posOffset;
    @Shadow private boolean allowDowngrade;

    @Shadow
    private void bufferQuad(MutableQuadViewImpl quad, float[] brightness, Material material) {
        throw new AssertionError();
    }

    @Inject(method = "renderModel", at = @At("HEAD"), cancellable = true)
    private void betterfoliage$onRenderModel(BakedModel model, BlockState state, BlockPos pos, BlockPos origin, CallbackInfo ci) {
        if (SodiumIntegration.renderModel(this, level, model, state, pos, origin)) {
            ci.cancel();
        }
    }

    @Override
    public MutableQuadViewImpl betterfoliage$beginQuad() {
        return (MutableQuadViewImpl) getEmitter();
    }

    @Override
    public void betterfoliage$bufferQuad(MutableQuadViewImpl quad, Material material) {
        bufferQuad(quad, SodiumIntegration.FULL_BRIGHTNESS, material);
    }

    @Override
    public void betterfoliage$setPosOffset(float x, float y, float z) {
        posOffset.set(x, y, z);
        allowDowngrade = false;
    }
}
