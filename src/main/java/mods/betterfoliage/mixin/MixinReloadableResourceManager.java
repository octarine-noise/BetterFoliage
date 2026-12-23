package mods.betterfoliage.mixin;

import mods.betterfoliage.Hooks;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleReloadableResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Notifies Better Foliage when a client resource reload starts, before any reload listener runs.
 */
@Mixin(SimpleReloadableResourceManager.class)
public class MixinReloadableResourceManager {

    @Shadow @Final private PackType type;

    @Inject(method = "createReload", at = @At("HEAD"))
    private void onCreateReload(
            Executor backgroundExecutor, Executor gameExecutor, List<PreparableReloadListener> listeners,
            CompletableFuture<?> waitingFor, CallbackInfoReturnable<ReloadInstance> cir
    ) {
        if (type == PackType.CLIENT_RESOURCES) {
            Hooks.onResourceReloadStarting((ResourceManager) (Object) this);
        }
    }
}
