package mods.betterfoliage.mixin;

import mods.betterfoliage.BetterFoliage;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.server.packs.repository.Pack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Hides the generated resource pack from the resource pack screen. It is a required pack, so the pack
 * repository keeps it selected when the selection is changed.
 */
@Mixin(PackSelectionModel.class)
public class MixinPackSelectionModel {

    @Shadow @Final private List<Pack> selected;
    @Shadow @Final private List<Pack> unselected;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void onInit(CallbackInfo ci) {
        String packId = BetterFoliage.generatedPack.packName;
        selected.removeIf(pack -> pack.getId().equals(packId));
        unselected.removeIf(pack -> pack.getId().equals(packId));
    }
}
