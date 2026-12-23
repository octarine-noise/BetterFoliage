package mods.betterfoliage.mixin;

import mods.betterfoliage.Hooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Notifies Better Foliage when the client level is unloaded.
 */
@Mixin(Minecraft.class)
public class MixinMinecraft {

    @Shadow public ClientLevel level;

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void onSetLevel(ClientLevel newLevel, CallbackInfo ci) {
        if (level != null) {
            Hooks.onLevelUnload(level);
        }
    }

    @Inject(method = "clearLevel(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"))
    private void onClearLevel(Screen screen, CallbackInfo ci) {
        if (level != null) {
            Hooks.onLevelUnload(level);
        }
    }
}
