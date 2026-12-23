package mods.betterfoliage.neoforge.mixin;

import mods.betterfoliage.BetterFoliage;
import mods.betterfoliage.config.MainConfig;
import mods.betterfoliage.render.block.vanilla.RoundLog;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Faces next to round logs stay visible through the rounded corners.
 * <p>
 * NeoForge's chunk renderer calls its own overload with level context, which skips the vanilla method hooked by
 * {@code MixinBlock}.
 */
@Mixin(Block.class)
public class MixinBlockNeoForge {

    @Inject(method = "shouldRenderFace(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/core/Direction;)Z", at = @At("HEAD"), cancellable = true)
    private static void betterfoliage$shouldRenderFace(BlockGetter level, BlockPos pos, BlockState state, BlockState neighbor,
                                                       Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (MainConfig.Config.enabled.get()
                && MainConfig.Config.roundLogs.enabled.get()
                && BetterFoliage.blockTypes.hasTyped(neighbor, RoundLog.RoundLogKey.class)) {
            cir.setReturnValue(true);
        }
    }
}
