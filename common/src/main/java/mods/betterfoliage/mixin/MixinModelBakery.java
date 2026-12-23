package mods.betterfoliage.mixin;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.event.ModelBakeEvent;
import mods.betterfoliage.resource.discovery.BakingLifecycle;
import net.minecraft.client.resources.model.ModelBakery;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelBakery.class)
abstract public class MixinModelBakery {

    /** All block state definitions and their models are loaded, the textures are not stitched yet */
    @Inject(method = "<init>", at = @At("TAIL"))
    void onModelsLoaded(CallbackInfo ci) {
        BetterFoliageMod.bus.post(new BakingLifecycle.ModelDefinitionsLoadedEvent((ModelBakery) (Object) this));
    }

    @Inject(method = "bakeModels", at = @At("TAIL"))
    void onModelsBaked(ModelBakery.TextureGetter textureGetter, CallbackInfo ci) {
        BetterFoliageMod.bus.post(new ModelBakeEvent((ModelBakery) (Object) this));
    }
}
