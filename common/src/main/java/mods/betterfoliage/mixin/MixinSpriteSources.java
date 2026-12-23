package mods.betterfoliage.mixin;

import com.mojang.serialization.MapCodec;
import mods.betterfoliage.resource.BetterFoliageSpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSources;
import net.minecraft.core.WritableRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the sprite source before the registry is frozen, which happens before mods are set up. */
@Mixin(SpriteSources.class)
public class MixinSpriteSources {

    @Inject(method = "bootstrap", at = @At("TAIL"))
    private static void betterfoliage$register(WritableRegistry<MapCodec<? extends SpriteSource>> registry, CallbackInfo ci) {
        BetterFoliageSpriteSource.register(registry);
    }
}
