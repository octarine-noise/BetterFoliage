package mods.betterfoliage.neoforge.mixin;

import mods.betterfoliage.Hooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.embeddedt.embeddium.impl.model.light.data.LightDataAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Round logs must not be treated as opaque by the lighting, so their light gets looked up through
 * {@code LevelRenderer.getLightColor}, which gives them the light of their surroundings.
 */
@Mixin(value = LightDataAccess.class, remap = false)
public abstract class MixinEmbeddiumLightDataAccess {

    @Redirect(
            method = "compute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z"
            )
    )
    private boolean betterfoliage$isSolidRender(BlockState state, BlockGetter world, BlockPos pos) {
        return Hooks.isSolidRenderForLighting(state, world, pos);
    }
}
