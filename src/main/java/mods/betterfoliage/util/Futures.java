package mods.betterfoliage.util;

import net.minecraft.client.Minecraft;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Consumer;
import java.util.function.Function;

public final class Futures {

    private Futures() {}

    public static CompletableFuture<Void> completedVoid() {
        return CompletableFuture.completedFuture(null);
    }

    public static <T, U> CompletableFuture<U> map(CompletionStage<T> stage, Function<T, U> func) {
        return stage.thenApply(func).toCompletableFuture();
    }

    public static <T, U> CompletableFuture<U> mapAsync(CompletionStage<T> stage, Function<T, U> func) {
        return stage.thenApplyAsync(func, Minecraft.getInstance()).toCompletableFuture();
    }

    public static <T> CompletableFuture<Void> sink(CompletionStage<T> stage, Consumer<T> func) {
        return stage.thenAccept(func).toCompletableFuture();
    }

    public static <T> CompletableFuture<Void> sinkAsync(CompletionStage<T> stage, Consumer<T> func) {
        return stage.thenAcceptAsync(func, Minecraft.getInstance()).toCompletableFuture();
    }
}