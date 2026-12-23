package mods.betterfoliage.mixin;

import me.jellysquid.mods.sodium.client.model.light.data.LightDataAccess;
import mods.betterfoliage.Hooks;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Embeddium and Rubidium skip the light lookup for full opaque blocks; round logs must go through it so
 * {@link MixinWorldRenderer} can provide their light.
 */
@Mixin(value = LightDataAccess.class, remap = false)
public class MixinEmbeddiumLightDataAccess {

    @Redirect(
            method = "compute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/block/BlockState;isSolidRender(Lnet/minecraft/world/IBlockReader;Lnet/minecraft/util/math/BlockPos;)Z",
                    remap = true
            )
    )
    boolean onIsSolidRender(BlockState state, IBlockReader world, BlockPos pos) {
        return Hooks.isSolidRenderForLighting(state, world, pos);
    }
}
