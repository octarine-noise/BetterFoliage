package mods.betterfoliage.resource.discovery;

import mods.betterfoliage.BetterFoliage;
import mods.betterfoliage.model.HalfBaked;
import mods.betterfoliage.util.Caching;
import mods.betterfoliage.util.Misc;
import mods.betterfoliage.util.Resources;
import mods.betterfoliage.util.Sprites;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.UnbakedModel;
import mods.betterfoliage.mixin.ModelBakeryAccessor;
import net.minecraft.resources.Identifier;
import mods.betterfoliage.event.ModelBakeEvent;
import mods.betterfoliage.event.TextureStitchEvent;
import mods.betterfoliage.event.EventPriority;
import mods.betterfoliage.event.SubscribeEvent;
import net.minecraft.world.level.block.state.BlockState;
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
        default BlockStateModel bake(ModelBakingContext ctx) {
            return new HalfBaked.HalfBakedPartWrapper(ctx.getBakedPart());
        }
    }

    public interface ModelDiscovery {
        void onModelsLoaded(
                ModelBakery bakery,
                Set<Identifier> sprites,
                Map<BlockState, ModelBakingKey> replacements
        );
    }

    public static final class ModelDiscoveryContext {
        public final ModelBakery bakery;
        public final BlockState blockState;
        public final Identifier modelLocation;
        @Nullable public final UnbakedModel unbaked;
        @Nullable public final ResolvedModel resolved;
        public final Set<Identifier> sprites;
        public final Map<Identifier, ModelBakingKey> replacements;
        public final Logger logger;

        public ModelDiscoveryContext(
                ModelBakery bakery,
                BlockState blockState,
                Identifier modelLocation,
                @Nullable UnbakedModel unbaked,
                Set<Identifier> sprites,
                Map<Identifier, ModelBakingKey> replacements,
                Logger logger
        ) {
            this.bakery = bakery;
            this.blockState = blockState;
            this.modelLocation = modelLocation;
            this.unbaked = unbaked;
            this.resolved = modelLocation != null ? ((ModelBakeryAccessor) bakery).betterfoliage$getResolvedModels().get(modelLocation) : null;
            this.sprites = sprites;
            this.replacements = replacements;
            this.logger = logger;
        }

        public UnbakedModel getUnbaked() {
            if (unbaked != null) {
                return unbaked;
            }
            return getUnbaked(modelLocation);
        }

        public UnbakedModel getUnbaked(Identifier location) {
            ResolvedModel resolvedModel = ((ModelBakeryAccessor) bakery).betterfoliage$getResolvedModels().get(location);
            return resolvedModel != null ? resolvedModel.wrapped() : null;
        }

        public ResolvedModel getResolved() {
            if (resolved != null) {
                return resolved;
            }
            return ((ModelBakeryAccessor) bakery).betterfoliage$getResolvedModels().get(modelLocation);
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

        public ModelDiscoveryContext copy(
                ModelBakery bakery,
                BlockState blockState,
                Identifier modelLocation,
                Set<Identifier> sprites,
                Map<Identifier, ModelBakingKey> replacements,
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
        public final Identifier location;
        public final ModelState transform;
        public final Logger logger;
        @Nullable public final BlockStateModel.Unbaked unbaked;

        public ModelBakingContext(
                ModelBaker baker,
                Identifier location,
                ModelState transform,
                Logger logger
        ) {
            this(baker, location, transform, logger, null);
        }

        public ModelBakingContext(
                ModelBaker baker,
                Identifier location,
                ModelState transform,
                Logger logger,
                @Nullable BlockStateModel.Unbaked unbaked
        ) {
            this.baker = baker;
            this.location = location;
            this.transform = transform;
            this.logger = logger;
            this.unbaked = unbaked;
        }

        public BlockStateModelPart getBakedPart() {
            if (unbaked instanceof net.minecraft.client.renderer.block.dispatch.SingleVariant.Unbaked single) {
                return single.variant().bake(baker);
            }
            return SimpleModelWrapper.bake(baker, location, transform);
        }

        public BlockStateModel getBaked() {
            return unbaked != null ? unbaked.bake(baker) : new net.minecraft.client.renderer.block.dispatch.SingleVariant(getBakedPart());
        }

        public ModelBakingContext copy(
                ModelBaker baker,
                Identifier location,
                ModelState transform,
                Logger logger
        ) {
            return new ModelBakingContext(baker, location, transform, logger);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ModelBakingContext)) return false;
            ModelBakingContext that = (ModelBakingContext) o;
            return Objects.equals(baker, that.baker)
                    && Objects.equals(location, that.location)
                    && Objects.equals(transform, that.transform)
                    && Objects.equals(logger, that.logger);
        }

        @Override
        public int hashCode() {
            return Objects.hash(baker, location, transform, logger);
        }

        @Override
        public String toString() {
            return "ModelBakingContext(baker=" + baker + ", location=" + location
                    + ", transform=" + transform + ", logger=" + logger + ")";
        }
    }

    public static class BakeWrapperManager extends Misc.HasLogger implements Caching.Invalidator {
        public final List<ModelDiscovery> discoverers = new ArrayList<>();
        private final List<WeakReference<Runnable>> callbacks = new ArrayList<>();

        private final Map<BlockState, ModelBakingKey> replacements = new HashMap<>();
        private final Set<Identifier> sprites = new HashSet<>();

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

        public BlockStateModel onBake(BlockState state, ModelBaker baker, BlockStateModel.Unbaked unbaked) {
            ModelBakingKey replacement = replacements.get(state);
            if (replacement == null) {
                return null;
            }
            Identifier location = locationOf(unbaked);
            ModelState transform = transformOf(unbaked);
            ModelBakingContext ctx = new ModelBakingContext(baker, location, transform, detailLogger, unbaked);
            detailLogger.log(Level.INFO, "Baking replacement for [" + unbaked.getClass().getSimpleName() + "] "
                    + state + " -> " + replacement);
            try {
                return replacement.bake(ctx);
            } catch (Exception e) {
                detailLogger.log(Level.WARN, "Error while baking " + replacement, e);
                logger.log(Level.WARN, "Error while baking " + replacement, e);
                return null;
            }
        }

        public static Identifier locationOf(BlockStateModel.Unbaked unbaked) {
            if (unbaked instanceof net.minecraft.client.renderer.block.dispatch.SingleVariant.Unbaked single) {
                return single.variant().modelLocation();
            }
            return Identifier.fromNamespaceAndPath("betterfoliage", "unknown");
        }

        public static ModelState transformOf(BlockStateModel.Unbaked unbaked) {
            if (unbaked instanceof net.minecraft.client.renderer.block.dispatch.SingleVariant.Unbaked single) {
                return single.variant().modelState().asModelState();
            }
            return net.minecraft.client.renderer.block.dispatch.Variant.SimpleModelState.DEFAULT.asModelState();
        }
    }
}
