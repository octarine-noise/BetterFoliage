package mods.betterfoliage.mixin;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.event.TextureStitchEvent;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Posts the event after an atlas is uploaded and its sprites can be looked up.
 */
@Mixin(TextureAtlas.class)
public class MixinTextureAtlas {

    @Inject(method = "upload", at = @At("TAIL"))
    private void onPostStitch(SpriteLoader.Preparations preparations, CallbackInfo ci) {
        BetterFoliageMod.bus.post(new TextureStitchEvent.Post((TextureAtlas) (Object) this));
    }
}
