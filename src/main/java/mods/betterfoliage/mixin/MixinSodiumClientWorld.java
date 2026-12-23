package mods.betterfoliage.mixin;

import mods.betterfoliage.Hooks;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;

/**
 * Sodium overwrites doAnimateTick and moves the Block.animateTick call into its own performBlockDisplayTick method.
 * The priority must be higher than Sodium's (1000) so the method already exists when this mixin is applied.
 */
@Mixin(value = ClientLevel.class, priority = 1100)
public class MixinSodiumClientWorld {

    private static final String blockAnimateTick = "Lnet/minecraft/world/level/block/Block;animateTick(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Ljava/util/Random;)V";

    @Inject(method = "performBlockDisplayTick", at = @At(value = "INVOKE", target = blockAnimateTick, remap = true), remap = false)
    void onAnimateTick(BlockState state, BlockPos pos, Random random, boolean doBarrier, CallbackInfo ci) {
        Hooks.onRandomDisplayTick((ClientLevel) (Object) this, pos, random);
    }
}
