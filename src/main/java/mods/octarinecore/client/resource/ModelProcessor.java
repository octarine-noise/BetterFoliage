package mods.octarinecore.client.resource;

import com.google.common.base.Joiner;
import mods.betterfoliage.loader.Refs;
import mods.octarinecore.Utils;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.common.Geometry;
import mods.octarinecore.common.config.Matchers;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockModelShapes;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.block.model.ModelManager;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.DefaultStateMapper;
import net.minecraft.client.renderer.block.statemap.IStateMapper;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ModelProcessor {

    private ModelProcessor() {}

    public static class LoadModelDataEvent extends Event {
        public final ModelLoader loader;

        public LoadModelDataEvent(ModelLoader loader) {
            this.loader = loader;
        }

        public BlockModelShapes getBlockModelShapes() {
            if (loader != null && loader.blockModelShapes != null) return loader.blockModelShapes;

            Minecraft mc = Minecraft.getMinecraft();
            if (mc == null) return null;

            // First texture stitch happens while ModelManager reloads, before
            // BlockRendererDispatcher exists. VintageFix skips ModelLoader, so
            // this fallback is the path that actually runs on startup.
            BlockRendererDispatcher dispatcher = mc.getBlockRendererDispatcher();
            if (dispatcher != null && dispatcher.getBlockModelShapes() != null) {
                return dispatcher.getBlockModelShapes();
            }

            Object manager = Refs.minecraftModelManager.get(mc);
            if (manager instanceof ModelManager) {
                return ((ModelManager) manager).getBlockModelShapes();
            }
            return null;
        }

        @SuppressWarnings("unchecked")
        public IModel getModel(ModelResourceLocation loc) {
            if (loader != null) {
                Map<ModelResourceLocation, IModel> stateModels =
                    (Map<ModelResourceLocation, IModel>) Refs.stateModels.get(loader);
                if (stateModels != null) {
                    IModel model = stateModels.get(loc);
                    if (model != null) return model;
                }
            }
            IModel vintage = VintageFixModels.get(loc);
            if (vintage != null) return vintage;
            try {
                return ModelLoaderRegistry.getModel(loc);
            } catch (Exception e) {
                return ModelLoaderRegistry.getModelOrMissing(loc);
            }
        }
    }

    public interface ModelRenderRegistry<T> {
        default T get(AbstractBlockRenderingHandler.BlockContext ctx) {
            return get(ctx.blockState(Geometry.Int3.zero), ctx.world, ctx.pos);
        }

        T get(IBlockState state, IBlockAccess world, BlockPos pos);
    }

    public interface ModelRenderDataExtractor<T> {
        ModelRenderKey<T> processModel(IBlockState state, ModelResourceLocation modelLoc, IModel model);
    }

    public interface ModelRenderKey<T> {
        Logger getLogger();

        default void onPreStitch(TextureMap atlas) {}

        T resolveSprites(TextureMap atlas);
    }

    public static abstract class ModelRenderRegistryRoot<T> implements ModelRenderRegistry<T> {
        public final List<ModelRenderRegistry<T>> subRegistries = new ArrayList<ModelRenderRegistry<T>>();

        @Override
        public T get(IBlockState state, IBlockAccess world, BlockPos pos) {
            for (ModelRenderRegistry<T> registry : subRegistries) {
                T value = registry.get(state, world, pos);
                if (value != null) return value;
            }
            return null;
        }

        public void addRegistry(ModelRenderRegistry<T> registry) {
            subRegistries.add(registry);
            MinecraftForge.EVENT_BUS.register(registry);
        }
    }

    public static abstract class ModelRenderRegistryBase<T> implements ModelRenderRegistry<T>, ModelRenderDataExtractor<T> {
        public Logger getLogger() {
            return null;
        }

        public String getLogName() {
            return getClass().getName();
        }

        public final Map<IBlockState, ModelRenderKey<T>> stateToKey = new HashMap<IBlockState, ModelRenderKey<T>>();
        public Map<IBlockState, T> stateToValue = Collections.emptyMap();
        private boolean scannedModels;

        protected boolean shouldInspect(IBlockState state) {
            return true;
        }

        @Override
        public T get(IBlockState state, IBlockAccess world, BlockPos pos) {
            return stateToValue.get(state);
        }

        @SubscribeEvent
        public void handleLoadModelData(LoadModelDataEvent event) {
            scanModels(event);
        }

        @SuppressWarnings("unchecked")
        private void scanModels(LoadModelDataEvent event) {
            scannedModels = true;
            stateToKey.clear();
            stateToValue = Collections.emptyMap();

            List<Map.Entry<IBlockState, ModelResourceLocation>> stateMappings =
                new ArrayList<Map.Entry<IBlockState, ModelResourceLocation>>();
            BlockModelShapes shapes = event.getBlockModelShapes();
            if (shapes == null) {
                scannedModels = false;
                return;
            }
            for (Block block : Block.REGISTRY) {
                IStateMapper mapper = (IStateMapper) shapes.getBlockStateMapper().blockStateMap.get(block);
                if (mapper == null) mapper = new DefaultStateMapper();
                stateMappings.addAll(((Map<IBlockState, ModelResourceLocation>) mapper.putStateModelLocations(block)).entrySet());
            }

            for (Map.Entry<IBlockState, ModelResourceLocation> mapping : stateMappings) {
                IBlockState state = mapping.getKey();
                if (state == null || state.getBlock() == null) continue;
                // Avoid forcing unmatched models to load, which defeats VintageFix Dynamic Resources.
                if (!shouldInspect(state)) continue;
                IModel model = event.getModel(mapping.getValue());
                if (model != null) {
                    try {
                        ModelRenderKey<T> key = processModel(state, mapping.getValue(), model);
                        if (key != null) stateToKey.put(state, key);
                    } catch (Exception e) {
                        if (getLogger() != null) getLogger().warn("Exception while trying to process model " + mapping.getValue(), e);
                    }
                }
            }
        }

        @SubscribeEvent(priority = EventPriority.LOW)
        public void handlePreStitch(TextureStitchEvent.Pre event) {
            if (!scannedModels) scanModels(new LoadModelDataEvent(null));
            for (ModelRenderKey<T> key : stateToKey.values()) key.onPreStitch(event.getMap());
        }

        @SubscribeEvent(priority = EventPriority.LOW)
        public void handlePostStitch(TextureStitchEvent.Post event) {
            Map<IBlockState, T> next = new HashMap<IBlockState, T>();
            for (Map.Entry<IBlockState, ModelRenderKey<T>> entry : stateToKey.entrySet()) {
                next.put(entry.getKey(), entry.getValue().resolveSprites(event.getMap()));
            }
            stateToValue = next;
            stateToKey.clear();
            scannedModels = false;
        }
    }

    public static abstract class ModelRenderRegistryConfigurable<T> extends ModelRenderRegistryBase<T> {
        public abstract Matchers.IBlockMatcher getMatchClasses();

        public abstract List<Matchers.ModelTextureList> getModelTextures();

        @Override
        protected boolean shouldInspect(IBlockState state) {
            return getMatchClasses().matchesClass(state.getBlock());
        }

        @Override
        public ModelRenderKey<T> processModel(IBlockState state, ModelResourceLocation modelLoc, IModel model) {
            Class<?> matchClass = getMatchClasses().matchingClass(state.getBlock());
            if (matchClass == null) return null;
            if (getLogger() != null) getLogger().log(Level.DEBUG, getLogName() + ": block state " + state.toString());
            if (getLogger() != null) getLogger().log(Level.DEBUG, getLogName() + ":       class " + state.getBlock().getClass().getName() + " matches " + matchClass.getName());

            List<Utils.Pair<net.minecraft.client.renderer.block.model.ModelBlock, net.minecraft.util.ResourceLocation>> allModels =
                new ArrayList<Utils.Pair<net.minecraft.client.renderer.block.model.ModelBlock, net.minecraft.util.ResourceLocation>>();
            Set<net.minecraft.util.ResourceLocation> seen = new HashSet<net.minecraft.util.ResourceLocation>();
            for (Utils.Pair<net.minecraft.client.renderer.block.model.ModelBlock, net.minecraft.util.ResourceLocation> pair : mods.octarinecore.client.resource.Utils.modelBlockAndLoc(model)) {
                if (seen.add(pair.second)) allModels.add(pair);
            }
            if (allModels.isEmpty()) {
                if (getLogger() != null) getLogger().log(Level.DEBUG, getLogName() + ":       no models found");
                return null;
            }

            for (Utils.Pair<net.minecraft.client.renderer.block.model.ModelBlock, net.minecraft.util.ResourceLocation> blockLoc : allModels) {
                Matchers.ModelTextureList modelMatch = null;
                for (Matchers.ModelTextureList candidate : getModelTextures()) {
                    if (mods.octarinecore.client.resource.Utils.derivesFrom(blockLoc, candidate.modelLocation)) {
                        modelMatch = candidate;
                        break;
                    }
                }
                if (modelMatch != null) {
                    if (getLogger() != null) getLogger().log(Level.DEBUG, getLogName() + ":       model " + blockLoc.second + " matches " + modelMatch.modelLocation);

                    List<Utils.Pair<String, String>> textures = new ArrayList<Utils.Pair<String, String>>();
                    for (String textureName : modelMatch.textureNames) {
                        textures.add(Utils.Pair.of(textureName, blockLoc.first.resolveTextureName(textureName)));
                    }
                    List<String> texMap = new ArrayList<String>();
                    for (Utils.Pair<String, String> texture : textures) texMap.add(texture.first + "=" + texture.second);
                    if (getLogger() != null) getLogger().log(Level.DEBUG, getLogName() + ":       textures [" + Joiner.on(", ").join(texMap) + "]");

                    boolean allPresent = true;
                    for (Utils.Pair<String, String> texture : textures) {
                        if ("missingno".equals(texture.second)) {
                            allPresent = false;
                            break;
                        }
                    }
                    if (allPresent) {
                        List<String> names = new ArrayList<String>();
                        for (Utils.Pair<String, String> texture : textures) names.add(texture.second);
                        return processModel(state, names);
                    }
                }
            }
            return null;
        }

        public abstract ModelRenderKey<T> processModel(IBlockState state, List<String> textures);
    }
}
