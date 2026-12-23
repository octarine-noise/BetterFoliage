package mods.betterfoliage.resource;

import net.minecraft.profiler.IProfiler;
import net.minecraft.resources.IFutureReloadListener;
import net.minecraft.resources.IResourceManager;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Catch resource reload extremely early, before any of the reloaders
 * have started working.
 */
public interface VeryEarlyReloadListener extends IFutureReloadListener {

    @Override
    default CompletableFuture<Void> reload(
            IStage stage,
            IResourceManager resourceManager,
            IProfiler preparationsProfiler,
            IProfiler reloadProfiler,
            Executor backgroundExecutor,
            Executor gameExecutor
    ) {
        onReloadStarted(resourceManager);
        return stage.wait(null);
    }

    default void onReloadStarted(IResourceManager resourceManager) {}
}