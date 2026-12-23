package mods.betterfoliage.forge.mixin;

import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockOcclusionCache;
import mods.betterfoliage.Hooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Faces next to round logs are visible through the rounded corners, so they must not be culled.
 */
@Mixin(value = BlockOcclusionCache.class, remap = false)
public class MixinEmbeddiumBlockOcclusionCache {

    @Inject(method = "shouldDrawSide", at = @At("HEAD"), cancellable = true)
    private void betterfoliage$onShouldDrawSide(BlockState selfState, BlockGetter view, BlockPos pos, Direction facing, CallbackInfoReturnable<Boolean> cir) {
        if (Hooks.isRoundLogNeighbor(view, pos, facing)) {
            cir.setReturnValue(true);
        }
    }
}
