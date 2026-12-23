package mods.betterfoliage.mixin;

import mods.betterfoliage.BetterFoliage;
import net.minecraft.client.resources.ClientPackSource;
import net.minecraft.server.packs.repository.Pack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

/**
 * Adds the generated resource pack to the client resource packs.
 */
@Mixin(ClientPackSource.class)
public class MixinClientPackSource {

    @Inject(method = "loadPacks", at = @At("RETURN"))
    private void onLoadPacks(Consumer<Pack> consumer, Pack.PackConstructor packConstructor, CallbackInfo ci) {
        BetterFoliage.generatedPack.finder.loadPacks(consumer, packConstructor);
    }
}
