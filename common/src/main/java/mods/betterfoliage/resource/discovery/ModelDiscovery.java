package mods.betterfoliage.resource.discovery;

import com.google.common.base.Joiner;
import mods.betterfoliage.util.Misc;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.renderer.block.dispatch.multipart.MultiPartModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.renderer.block.dispatch.WeightedVariants;
import mods.betterfoliage.mixin.ModelBakeryAccessor;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.random.Weighted;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.logging.log4j.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ModelDiscovery {

    private ModelDiscovery() {}

    public static boolean modelDerivesFrom(ModelBakery bakery, Identifier location, Identifier target) {
        if (location.equals(target)) {
            return true;
        }
        for (Identifier ancestor : getAncestry(bakery, location)) {
            if (ancestor.equals(target)) {
                return true;
            }
        }
        return false;
    }

    public static UnbakedModel getModel(ModelBakery bakery, Identifier location) {
        ResolvedModel resolved = ((ModelBakeryAccessor) bakery).betterfoliage$getResolvedModels().get(location);
        return resolved != null ? resolved.wrapped() : null;
    }

    public static ResolvedModel getResolved(ModelBakery bakery, Identifier location) {
        return ((ModelBakeryAccessor) bakery).betterfoliage$getResolvedModels().get(location);
    }

    public static List<Identifier> getAncestry(ModelBakery bakery, Identifier location) {
        List<Identifier> result = new ArrayList<>();
        Identifier current = location;
        int guard = 0;
        while (current != null && guard++ < 64) {
            result.add(current);
            UnbakedModel model = getModel(bakery, current);
            current = model instanceof CuboidModel blockModel ? blockModel.parent() : null;
        }
        return result;
    }

    public static List<Identifier> ancestryOf(ModelBakery bakery, Identifier location) {
        return getAncestry(bakery, location);
    }

    public abstract static class AbstractModelDiscovery extends Misc.HasLogger implements BakingLifecycle.ModelDiscovery {
        @Override
        public void onModelsLoaded(
                ModelBakery bakery,
                java.util.Set<Identifier> sprites,
                Map<BlockState, BakingLifecycle.ModelBakingKey> replacements
        ) {
            Map<BlockState, BlockStateModel.UnbakedRoot> topLevelModels =
                    ((ModelBakeryAccessor) bakery).betterfoliage$getUnbakedBlockStateModels();
            for (Block block : BuiltInRegistries.BLOCK) {
                for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                    BlockStateModel.UnbakedRoot root = topLevelModels.get(state);
                    if (root == null) {
                        continue;
                    }
                    List<Variant> variants = variantsOf(root);
                    if (variants.isEmpty()) {
                        continue;
                    }
                    Map<Identifier, BakingLifecycle.ModelBakingKey> scopedReplacements = new HashMap<>();
                    Identifier firstLocation = variants.get(0).modelLocation();
                    for (Variant variant : variants) {
                        BakingLifecycle.ModelDiscoveryContext ctx = new BakingLifecycle.ModelDiscoveryContext(
                                bakery, state, variant.modelLocation(), null, sprites, scopedReplacements, detailLogger);
                        try {
                            processModel(ctx);
                        } catch (Exception e) {
                            logger.log(Level.WARN, "Discovery error in " + variant.modelLocation(), e);
                        }
                    }
                    if (variants.size() == 1) {
                        BakingLifecycle.ModelBakingKey replacement = scopedReplacements.get(firstLocation);
                        if (replacement != null) {
                            replacements.put(state, replacement);
                        }
                    } else if (!scopedReplacements.isEmpty()) {
                        replacements.put(state, new VanillaWrappers.WeightedUnbakedKey(scopedReplacements));
                        BakingLifecycle.ModelBakingKey first = scopedReplacements.get(firstLocation);
                        if (first != null) {
                            mods.betterfoliage.BetterFoliage.blockTypes.stateKeys.put(state, first);
                        }
                    }
                }
            }
        }

        public void processModel(BakingLifecycle.ModelDiscoveryContext ctx) {
            processContainerModel(ctx);
        }

        public void processContainerModel(BakingLifecycle.ModelDiscoveryContext ctx) {
        }
    }

    static List<Variant> variantsOf(BlockStateModel.UnbakedRoot root) {
        List<Variant> result = new ArrayList<>();
        if (root instanceof MultiPartModel.Unbaked multipart) {
            for (MultiPartModel.Selector<BlockStateModel.Unbaked> selector :
                    ((mods.betterfoliage.mixin.MultiPartUnbakedAccessor) multipart).betterfoliage$getSelectors()) {
                collectVariants(selector.model(), result);
            }
        } else if (root instanceof BlockStateModel.SimpleCachedUnbakedRoot cached) {
            collectVariants(((mods.betterfoliage.mixin.SimpleCachedUnbakedRootAccessor) cached).betterfoliage$getContents(), result);
        }
        return result;
    }

    static void collectVariants(BlockStateModel.Unbaked unbaked, List<Variant> result) {
        if (unbaked instanceof SingleVariant.Unbaked single) {
            result.add(single.variant());
        } else if (unbaked instanceof WeightedVariants.Unbaked weighted) {
            for (Weighted<BlockStateModel.Unbaked> entry : weighted.entries().unwrap()) {
                collectVariants(entry.value(), result);
            }
        }
    }

    public abstract static class ConfigurableModelDiscovery extends AbstractModelDiscovery {
        public abstract Matchers.IBlockMatcher getMatchClasses();

        public abstract List<Matchers.ModelTextureList> getModelTextures();

        public abstract void processModel(
                BakingLifecycle.ModelDiscoveryContext ctx,
                List<Identifier> textureMatch
        );

        @Override
        public void processModel(BakingLifecycle.ModelDiscoveryContext ctx) {
            UnbakedModel model = ctx.getUnbaked();
            if (model instanceof CuboidModel) {
                Class<?> matchClass = getMatchClasses().matchingClass(ctx.blockState.getBlock());
                if (matchClass == null) {
                    return;
                }

                detailLogger.log(Level.INFO, "block state " + ctx.blockState);
                detailLogger.log(Level.INFO, "      model " + ctx.modelLocation);
                detailLogger.log(Level.INFO, "      class " + ctx.blockState.getBlock().getClass().getName()
                        + " matches " + matchClass.getName());

                List<Identifier> ancestry = getAncestry(ctx.bakery, ctx.modelLocation);
                List<Matchers.ModelTextureList> matches = new ArrayList<>();
                for (Matchers.ModelTextureList matcher : getModelTextures()) {
                    if (ancestry.contains(matcher.modelLocation)) {
                        matches.add(matcher);
                    }
                }
                for (Matchers.ModelTextureList match : matches) {
                    detailLogger.log(Level.INFO, "      model " + model + " matches " + match.modelLocation);

                    List<Identifier> textures = new ArrayList<>();
                    List<String> texDebug = new ArrayList<>();
                    boolean allValid = true;
                    TextureSlots slots = ctx.getResolved() != null
                            ? ctx.getResolved().getTopTextureSlots()
                            : TextureSlots.EMPTY;
                    for (String textureName : match.textureNames) {
                        var material = slots.getMaterial(textureName);
                        Identifier tex = material != null ? material.sprite() : MissingTextureAtlasSprite.getLocation();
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
