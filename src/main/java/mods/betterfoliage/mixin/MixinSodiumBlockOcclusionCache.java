package mods.betterfoliage.mixin;

import me.jellysquid.mods.sodium.client.render.occlusion.BlockOcclusionCache;
import mods.betterfoliage.Hooks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sodium equivalent of {@link MixinBlock}: round logs must not hide the faces of their neighbors.
 */
@Mixin(value = BlockOcclusionCache.class, remap = false)
public class MixinSodiumBlockOcclusionCache {

    @Inject(method = "shouldDrawSide", at = @At("HEAD"), cancellable = true)
    void onShouldDrawSide(BlockState state, BlockGetter world, BlockPos pos, Direction face, CallbackInfoReturnable<Boolean> cir) {
        if (Hooks.isRoundLogNeighbor(world, pos, face)) {
            cir.setReturnValue(!state.skipRendering(world.getBlockState(pos.relative(face)), face));
        }
    }
}
