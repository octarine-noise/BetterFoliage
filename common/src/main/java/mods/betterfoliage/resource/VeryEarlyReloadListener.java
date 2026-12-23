package mods.betterfoliage.resource;

import net.minecraft.util.profiling.ProfilerFiller;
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
            PreparationBarrier stage,
            ResourceManager resourceManager,
            ProfilerFiller preparationsProfiler,
            ProfilerFiller reloadProfiler,
            Executor backgroundExecutor,
            Executor gameExecutor
    ) {
        onReloadStarted(resourceManager);
        return stage.wait(null);
    }

    default void onReloadStarted(ResourceManager resourceManager) {}
}