package mods.betterfoliage.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mods.betterfoliage.Hooks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Mixin to override the result of {@link BlockState}.getShadeBrightness().
 *
 * Needed to avoid excessive darkening of Round Logs at the corners, now that they are not full blocks.
 * Wraps the inner call so that other mods (e.g. Iris) adjusting the return value still apply on top of it.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public class MixinBlockState {

    @WrapOperation(
            method = "getShadeBrightness",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/Block;getShadeBrightness(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)F"
            )
    )
    private float getAmbientOcclusionValue(Block block, BlockState state, BlockGetter reader, BlockPos pos, Operation<Float> original) {
        return Hooks.getAmbientOcclusionLightValueOverride(original.call(block, state, reader, pos), state);
    }
}
