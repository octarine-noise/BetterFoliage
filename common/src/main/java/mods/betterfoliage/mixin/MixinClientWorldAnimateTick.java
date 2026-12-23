package mods.betterfoliage.mixin;

import net.minecraft.world.level.block.Block;
import mods.betterfoliage.Hooks;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.util.RandomSource;

@Mixin(ClientLevel.class)
public class MixinClientWorldAnimateTick {

    private static final String worldAnimateTick = "Lnet/minecraft/client/multiplayer/ClientLevel;doAnimateTick(IIIILnet/minecraft/util/RandomSource;Lnet/minecraft/world/level/block/Block;Lnet/minecraft/core/BlockPos$MutableBlockPos;)V";
    private static final String blockAnimateTick = "Lnet/minecraft/world/level/block/Block;animateTick(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V";

    /**
     * Inject a callback to call for every random display tick. Used for adding custom particle effects to blocks.
     */
    @Inject(method = worldAnimateTick, at = @At(value = "INVOKE", target = blockAnimateTick))
    void onAnimateTick(int x, int y, int z, int range, RandomSource random, Block block, BlockPos.MutableBlockPos pos, CallbackInfo ci) {
        Hooks.onRandomDisplayTick((ClientLevel) (Object) this, pos, random);
    }
}
