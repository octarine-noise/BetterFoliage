package mods.betterfoliage.mixin;

import me.jellysquid.mods.sodium.client.model.light.data.LightDataAccess;
import mods.betterfoliage.Hooks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Sodium skips the light lookup for full opaque blocks; round logs must go through it so
 * {@link MixinWorldRenderer} can provide their light.
 */
@Mixin(value = LightDataAccess.class, remap = false)
public class MixinSodiumLightDataAccess {

    @Redirect(
            method = "compute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z",
                    remap = true
            )
    )
    boolean onIsSolidRender(BlockState state, BlockGetter world, BlockPos pos) {
        return Hooks.isSolidRenderForLighting(state, world, pos);
    }
}
