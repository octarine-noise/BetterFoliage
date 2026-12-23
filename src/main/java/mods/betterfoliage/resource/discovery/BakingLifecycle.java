package mods.betterfoliage.resource.discovery;

import mods.betterfoliage.BetterFoliage;
import mods.betterfoliage.util.Caching;
import mods.betterfoliage.util.Misc;
import mods.betterfoliage.util.Resources;
import mods.betterfoliage.util.Sprites;
import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.model.IModelTransform;
import net.minecraft.client.renderer.model.IUnbakedModel;
import net.minecraft.client.renderer.model.ModelBakery;
import net.minecraft.client.renderer.model.RenderMaterial;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.IModBusEvent;
import net.minecraftforge.fml.loading.progress.StartupMessageManager;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Logger;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

public final class BakingLifecycle {

    private BakingLifecycle() {}

    public static final class ModelDefinitionsLoadedEvent extends Event implements IModBusEvent {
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
        default IBakedModel bake(ModelBakingContext ctx) {
            return ctx.getUnbaked().bake(ctx.bakery, ctx.spriteGetter, ctx.transform, ctx.location);
        }
    }

    public interface ModelDiscovery {
        void onModelsLoaded(
                ModelBakery bakery,
                Set<ResourceLocation> sprites,
                Map<ResourceLocation, ModelBakingKey> replacements
        );
    }

    public static final class ModelDiscoveryContext {
        public final ModelBakery bakery;
        public final BlockState blockState;
        public final ResourceLocation modelLocation;
        public final Set<ResourceLocation> sprites;
        public final Map<ResourceLocation, ModelBakingKey> replacements;
        public final Logger logger;

        public ModelDiscoveryContext(
                ModelBakery bakery,
                BlockState blockState,
                ResourceLocation modelLocation,
                Set<ResourceLocation> sprites,
                Map<ResourceLocation, ModelBakingKey> replacements,
                Logger logger
        ) {
            this.bakery = bakery;
            this.blockState = blockState;
            this.modelLocation = modelLocation;
            this.sprites = sprites;
            this.replacements = replacements;
            this.logger = logger;
        }

        public IUnbakedModel getUnbaked() {
            return getUnbaked(modelLocation);
        }

        public IUnbakedModel getUnbaked(ResourceLocation location) {
            return bakery.getModel(location);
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

        public <T extends IUnbakedModel> T loadHierarchy(T model) {
            model.getMaterials(this::getUnbaked, new HashSet<>());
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
            return new ModelDiscoveryContext(bakery, blockState, modelLocation, sprites, replacements, logger);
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
        public final ModelBakery bakery;
        public final Function<RenderMaterial, TextureAtlasSprite> spriteGetter;
        public final ResourceLocation location;
        public final IModelTransform transform;
        public final Logger logger;

        public ModelBakingContext(
                ModelBakery bakery,
                Function<RenderMaterial, TextureAtlasSprite> spriteGetter,
                ResourceLocation location,
                IModelTransform transform,
                Logger logger
        ) {
            this.bakery = bakery;
            this.spriteGetter = spriteGetter;
            this.location = location;
            this.transform = transform;
            this.logger = logger;
        }

        public IUnbakedModel getUnbaked() {
            return bakery.getModel(location);
        }

        public IBakedModel getBaked() {
            return bakery.getBakedModel(location, transform, spriteGetter);
        }

        public ModelBakingContext copy(
                ModelBakery bakery,
                Function<RenderMaterial, TextureAtlasSprite> spriteGetter,
                ResourceLocation location,
                IModelTransform transform,
                Logger logger
        ) {
            return new ModelBakingContext(bakery, spriteGetter, location, transform, logger);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ModelBakingContext)) return false;
            ModelBakingContext that = (ModelBakingContext) o;
            return Objects.equals(bakery, that.bakery)
                    && Objects.equals(spriteGetter, that.spriteGetter)
                    && Objects.equals(location, that.location)
                    && Objects.equals(transform, that.transform)
                    && Objects.equals(logger, that.logger);
        }

        @Override
        public int hashCode() {
            return Objects.hash(bakery, spriteGetter, location, transform, logger);
        }

        @Override
        public String toString() {
            return "ModelBakingContext(bakery=" + bakery + ", spriteGetter=" + spriteGetter + ", location=" + location
                    + ", transform=" + transform + ", logger=" + logger + ")";
        }
    }

    public static class BakeWrapperManager extends Misc.HasLogger implements Caching.Invalidator {
        public final List<ModelDiscovery> discoverers = new ArrayList<>();
        private final List<WeakReference<Runnable>> callbacks = new ArrayList<>();

        private final Map<ResourceLocation, ModelBakingKey> replacements = new HashMap<>();
        private final Set<ResourceLocation> sprites = new HashSet<>();

        @Override
        public List<WeakReference<Runnable>> getCallbacks() {
            return callbacks;
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void handleModelLoad(ModelDefinitionsLoadedEvent event) {
            long startTime = System.currentTimeMillis();
            invalidate();
            BetterFoliage.blockConfig.readConfig(Resources.getResourceManager());
            BetterFoliage.blockTypes = new BlockTypeCache();

            StartupMessageManager.addModMessage("BetterFoliage: discovering models");
            logger.log(Level.INFO, "starting model discovery (" + discoverers.size() + " listeners)");
            for (ModelDiscovery listener : discoverers) {
                Map<ResourceLocation, ModelBakingKey> replacementsLocal = new HashMap<>();
                listener.onModelsLoaded(event.bakery, sprites, replacements);
            }

            long elapsed = System.currentTimeMillis() - startTime;
            logger.log(Level.INFO, "finished model discovery in " + elapsed + " ms, " + replacements.size()
                    + " top-level replacements");
        }

        @SubscribeEvent
        public void handleStitch(TextureStitchEvent.Pre event) {
            if (event.getMap().location().equals(Sprites.Atlas.BLOCKS.resourceId)) {
                logger.log(Level.INFO, "Adding " + sprites.size() + " sprites to block atlas");
                sprites.forEach(event::addSprite);
                sprites.clear();
            }
        }

        @SubscribeEvent
        public void handleModelBake(ModelBakeEvent event) {
            replacements.clear();
        }

        public IBakedModel onBake(
                IUnbakedModel unbaked,
                ModelBakery bakery,
                Function<RenderMaterial, TextureAtlasSprite> spriteGetter,
                IModelTransform transform,
                ResourceLocation location
        ) {
            ModelBakingContext ctx = new ModelBakingContext(bakery, spriteGetter, location, transform, detailLogger);
            ModelBakingKey replacement = replacements.get(location);
            if (replacement != null) {
                detailLogger.log(Level.INFO, "Baking replacement for [" + unbaked.getClass().getSimpleName() + "] "
                        + location + " -> " + replacement);
                try {
                    return replacement.bake(ctx);
                } catch (Exception e) {
                    detailLogger.log(Level.WARN, "Error while baking " + replacement, e);
                    logger.log(Level.WARN, "Error while baking " + replacement, e);
                }
            }
            return unbaked.bake(bakery, spriteGetter, transform, location);
        }
    }
}