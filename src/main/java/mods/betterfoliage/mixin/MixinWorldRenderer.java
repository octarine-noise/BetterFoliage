package mods.betterfoliage.mixin;

import mods.betterfoliage.Hooks;
import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockDisplayReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Give round log positions the light of their surroundings, so faces of neighboring blocks seen
 * through the rounded corners are not rendered pitch black.
 */
@Mixin(WorldRenderer.class)
public class MixinWorldRenderer {

    @Inject(
            method = "getLightColor(Lnet/minecraft/world/IBlockDisplayReader;Lnet/minecraft/block/BlockState;Lnet/minecraft/util/math/BlockPos;)I",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void onGetLightColor(IBlockDisplayReader world, BlockState state, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (state.emissiveRendering(world, pos)) {
            return;
        }
        int light = Hooks.getRoundLogLightColor(world, state, pos);
        if (light >= 0) {
            cir.setReturnValue(light);
        }
    }
}
