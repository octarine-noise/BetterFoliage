package mods.betterfoliage.mixin;

import me.jellysquid.mods.sodium.client.render.occlusion.BlockOcclusionCache;
import mods.betterfoliage.Hooks;
import net.minecraft.block.BlockState;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Embeddium and Rubidium equivalent of {@link MixinBlock}: round logs must not hide the faces of their neighbors.
 */
@Mixin(value = BlockOcclusionCache.class, remap = false)
public class MixinEmbeddiumBlockOcclusionCache {

    @Inject(method = "shouldDrawSide", at = @At("HEAD"), cancellable = true)
    void onShouldDrawSide(BlockState state, IBlockReader world, BlockPos pos, Direction face, CallbackInfoReturnable<Boolean> cir) {
        if (Hooks.isRoundLogNeighbor(world, pos, face)) {
            cir.setReturnValue(!state.skipRendering(world.getBlockState(pos.relative(face)), face));
        }
    }
}
