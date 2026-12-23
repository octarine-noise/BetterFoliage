package mods.betterfoliage.mixin;

import mods.betterfoliage.Hooks;
import net.caffeinemc.mods.sodium.client.render.model.AbstractBlockRenderContext;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Faces next to round logs are visible through the rounded corners, so they must not be culled.
 */
@Mixin(value = AbstractBlockRenderContext.class, remap = false)
public abstract class MixinSodiumBlockOcclusionCache {

    @Shadow protected net.minecraft.client.renderer.block.BlockAndTintGetter level;
    @Shadow protected net.minecraft.core.BlockPos pos;

    @Inject(method = "shouldDrawSide", at = @At("HEAD"), cancellable = true)
    private void betterfoliage$onShouldDrawSide(Direction facing, CallbackInfoReturnable<Boolean> cir) {
        if (Hooks.isRoundLogNeighbor(level, pos, facing)) {
            cir.setReturnValue(true);
        }
    }
}
