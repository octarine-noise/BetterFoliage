package mods.betterfoliage.mixin;

import mods.betterfoliage.BetterFoliage;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Function;

/**
 * Bakes the Better Foliage replacement instead of the original model for the replaced model locations.
 * On Forge this overload delegates to the one with an explicit sprite getter, which is left alone.
 */
@Mixin(targets = "net.minecraft.client.resources.model.ModelBakery$ModelBakerImpl")
public abstract class MixinModelBakerImpl {

    @Shadow @Final private Function<Material, TextureAtlasSprite> modelTextureGetter;

    @Inject(
            method = "bake(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/client/resources/model/ModelState;)Lnet/minecraft/client/resources/model/BakedModel;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onBake(ResourceLocation location, ModelState transform, CallbackInfoReturnable<BakedModel> cir) {
        BakedModel replacement = BetterFoliage.modelManager.onBake((ModelBaker) this, modelTextureGetter, transform, location);
        if (replacement != null) {
            cir.setReturnValue(replacement);
        }
    }
}
