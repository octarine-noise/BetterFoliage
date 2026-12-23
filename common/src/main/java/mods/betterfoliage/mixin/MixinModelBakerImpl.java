package mods.betterfoliage.mixin;

import mods.betterfoliage.BetterFoliage;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Bakes the Better Foliage replacement instead of the original model for the replaced block states.
 */
@Mixin(BlockStateModel.SimpleCachedUnbakedRoot.class)
public abstract class MixinModelBakerImpl {

    @Inject(method = "bake", at = @At("HEAD"), cancellable = true)
    private void onBake(BlockState state, ModelBaker baker, CallbackInfoReturnable<BlockStateModel> cir) {
        BlockStateModel.Unbaked contents = ((SimpleCachedUnbakedRootAccessor) this).betterfoliage$getContents();
        BlockStateModel replacement = BetterFoliage.modelManager.onBake(state, baker, contents);
        if (replacement != null) {
            cir.setReturnValue(replacement);
        }
    }
}