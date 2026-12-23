package mods.betterfoliage.resource.discovery;

import mods.betterfoliage.BetterFoliage;
import mods.betterfoliage.util.Caching;
import mods.betterfoliage.util.Misc;
import mods.betterfoliage.util.Resources;
import mods.betterfoliage.util.Sprites;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.resources.model.Material;
import mods.betterfoliage.mixin.ModelBakeryAccessor;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import mods.betterfoliage.event.ModelBakeEvent;
import mods.betterfoliage.event.TextureStitchEvent;
import mods.betterfoliage.event.EventPriority;
import mods.betterfoliage.event.SubscribeEvent;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;

public final class BakingLifecycle {

    private BakingLifecycle() {}

    public static final class ModelDefinitionsLoadedEvent {
        public final ModelBakery bakery;

        public ModelDefinitionsLoadedEvent(ModelBakery bakery) {
            this.bakery = bakery;
        }

        public ModelBakery getBakery() {
            return bakery;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ModelDefinitionsLoadedEvent)) return false;
            ModelDefinitionsLoadedEvent that = (ModelDefinitionsLoadedEvent) o;
            return Objects.equals(bakery, that.bakery);
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(bakery);
        }

        @Override
        public String toString() {
            return "ModelDefinitionsLoadedEvent(bakery=" + bakery + ")";
        }

        public ModelDefinitionsLoadedEvent copy(ModelBakery bakery) {
            return new ModelDefinitionsLoadedEvent(bakery);
        }
    }

    public interface ModelBakingKey {
        default BakedModel bake(ModelBakingContext ctx) {
            return ctx.getUnbaked().bake(ctx.baker, ctx.spriteGetter, ctx.transform);
        }
    }

    public interface ModelDiscovery {
        void onModelsLoaded(
                ModelBakery bakery,
                Set<ResourceLocation> sprites,
                Map<ModelResourceLocation, ModelBakingKey> replacements
        );
    }

    public static final class ModelDiscoveryContext {
        public final ModelBakery bakery;
        public final BlockState blockState;
        public final ResourceLocation modelLocation;
        /** The model at {@link #modelLocation}, if it is not looked up by its location (top-level models) */
        @Nullable public final UnbakedModel unbaked;
        public final Set<ResourceLocation> sprites;
        public final Map<ResourceLocation, ModelBakingKey> replacements;
        public final Logger logger;

        public ModelDiscoveryContext(
                ModelBakery bakery,
                BlockState blockState,
                ResourceLocation modelLocation,
                @Nullable UnbakedModel unbaked,
                Set<ResourceLocation> sprites,
                Map<ResourceLocation, ModelBakingKey> replacements,
                Logger logger
        ) {
            this.bakery = bakery;
            this.blockState = blockState;
            this.modelLocation = modelLocation;
            this.unbaked = unbaked;
            this.sprites = sprites;
            this.replacements = replacements;
            this.logger = logger;
        }

        public UnbakedModel getUnbaked() {
            return unbaked != null ? unbaked : getUnbaked(modelLocation);
        }

        public UnbakedModel getUnbaked(ResourceLocation location) {
            return ((ModelBakeryAccessor) bakery).betterfoliage$getModel(location);
        }

        public void addReplacement(ModelBakingKey key) {
            addReplacement(key, true);
        }

        public void addReplacement(ModelBakingKey key, boolean addToStateKeys) {
            replacements.put(modelLocation, key);
            if (addToStateKeys) {
                BetterFoliage.blockTypes.stateKeys.put(blockState, key);
            }
            logger.log(Level.INFO, "Adding model replacement " + modelLocation + " -> " + key);
        }

        public <T extends UnbakedModel> T loadHierarchy(T model) {
            model.resolveParents(this::getUnbaked);
            return model;
        }

        public ModelDiscoveryContext copy(
                ModelBakery bakery,
                BlockState blockState,
                ResourceLocation modelLocation,
                Set<ResourceLocation> sprites,
                Map<ResourceLocation, ModelBakingKey> replacements,
                Logger logger
        ) {
            return new ModelDiscoveryContext(bakery, blockState, modelLocation, null, sprites, replacements, logger);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ModelDiscoveryContext)) return false;
            ModelDiscoveryContext that = (ModelDiscoveryContext) o;
            return Objects.equals(bakery, that.bakery)
                    && Objects.equals(blockState, that.blockState)
                    && Objects.equals(modelLocation, that.modelLocation)
                    && Objects.equals(sprites, that.sprites)
                    && Objects.equals(replacements, that.replacements)
                    && Objects.equals(logger, that.logger);
        }

        @Override
        public int hashCode() {
            return Objects.hash(bakery, blockState, modelLocation, sprites, replacements, logger);
        }

        @Override
        public String toString() {
            return "ModelDiscoveryContext(bakery=" + bakery + ", blockState=" + blockState + ", modelLocation="
                    + modelLocation + ", sprites=" + sprites + ", replacements=" + replacements + ", logger=" + logger + ")";
        }
    }

    public static final class ModelBakingContext {
        public final ModelBaker baker;
        public final Function<Material, TextureAtlasSprite> spriteGetter;
        public final ResourceLocation location;
        public final ModelState transform;
        public final Logger logger;
        /** The model at {@link #location}, if it is not looked up by its location (top-level models) */
        @Nullable public final UnbakedModel unbaked;

        public ModelBakingContext(
                ModelBaker baker,
                Function<Material, TextureAtlasSprite> spriteGetter,
                ResourceLocation location,
                ModelState transform,
                Logger logger
        ) {
            this(baker, spriteGetter, location, transform, logger, null);
        }

        public ModelBakingContext(
                ModelBaker baker,
                Function<Material, TextureAtlasSprite> spriteGetter,
                ResourceLocation location,
                ModelState transform,
                Logger logger,
                @Nullable UnbakedModel unbaked
        ) {
            this.baker = baker;
            this.spriteGetter = spriteGetter;
            this.location = location;
            this.transform = transform;
            this.logger = logger;
            this.unbaked = unbaked;
        }

        public UnbakedModel getUnbaked() {
            return unbaked != null ? unbaked : baker.getModel(location);
        }

        public BakedModel getBaked() {
            return baker.bake(location, transform);
        }

        public ModelBakingContext copy(
                ModelBaker baker,
                Function<Material, TextureAtlasSprite> spriteGetter,
                ResourceLocation location,
                ModelState transform,
                Logger logger
        ) {
            return new ModelBakingContext(baker, spriteGetter, location, transform, logger);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ModelBakingContext)) return false;
            ModelBakingContext that = (ModelBakingContext) o;
            return Objects.equals(baker, that.baker)
                    && Objects.equals(spriteGetter, that.spriteGetter)
                    && Objects.equals(location, that.location)
                    && Objects.equals(transform, that.transform)
                    && Objects.equals(logger, that.logger);
        }

        @Override
        public int hashCode() {
            return Objects.hash(baker, spriteGetter, location, transform, logger);
        }

        @Override
        public String toString() {
            return "ModelBakingContext(baker=" + baker + ", spriteGetter=" + spriteGetter + ", location=" + location
                    + ", transform=" + transform + ", logger=" + logger + ")";
        }
    }

    public static class BakeWrapperManager extends Misc.HasLogger implements Caching.Invalidator {
        public final List<ModelDiscovery> discoverers = new ArrayList<>();
        private final List<WeakReference<Runnable>> callbacks = new ArrayList<>();

        private final Map<ModelResourceLocation, ModelBakingKey> replacements = new HashMap<>();
        private final Set<ResourceLocation> sprites = new HashSet<>();

        /** Completed when model discovery has finished, the block atlas has to wait for its sprites */
        private volatile CompletableFuture<Void> discoveryDone = CompletableFuture.completedFuture(null);

        @Override
        public List<WeakReference<Runnable>> getCallbacks() {
            return callbacks;
        }

        public void onReloadStarting() {
            discoveryDone = new CompletableFuture<>();
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void handleModelLoad(ModelDefinitionsLoadedEvent event) {
            try {
                long startTime = System.currentTimeMillis();
                invalidate();
                replacements.clear();
                sprites.clear();
                BetterFoliage.blockConfig.readConfig(Resources.getResourceManager());
                BetterFoliage.blockTypes = new BlockTypeCache();

                logger.log(Level.INFO, "starting model discovery (" + discoverers.size() + " listeners)");
                for (ModelDiscovery listener : discoverers) {
                    listener.onModelsLoaded(event.bakery, sprites, replacements);
                }

                long elapsed = System.currentTimeMillis() - startTime;
                logger.log(Level.INFO, "finished model discovery in " + elapsed + " ms, " + replacements.size()
                        + " top-level replacements");
            } finally {
                discoveryDone.complete(null);
            }
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void handleStitch(TextureStitchEvent.Pre event) {
            if (!event.isAtlas(Sprites.Atlas.BLOCKS)) {
                return;
            }
            try {
                discoveryDone.get(2, TimeUnit.MINUTES);
            } catch (TimeoutException e) {
                logger.log(Level.WARN, "Model discovery did not finish in time, Better Foliage sprites will be missing");
            } catch (Exception e) {
                logger.log(Level.WARN, "Error while waiting for model discovery", e);
            }
            logger.log(Level.INFO, "Adding " + sprites.size() + " sprites to block atlas");
            sprites.forEach(event::addSprite);
            sprites.clear();
        }

        @SubscribeEvent
        public void handleModelBake(ModelBakeEvent event) {
            replacements.clear();
        }

        /**
         * @return the baked replacement for the top-level model, or null if the original model should be baked
         */
        public BakedModel onBake(
                ModelBaker baker,
                Function<Material, TextureAtlasSprite> spriteGetter,
                ModelState transform,
                ModelResourceLocation location,
                UnbakedModel unbaked
        ) {
            ModelBakingKey replacement = replacements.get(location);
            if (replacement == null) {
                return null;
            }
            ModelBakingContext ctx = new ModelBakingContext(baker, spriteGetter, location.id(), transform, detailLogger, unbaked);
            detailLogger.log(Level.INFO, "Baking replacement for [" + ctx.getUnbaked().getClass().getSimpleName() + "] "
                    + location + " -> " + replacement);
            try {
                return replacement.bake(ctx);
            } catch (Exception e) {
                detailLogger.log(Level.WARN, "Error while baking " + replacement, e);
                logger.log(Level.WARN, "Error while baking " + replacement, e);
                return null;
            }
        }
    }
}
