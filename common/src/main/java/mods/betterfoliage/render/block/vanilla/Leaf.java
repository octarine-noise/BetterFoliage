package mods.betterfoliage.render.block.vanilla;

import mods.betterfoliage.BetterFoliage;
import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.config.MainConfig;
import mods.betterfoliage.config.MiscDefaults;
import mods.betterfoliage.integration.ShadersModIntegration;
import mods.betterfoliage.model.HalfBaked;
import mods.betterfoliage.model.HalfBaked.HalfBakedQuad;
import mods.betterfoliage.model.Quads;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.model.SpriteSets.SpriteSetDelegate;
import mods.betterfoliage.model.TuftMeshes;
import mods.betterfoliage.render.lighting.VanillaVertexLighter;
import mods.betterfoliage.render.particle.LeafParticleRegistry.LeafBlockModel;
import mods.betterfoliage.render.particle.LeafParticleRegistry.LeafParticleKey;
import mods.betterfoliage.render.pipeline.RenderCtxBase;
import mods.betterfoliage.resource.discovery.BakingLifecycle;
import mods.betterfoliage.resource.discovery.RuleBasedDiscovery.ParametrizedModelDiscovery;
import mods.betterfoliage.resource.generated.GeneratedLeafSprite;
import mods.betterfoliage.util.Caching;
import mods.betterfoliage.util.Misc;
import mods.betterfoliage.util.Sprites;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.Level;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class Leaf {

    private Leaf() {
    }

    public static final class StandardLeafDiscovery extends ParametrizedModelDiscovery {
        public static final StandardLeafDiscovery INSTANCE = new StandardLeafDiscovery();

        private StandardLeafDiscovery() {
        }

        @Override
        public void processModel(BakingLifecycle.ModelDiscoveryContext ctx, Map<String, String> params) {
            ResourceLocation texture = location(params, "texture");
            if (texture == null) {
                return;
            }
            Integer tint = getInt(params, "tint");
            if (tint == null) {
                tint = -1;
            }
            Quads.Color color;
            try {
                Quads.HSB average = Sprites.averageHSB(Sprites.Atlas.BLOCKS.file(texture));
                Misc.logTextureColor(detailLogger, Level.INFO, "leaf texture \"" + texture + "\"", average);
                color = Sprites.brighten(average).asColor();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            String leafType = params.getOrDefault("particle", "default");
            ResourceLocation generated = new GeneratedLeafSprite(texture, leafType)
                    .register(BetterFoliage.generatedPack);
            ctx.sprites.add(generated);
            detailLogger.log(Level.INFO, "     particle " + leafType);
            ctx.addReplacement(new StandardLeafKey(generated, leafType, tint, color));
            BetterFoliage.blockTypes.leaf.add(ctx.blockState);
        }
    }

    public static final class StandardLeafKey extends HalfBaked.HalfBakedWrapperKey implements LeafParticleKey {
        public final ResourceLocation roundLeafTexture;
        public final String leafType;
        public final int tintIndex;
        public final Quads.Color avgColor;

        public StandardLeafKey(ResourceLocation roundLeafTexture, String leafType, int tintIndex, Quads.Color avgColor) {
            this.roundLeafTexture = roundLeafTexture;
            this.leafType = leafType;
            this.tintIndex = tintIndex;
            this.avgColor = avgColor;
        }

        public StandardLeafKey copy(ResourceLocation roundLeafTexture, String leafType, int tintIndex, Quads.Color avgColor) {
            return new StandardLeafKey(roundLeafTexture, leafType, tintIndex, avgColor);
        }

        public StandardLeafKey copy() {
            return copy(roundLeafTexture, leafType, tintIndex, avgColor);
        }

        @Override
        public String getLeafType() {
            return leafType;
        }

        @Override
        public int getTintIndex() {
            return tintIndex;
        }

        @Override
        public Quads.Color getAvgColor() {
            return avgColor;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof StandardLeafKey)) return false;
            StandardLeafKey that = (StandardLeafKey) o;
            return tintIndex == that.tintIndex
                    && Objects.equals(roundLeafTexture, that.roundLeafTexture)
                    && Objects.equals(leafType, that.leafType)
                    && Objects.equals(avgColor, that.avgColor);
        }

        @Override
        public int hashCode() {
            return Objects.hash(roundLeafTexture, leafType, tintIndex, avgColor);
        }

        @Override
        public String toString() {
            return "StandardLeafKey(roundLeafTexture=" + roundLeafTexture + ", leafType=" + leafType
                    + ", tintIndex=" + tintIndex + ", avgColor=" + avgColor + ")";
        }

        @Override
        public SpecialRenderModel bake(BakingLifecycle.ModelBakingContext ctx, SpecialRenderModel wrapped) {
            return new StandardLeafModel(wrapped, this);
        }
    }

    public static final class StandardLeafModel extends HalfBaked.HalfBakedSpecialWrapper implements LeafBlockModel {
        public final StandardLeafKey key;
        private final Caching.LazyMapInvalidatable<StandardLeafKey, List<HalfBakedQuad>[]>.Delegate leafNormal;
        private final Caching.LazyMapInvalidatable<StandardLeafKey, List<HalfBakedQuad>[]>.Delegate leafSnowed;

        public StandardLeafModel(SpecialRenderModel model, StandardLeafKey key) {
            super(model);
            this.key = key;
            this.leafNormal = leafModelsNormal.delegate(key);
            this.leafSnowed = leafModelsSnowed.delegate(key);
        }

        @Override
        public StandardLeafKey getKey() {
            return key;
        }

        @Override
        public void renderLayer(RenderCtxBase ctx, Object data, RenderType layer) {
            ShadersModIntegration.leaves(ctx, true, () -> {
                super.renderLayer(ctx, data, layer);
                if (!MainConfig.Config.enabled.get() || !MainConfig.Config.leaves.enabled.get()) {
                    return;
                }
                ctx.vertexLighter = VanillaVertexLighter.RoundLeafLightingPreferUp.INSTANCE;
                int leafIdx = ctx.random.nextInt(64);
                ctx.renderQuads(leafNormal.get()[leafIdx]);
                if (MainConfig.Config.leaves.snowEnabled.get()
                        && MiscDefaults.isSnow(ctx.state(Direction.UP))) {
                    ctx.renderQuads(leafSnowed.get()[leafIdx]);
                }
            });
        }

        private static final SpriteSetDelegate leafSpritesSnowed = new SpriteSetDelegate(
                Sprites.Atlas.BLOCKS,
                idx -> ResourceLocation.fromNamespaceAndPath(BetterFoliageMod.MOD_ID, "blocks/better_leaves_snowed_" + idx)
        );

        private static final Caching.LazyInvalidatable<List<List<Quads.Quad>>> leafModelsBase =
                BetterFoliage.modelManager.lazy(() -> {
                    MainConfig.LeavesConfig config = MainConfig.Config.leaves;
                    return TuftMeshes.crossModelsRaw(
                            64,
                            config.size.get(),
                            config.hOffset.get(),
                            config.vOffset.get()
                    );
                });

        private static final Caching.LazyMapInvalidatable<StandardLeafKey, List<HalfBakedQuad>[]> leafModelsNormal =
                BetterFoliage.modelManager.lazyMap(key ->
                        TuftMeshes.crossModelsTextured(
                                leafModelsBase.get(),
                                Quads.Color.white(),
                                key.tintIndex,
                                true,
                                idx -> key.roundLeafTexture
                        )
                );

        private static final Caching.LazyMapInvalidatable<StandardLeafKey, List<HalfBakedQuad>[]> leafModelsSnowed =
                BetterFoliage.modelManager.lazyMap(key ->
                        TuftMeshes.crossModelsTextured(
                                leafModelsBase.get(),
                                Quads.Color.white(),
                                -1,
                                false,
                                idx -> leafSpritesSnowed.get().get(idx).contents().name()
                        )
                );
    }
}