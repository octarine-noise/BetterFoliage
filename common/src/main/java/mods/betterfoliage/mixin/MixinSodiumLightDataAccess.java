package mods.betterfoliage.mixin;

import mods.betterfoliage.Hooks;
import net.caffeinemc.mods.sodium.client.model.light.data.LightDataAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightDataAccess.class)
public abstract class MixinSodiumLightDataAccess {

    @Redirect(
            method = "compute",
            remap = false,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender()Z",
                    remap = true
            )
    )
    private boolean betterfoliage$isSolidRender(BlockState state) {
        return Hooks.isSolidRenderForLighting(state);
    }

    @Redirect(
            method = "compute",
            remap = false,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/block/BlockAndTintGetter;getBrightness(Lnet/minecraft/world/level/LightLayer;Lnet/minecraft/core/BlockPos;)I",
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
