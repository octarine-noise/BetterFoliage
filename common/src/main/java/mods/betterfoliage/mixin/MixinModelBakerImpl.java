package mods.betterfoliage.mixin;

import mods.betterfoliage.BetterFoliage;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Function;

/**
 * Bakes the Better Foliage replacement instead of the original model for the replaced top-level models.
 * A baker is created for every top-level model, and its first model baked is the top-level one, any further
 * ones are its dependencies.
 */
@Mixin(targets = "net.minecraft.client.resources.model.ModelBakery$ModelBakerImpl")
public abstract class MixinModelBakerImpl {

    @Shadow @Final private Function<Material, TextureAtlasSprite> modelTextureGetter;

    @Unique private ModelResourceLocation betterfoliage$topLevelLocation;
    @Unique private boolean betterfoliage$topLevelBaked;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void onInit(ModelBakery bakery, ModelBakery.TextureGetter textureGetter, ModelResourceLocation location, CallbackInfo ci) {
        betterfoliage$topLevelLocation = location;
    }

    @Inject(
            method = "bakeUncached(Lnet/minecraft/client/resources/model/UnbakedModel;Lnet/minecraft/client/resources/model/ModelState;)Lnet/minecraft/client/resources/model/BakedModel;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onBakeUncached(UnbakedModel model, ModelState transform, CallbackInfoReturnable<BakedModel> cir) {
        if (betterfoliage$topLevelBaked || betterfoliage$topLevelLocation == null) {
            return;
        }
        betterfoliage$topLevelBaked = true;
        BakedModel replacement = BetterFoliage.modelManager.onBake(
                (ModelBaker) this, modelTextureGetter, transform, betterfoliage$topLevelLocation, model);
        if (replacement != null) {
            cir.setReturnValue(replacement);
        }
    }
}
