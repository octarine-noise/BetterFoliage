package mods.betterfoliage.mixin;

import mods.betterfoliage.Hooks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndLightGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LightCoordsUtil.class)
public class MixinWorldRenderer {

    @Inject(
            method = "getLightCoords(Lnet/minecraft/util/LightCoordsUtil$BrightnessGetter;Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void onGetLightColor(LightCoordsUtil.BrightnessGetter brightnessGetter, BlockAndLightGetter world, BlockState state, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (state.emissiveRendering()) {
            return;
        }
        int light = Hooks.getRoundLogLightColor(world, state, pos);
        if (light >= 0) {
            cir.setReturnValue(light);
        }
    }
}
