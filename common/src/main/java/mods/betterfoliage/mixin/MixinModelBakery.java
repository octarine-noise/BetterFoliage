package mods.betterfoliage.mixin;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.event.ModelBakeEvent;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Mixin(ModelBakery.class)
abstract public class MixinModelBakery {

    @Inject(method = "bakeModels", at = @At("RETURN"))
    void onModelsBaked(MaterialBaker materials, Executor executor, CallbackInfoReturnable<CompletableFuture<ModelBakery.BakingResult>> cir) {
        cir.getReturnValue().thenRun(() ->
                BetterFoliageMod.bus.post(new ModelBakeEvent((ModelBakery) (Object) this)));
    }
}
