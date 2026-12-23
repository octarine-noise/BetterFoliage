package mods.betterfoliage.mixin;

import mods.betterfoliage.integration.EmbeddiumIntegration;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.state.StateHolder;
import org.embeddedt.embeddium.render.EmbeddiumRenderLayerCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Embeddium caches render layers per blockstate, but Better Foliage decides them per block position.
 */
@Mixin(value = EmbeddiumRenderLayerCache.class, remap = false)
public class MixinEmbeddiumRenderLayerCache {

    @Inject(method = "forState", at = @At("HEAD"), cancellable = true)
    void onForState(StateHolder<?, ?> state, CallbackInfoReturnable<List<RenderType>> cir) {
        List<RenderType> layers = EmbeddiumIntegration.getLayers(state);
        if (layers != null) {
            cir.setReturnValue(layers);
        }
    }
}
