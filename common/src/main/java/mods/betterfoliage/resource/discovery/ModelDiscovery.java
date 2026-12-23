package mods.betterfoliage.resource.discovery;

import com.google.common.base.Joiner;
import mods.betterfoliage.BetterFoliage;
import mods.betterfoliage.util.Misc;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.resources.model.UnbakedModel;
import mods.betterfoliage.mixin.ModelBakeryAccessor;
import net.minecraft.client.renderer.block.model.MultiVariant;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import mods.betterfoliage.mixin.BlockModelAccessor;
import net.minecraft.core.registries.BuiltInRegistries;
import org.apache.logging.log4j.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ModelDiscovery {

    private ModelDiscovery() {}

    public static boolean modelDerivesFrom(ModelBakery bakery, BlockModel model, ResourceLocation location, ResourceLocation target) {
        if (location.equals(target)) {
            return true;
        }
        ResourceLocation parentLocation = ((BlockModelAccessor) model).betterfoliage$getParentLocation();
        if (parentLocation == null) {
            return false;
        }
        UnbakedModel parentModel = getModel(bakery, parentLocation);
        BlockModel parent = parentModel instanceof BlockModel ? (BlockModel) parentModel : null;
        if (parent == null) {
            return false;
        }
        return modelDerivesFrom(bakery, parent, parentLocation, target);
    }

    public static UnbakedModel getModel(ModelBakery bakery, ResourceLocation location) {
        return ((ModelBakeryAccessor) bakery).betterfoliage$getModel(location);
    }

    public static List<ResourceLocation> getAncestry(ModelBakery bakery, ResourceLocation location) {
        if (!(getModel(bakery, location) instanceof BlockModel model)) {
            List<ResourceLocation> result = new ArrayList<>();
            result.add(location);
            return result;
        }
        List<ResourceLocation> parentAncestry;
        ResourceLocation parentLocation = ((BlockModelAccessor) model).betterfoliage$getParentLocation();
        if (parentLocation != null) {
            parentAncestry = getAncestry(bakery, parentLocation);
        } else {
            parentAncestry = new ArrayList<>();
        }
        List<ResourceLocation> result = new ArrayList<>();
        result.add(location);
        result.addAll(parentAncestry);
        return result;
    }

    public abstract static class AbstractModelDiscovery extends Misc.HasLogger implements BakingLifecycle.ModelDiscovery {
        @Override
        public void onModelsLoaded(
                ModelBakery bakery,
                java.util.Set<ResourceLocation> sprites,
                Map<ModelResourceLocation, BakingLifecycle.ModelBakingKey> replacements
        ) {
            Map<ModelResourceLocation, UnbakedModel> topLevelModels = ((ModelBakeryAccessor) bakery).betterfoliage$getTopLevelModels();
            for (Block block : BuiltInRegistries.BLOCK) {
                for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                    ModelResourceLocation location = BlockModelShaper.stateToModelLocation(state);
                    UnbakedModel model = topLevelModels.get(location);
                    if (model == null) {
                        continue;
                    }
                    // Top-level models are not addressable by a ResourceLocation, use the id of the state definition
                    Map<ResourceLocation, BakingLifecycle.ModelBakingKey> topLevelReplacement = new HashMap<>(1);
                    BakingLifecycle.ModelDiscoveryContext ctx = new BakingLifecycle.ModelDiscoveryContext(
                            bakery, state, location.id(), model, sprites, topLevelReplacement, detailLogger);
                    try {
                        processModel(ctx);
                    } catch (Exception e) {
                        logger.log(Level.WARN, "Discovery error in " + location, e);
                    }
                    BakingLifecycle.ModelBakingKey replacement = topLevelReplacement.get(location.id());
                    if (replacement != null) {
                        replacements.put(location, replacement);
                    }
                }
            }
        }

        public void processModel(BakingLifecycle.ModelDiscoveryContext ctx) {
            processContainerModel(ctx);
        }

        public void processContainerModel(BakingLifecycle.ModelDiscoveryContext ctx) {
            net.minecraft.client.resources.model.UnbakedModel model = ctx.getUnbaked();
            if (model instanceof MultiVariant) {
                MultiVariant variantList = (MultiVariant) model;
                Map<ResourceLocation, BakingLifecycle.ModelBakingKey> scopedReplacements = new HashMap<>();
                for (net.minecraft.client.renderer.block.model.Variant variant : variantList.getVariants()) {
                    processModel(ctx.copy(
                            ctx.bakery,
                            ctx.blockState,
                            variant.getModelLocation(),
                            ctx.sprites,
                            scopedReplacements,
                            ctx.logger
                    ));
                }
                if (!scopedReplacements.isEmpty()) {
                    ctx.addReplacement(new VanillaWrappers.WeightedUnbakedKey(scopedReplacements), false);
                }
            }
        }
    }

    public abstract static class ConfigurableModelDiscovery extends AbstractModelDiscovery {
        public abstract Matchers.IBlockMatcher getMatchClasses();

        public abstract List<Matchers.ModelTextureList> getModelTextures();

        public abstract void processModel(
                BakingLifecycle.ModelDiscoveryContext ctx,
                List<ResourceLocation> textureMatch
        );

        @Override
        public void processModel(BakingLifecycle.ModelDiscoveryContext ctx) {
            net.minecraft.client.resources.model.UnbakedModel model = ctx.getUnbaked();
            if (model instanceof BlockModel) {
                BlockModel blockModel = (BlockModel) model;
                Class<?> matchClass = getMatchClasses().matchingClass(ctx.blockState.getBlock());
                if (matchClass == null) {
                    return;
                }

                detailLogger.log(Level.INFO, "block state " + ctx.blockState);
                detailLogger.log(Level.INFO, "      model " + ctx.modelLocation);
                detailLogger.log(Level.INFO, "      class " + ctx.blockState.getBlock().getClass().getName()
                        + " matches " + matchClass.getName());

                List<ResourceLocation> ancestry = getAncestry(ctx.bakery, ctx.modelLocation);
                List<Matchers.ModelTextureList> matches = new ArrayList<>();
                for (Matchers.ModelTextureList matcher : getModelTextures()) {
                    if (ancestry.contains(matcher.modelLocation)) {
                        matches.add(matcher);
                    }
                }
                for (Matchers.ModelTextureList match : matches) {
                    detailLogger.log(Level.INFO, "      model " + model + " matches " + match.modelLocation);

                    List<ResourceLocation> textures = new ArrayList<>();
                    List<String> texDebug = new ArrayList<>();
                    boolean allValid = true;
                    for (String textureName : match.textureNames) {
                        net.minecraft.client.resources.model.Material material = blockModel.getMaterial(textureName);
                        ResourceLocation tex = material.texture();
                        texDebug.add(textureName + "=" + tex);
                        if (tex.equals(MissingTextureAtlasSprite.getLocation())) {
                            allValid = false;
                        }
                        textures.add(tex);
                    }
                    String texMapString = Joiner.on(", ").join(texDebug);
                    detailLogger.log(Level.INFO, "    sprites [" + texMapString + "]");

                    if (allValid) {
                        processModel(ctx, textures);
                    }
                }
                if (matches.isEmpty()) {
                    String chain = Joiner.on(" -> ").join(ancestry);
                    detailLogger.log(Level.INFO, "      no matches for model " + ctx.modelLocation
                            + ", inheritance chain " + chain);
                }
            }
            super.processModel(ctx);
        }
    }
}