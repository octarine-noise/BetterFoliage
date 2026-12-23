package mods.betterfoliage.render.block.vanilla;

import net.minecraft.util.RandomSource;
import mods.betterfoliage.BetterFoliage;
import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.chunk.BlockContext;
import mods.betterfoliage.config.MainConfig;
import mods.betterfoliage.config.MiscDefaults;
import mods.betterfoliage.integration.ShadersModIntegration;
import mods.betterfoliage.model.HalfBaked;
import mods.betterfoliage.model.HalfBaked.HalfBakedQuad;
import mods.betterfoliage.model.Quads;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderData;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.model.SpriteSets.SpriteSetDelegate;
import mods.betterfoliage.model.TuftMeshes;
import mods.betterfoliage.render.lighting.VanillaVertexLighter.LightingPreferredFace;
import mods.betterfoliage.render.pipeline.Layers;
import mods.betterfoliage.render.pipeline.RenderCtxBase;
import mods.betterfoliage.resource.discovery.BakingLifecycle;
import mods.betterfoliage.resource.discovery.RuleBasedDiscovery.ParametrizedModelDiscovery;
import mods.betterfoliage.util.Caching;
import mods.betterfoliage.util.Collections;
import mods.betterfoliage.util.Misc;
import mods.betterfoliage.util.Random;
import mods.betterfoliage.util.Sprites;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.Level;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class Grass {

    private Grass() {
    }

    public static final class StandardGrassDiscovery extends ParametrizedModelDiscovery {
        public static final StandardGrassDiscovery INSTANCE = new StandardGrassDiscovery();

        private StandardGrassDiscovery() {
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
                Misc.logTextureColor(detailLogger, Level.INFO, "grass texture \"" + texture + "\"", average);
                color = Sprites.brighten(average).asColor();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            boolean noConnect = Objects.equals(params.get("no-connect"), "true");
            ctx.addReplacement(new StandardGrassKey(texture, tint, color, noConnect));
            BetterFoliage.blockTypes.grass.add(ctx.blockState);
            Layers.extendLayers(ctx.blockState.getBlock());
        }
    }

    public static final class StandardGrassKey extends HalfBaked.HalfBakedWrapperKey {
        public final ResourceLocation sprite;
        public final int tintIndex;
        public final Quads.Color avgColor;
        public final boolean noConnect;

        public StandardGrassKey(ResourceLocation sprite, int tintIndex, Quads.Color avgColor, boolean noConnect) {
            this.sprite = sprite;
            this.tintIndex = tintIndex;
            this.avgColor = avgColor;
            this.noConnect = noConnect;
        }

        public StandardGrassKey copy(ResourceLocation sprite, int tintIndex, Quads.Color avgColor, boolean noConnect) {
            return new StandardGrassKey(sprite, tintIndex, avgColor, noConnect);
        }

        public StandardGrassKey copy() {
            return copy(sprite, tintIndex, avgColor, noConnect);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof StandardGrassKey)) return false;
            StandardGrassKey that = (StandardGrassKey) o;
            return tintIndex == that.tintIndex
                    && noConnect == that.noConnect
                    && Objects.equals(sprite, that.sprite)
                    && Objects.equals(avgColor, that.avgColor);
        }

        @Override
        public int hashCode() {
            return Objects.hash(sprite, tintIndex, avgColor, noConnect);
        }

        @Override
        public String toString() {
            return "StandardGrassKey(sprite=" + sprite + ", tintIndex=" + tintIndex + ", avgColor=" + avgColor
                    + ", noConnect=" + noConnect + ")";
        }

        @Override
        public SpecialRenderModel bake(BakingLifecycle.ModelBakingContext ctx, SpecialRenderModel wrapped) {
            return new StandardGrassModel(wrapped, this);
        }
    }

    public static final class GrassRenderData implements SpecialRenderData {
        public final boolean isSnowed;
        public final Integer connectedGrassIdx;
        public final Integer tuftIdx;

        public GrassRenderData(boolean isSnowed, Integer connectedGrassIdx, Integer tuftIdx) {
            this.isSnowed = isSnowed;
            this.connectedGrassIdx = connectedGrassIdx;
            this.tuftIdx = tuftIdx;
        }

        @Override
        public boolean canRenderInLayer(RenderType layer) {
            if (connectedGrassIdx != null && layer == Layers.connectedGrass) {
                return true;
            }
            return tuftIdx != null && layer == Layers.tufts;
        }
    }

    public static final class StandardGrassModel extends HalfBaked.HalfBakedSpecialWrapper {
        public final StandardGrassKey key;
        private final Caching.LazyMapInvalidatable<StandardGrassKey, List<HalfBakedQuad>[]>.Delegate tuftNormal;
        private final Caching.LazyMapInvalidatable<StandardGrassKey, List<HalfBakedQuad>[]>.Delegate tuftSnowed;
        private final Caching.LazyMapInvalidatable<StandardGrassKey, List<HalfBakedQuad>[]>.Delegate fullBlock;
        public final LightingPreferredFace tuftLighting = new LightingPreferredFace(Direction.UP);

        public StandardGrassModel(SpecialRenderModel wrapped, StandardGrassKey key) {
            super(wrapped);
            this.key = key;
            this.tuftNormal = grassTuftMeshesNormal.delegate(key);
            this.tuftSnowed = grassTuftMeshesSnowed.delegate(key);
            this.fullBlock = grassFullBlockMeshes.delegate(key);
        }

        @Override
        public Object prepare(BlockContext.BlockCtx ctx, RandomSource random) {
            if (!MainConfig.Config.enabled.get()) {
                return null;
            }
            BlockState stateBelow = ctx.state(Direction.DOWN);
            BlockState stateAbove = ctx.state(Direction.UP);
            boolean isAir = ctx.isAir(Direction.UP);
            boolean isSnowed = MiscDefaults.isSnow(stateAbove);
            boolean connected = !key.noConnect
                    && MainConfig.Config.connectedGrass.enabled.get()
                    && (!isSnowed || MainConfig.Config.connectedGrass.snowEnabled.get())
                    && (BetterFoliage.blockTypes.grass.contains(stateBelow)
                            || BetterFoliage.blockTypes.dirt.contains(stateBelow));

            List<HalfBakedQuad>[] fullMeshes = isSnowed ? snowFullBlockMeshes.get() : fullBlock.get();
            List<HalfBakedQuad>[] tuftMeshes = isSnowed ? tuftSnowed.get() : tuftNormal.get();

            return new GrassRenderData(
                    isSnowed,
                    Collections.idxOrNull(random, fullMeshes, () -> connected),
                    Collections.idxOrNull(random, tuftMeshes, () ->
                            MainConfig.Config.shortGrass.enabled(random)
                                    && MainConfig.Config.shortGrass.grassEnabled.get()
                                    && (isAir || (isSnowed && MainConfig.Config.shortGrass.snowEnabled.get()))
                    )
            );
        }

        @Override
        public void renderLayer(RenderCtxBase ctx, Object data, RenderType layer) {
            if (data instanceof GrassRenderData) {
                GrassRenderData renderData = (GrassRenderData) data;
                if (renderData.connectedGrassIdx != null) {
                    if (layer == Layers.connectedGrass) {
                        List<HalfBakedQuad>[] meshes = renderData.isSnowed
                                ? snowFullBlockMeshes.get()
                                : fullBlock.get();
                        ctx.renderQuads(meshes[renderData.connectedGrassIdx]);
                    }
                } else {
                    super.renderLayer(ctx, data, layer);
                }
                if (renderData.tuftIdx != null && layer == Layers.tufts) {
                    ctx.vertexLighter = tuftLighting;
                    List<HalfBakedQuad>[] tuftMeshes = renderData.isSnowed ? tuftSnowed.get() : tuftNormal.get();
                    int tuftIndex = renderData.tuftIdx;
                    ShadersModIntegration.grass(ctx, MainConfig.Config.shortGrass.shaderWind.get(), () ->
                            ctx.renderQuads(tuftMeshes[tuftIndex])
                    );
                }
            } else {
                super.renderLayer(ctx, data, layer);
            }
        }

        private static final SpriteSetDelegate grassTuftSprites = new SpriteSetDelegate(
                Sprites.Atlas.BLOCKS,
                idx -> ResourceLocation.fromNamespaceAndPath(BetterFoliageMod.MOD_ID, "blocks/better_grass_long_" + idx)
        );

        private static final Caching.LazyInvalidatable<TuftMeshes.TuftShapeKey[]> grassTuftShapes =
                BetterFoliage.modelManager.lazy(() -> {
                    MainConfig.ShortGrassConfig config = MainConfig.Config.shortGrass;
                    return TuftMeshes.tuftShapeSet(
                            config.size.get(),
                            config.heightMin.get(),
                            config.heightMax.get(),
                            config.hOffset.get()
                    );
                });

        private static final Caching.LazyMapInvalidatable<StandardGrassKey, List<HalfBakedQuad>[]> grassTuftMeshesNormal =
                BetterFoliage.modelManager.lazyMap(key ->
                        TuftMeshes.buildTufts(
                                TuftMeshes.tuftModelSet(
                                        grassTuftShapes.get(),
                                        key.avgColor,
                                        key.tintIndex,
                                        idx -> grassTuftSprites.get().get(Random.randomI())
                                ),
                                false
                        )
                );

        private static final Caching.LazyMapInvalidatable<StandardGrassKey, List<HalfBakedQuad>[]> grassTuftMeshesSnowed =
                BetterFoliage.modelManager.lazyMap(key ->
                        TuftMeshes.buildTufts(
                                TuftMeshes.tuftModelSet(
                                        grassTuftShapes.get(),
                                        Quads.Color.white(),
                                        -1,
                                        idx -> grassTuftSprites.get().get(Random.randomI())
                                ),
                                false
                        )
                );

        private static final Caching.LazyMapInvalidatable<StandardGrassKey, List<HalfBakedQuad>[]> grassFullBlockMeshes =
                BetterFoliage.modelManager.lazyMap(key -> {
                    List<HalfBakedQuad>[] result = new List[64];
                    for (int i = 0; i < 64; i++) {
                        result[i] = TuftMeshes.fullCubeTextured(key.sprite, key.tintIndex);
                    }
                    return result;
                });

        private static final Caching.LazyInvalidatable<List<HalfBakedQuad>[]> snowFullBlockMeshes =
                BetterFoliage.modelManager.lazy(() -> {
                    List<HalfBakedQuad>[] result = new List[64];
                    for (int i = 0; i < 64; i++) {
                        result[i] = TuftMeshes.fullCubeTextured(ResourceLocation.parse("block/snow"), -1);
                    }
                    return result;
                });
    }
}