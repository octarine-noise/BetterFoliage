package mods.betterfoliage.mixin;

import net.minecraft.client.renderer.texture.Stitcher;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Stitcher.expand() can grow the atlas downwards with a new row only as wide as the atlas so far, and
 * ignores whether the sprite fits in it. Sprites wider than the atlas (e.g. the 64x64 generated reeds
 * after a mod adds tall 32 pixel wide textures) are then silently left out of the atlas.
 * Grow sideways instead whenever the sprite would not fit in a new row.
 */
@Mixin(Stitcher.class)
public abstract class MixinStitcher {

    @Shadow @Final private List<Stitcher.Slot> storage;
    @Shadow private int storageX;
    @Shadow private int storageY;
    @Shadow @Final private int maxWidth;

    @Inject(method = "expand", at = @At("HEAD"), cancellable = true, require = 0)
    private void onExpand(Stitcher.Holder holder, CallbackInfoReturnable<Boolean> cir) {
        if (storageX == 0 || holder.width <= storageX || holder.height > storageY) {
            return;
        }
        if (MathHelper.smallestEncompassingPowerOfTwo(storageX + holder.width) > maxWidth) {
            return;
        }
        Stitcher.Slot slot = new Stitcher.Slot(storageX, 0, holder.width, storageY);
        storageX += holder.width;
        slot.add(holder);
        storage.add(slot);
        cir.setReturnValue(true);
    }
}
