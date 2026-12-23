package mods.betterfoliage.mixin;

import mods.betterfoliage.BetterFoliage;
import mods.betterfoliage.config.MainConfig;
import mods.betterfoliage.render.block.vanilla.RoundLog;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Faces next to round logs stay visible through the rounded corners.
 */
@Mixin(Block.class)
public class MixinBlock {

    @Inject(method = "shouldRenderFace", at = @At("HEAD"), cancellable = true)
    private static void betterfoliage$shouldRenderFace(BlockState state, BlockState neighbor, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (MainConfig.Config.enabled.get()
                && MainConfig.Config.roundLogs.enabled.get()
                && BetterFoliage.blockTypes.hasTyped(neighbor, RoundLog.RoundLogKey.class)) {
            cir.setReturnValue(true);
        }
    }
}
