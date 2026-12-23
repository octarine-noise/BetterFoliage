package mods.betterfoliage.fabric.mixin;

import me.jellysquid.mods.sodium.client.model.light.data.LightDataAccess;
import mods.betterfoliage.Hooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Round log positions get the light of their surroundings, so the neighboring faces seen through the rounded
 * corners are not rendered pitch black.
 */
@Mixin(LightDataAccess.class)
public abstract class MixinSodiumLightDataAccess {

    @Redirect(
            method = "compute",
            remap = false,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z",
                    remap = true
            )
    )
    private boolean betterfoliage$isSolidRender(BlockState state, BlockGetter world, BlockPos pos) {
        return Hooks.isSolidRenderForLighting(state, world, pos);
    }

    @Redirect(
            method = "compute",
            remap = false,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/BlockAndTintGetter;getBrightness(Lnet/minecraft/world/level/LightLayer;Lnet/minecraft/core/BlockPos;)I",
                    remap = true
            )
    )
    private int betterfoliage$getBrightness(BlockAndTintGetter world, LightLayer layer, BlockPos pos) {
        int light = Hooks.getRoundLogLightColor(world, world.getBlockState(pos), pos);
        if (light < 0) {
            return world.getBrightness(layer, pos);
        }
        return layer == LightLayer.SKY ? (light >> 20) & 15 : (light >> 4) & 15;
    }
}
