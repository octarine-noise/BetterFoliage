package mods.betterfoliage.resource;

import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Catch resource reload extremely early, before any of the reloaders
 * have started working.
 */
public interface VeryEarlyReloadListener extends PreparableReloadListener {

    @Override
    default CompletableFuture<Void> reload(
            SharedState currentReload,
            Executor taskExecutor,
            PreparationBarrier preparationBarrier,
            Executor reloadExecutor
    ) {
        onReloadStarted(currentReload.resourceManager());
        return preparationBarrier.wait(null);
    }

    default void onReloadStarted(ResourceManager resourceManager) {}
}
