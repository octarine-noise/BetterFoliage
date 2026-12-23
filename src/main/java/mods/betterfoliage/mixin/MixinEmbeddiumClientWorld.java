package mods.betterfoliage.mixin;

import mods.betterfoliage.Hooks;
import net.minecraft.block.BlockState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;

/**
 * Embeddium overwrites doAnimateTick and moves the Block.animateTick call into its own performBlockDisplayTick.
 * The priority must be higher than Embeddium's (1000) to be allowed to inject into a method merged by it.
 */
@Mixin(value = ClientWorld.class, priority = 1100)
public class MixinEmbeddiumClientWorld {

    @SuppressWarnings("UnresolvedMixinReference")
    @Inject(method = "performBlockDisplayTick", at = @At("HEAD"), remap = false)
    void onPerformBlockDisplayTick(BlockState state, BlockPos pos, Random random, boolean spawnBarrierParticles, CallbackInfo ci) {
        Hooks.onRandomDisplayTick((ClientWorld) (Object) this, pos, random);
    }
}
