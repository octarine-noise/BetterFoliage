package mods.betterfoliage.mixin;

import mods.betterfoliage.Hooks;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Notifies Better Foliage when a client resource reload starts, after the new resource packs are
 * in place but before any reload listener runs.
 */
@Mixin(ReloadableResourceManager.class)
public class MixinReloadableResourceManager {

    @Shadow @Final private PackType type;

    @Inject(
            method = "createReload",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/resources/SimpleReloadInstance;create(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/List;Ljava/util/concurrent/Executor;Ljava/util/concurrent/Executor;Ljava/util/concurrent/CompletableFuture;Z)Lnet/minecraft/server/packs/resources/ReloadInstance;")
    )
    private void onCreateReload(CallbackInfoReturnable<?> cir) {
        if (type == PackType.CLIENT_RESOURCES) {
            Hooks.onResourceReloadStarting((ResourceManager) (Object) this);
        }
    }
}
