package mods.betterfoliage.mixin;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.event.TextureStitchEvent;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashSet;
import java.util.Set;

/**
 * Posts the texture stitch events Forge would fire for every atlas.
 */
@Mixin(TextureAtlas.class)
public class MixinTextureAtlas {

    private static final String getBasicSpriteInfos = "Lnet/minecraft/client/renderer/texture/TextureAtlas;getBasicSpriteInfos(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/Set;)Ljava/util/Collection;";

    @ModifyArg(method = "prepareToStitch", at = @At(value = "INVOKE", target = getBasicSpriteInfos), index = 1)
    private Set<ResourceLocation> onPreStitch(Set<ResourceLocation> sprites) {
        Set<ResourceLocation> result = new HashSet<>(sprites);
        BetterFoliageMod.bus.post(new TextureStitchEvent.Pre((TextureAtlas) (Object) this, result));
        return result;
    }

    @Inject(method = "reload", at = @At("TAIL"))
    private void onPostStitch(TextureAtlas.Preparations preparations, CallbackInfo ci) {
        BetterFoliageMod.bus.post(new TextureStitchEvent.Post((TextureAtlas) (Object) this));
    }
}
