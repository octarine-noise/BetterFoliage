package mods.betterfoliage.render.block.vanilla;

import net.minecraft.util.RandomSource;
import mods.betterfoliage.BetterFoliage;
import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.chunk.BlockContext;
import mods.betterfoliage.config.MainConfig;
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
import mods.betterfoliage.util.Random;
import mods.betterfoliage.util.Sprites;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class Mycelium {

    private Mycelium() {
    }

    public static final class StandardMyceliumDiscovery extends ParametrizedModelDiscovery {
        public static final StandardMyceliumDiscovery INSTANCE = new StandardMyceliumDiscovery();

        private StandardMyceliumDiscovery() {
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
                color = Sprites.brighten(
                        Sprites.averageHSB(Sprites.Atlas.BLOCKS.file(texture)),
                        1.5f,
                        0.1f,
                        0.9f
                ).asColor();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            ctx.addReplacement(new StandardMyceliumKey(texture, tint, color));
            Layers.extendLayers(ctx.blockState.getBlock());
        }
    }

    public static final class StandardMyceliumKey extends HalfBaked.HalfBakedWrapperKey {
        public final ResourceLocation sprite;
        public final int tintIndex;
        public final Quads.Color avgColor;

        public StandardMyceliumKey(ResourceLocation sprite, int tintIndex, Quads.Color avgColor) {
            this.sprite = sprite;
            this.tintIndex = tintIndex;
            this.avgColor = avgColor;
        }

        public StandardMyceliumKey copy(ResourceLocation sprite, int tintIndex, Quads.Color avgColor) {
            return new StandardMyceliumKey(sprite, tintIndex, avgColor);
        }

        public StandardMyceliumKey copy() {
            return copy(sprite, tintIndex, avgColor);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof StandardMyceliumKey)) return false;
            StandardMyceliumKey that = (StandardMyceliumKey) o;
            return tintIndex == that.tintIndex
                    && Objects.equals(sprite, that.sprite)
                    && Objects.equals(avgColor, that.avgColor);
        }

        @Override
        public int hashCode() {
            return Objects.hash(sprite, tintIndex, avgColor);
        }

        @Override
        public String toString() {
            return "StandardMyceliumKey(sprite=" + sprite + ", tintIndex=" + tintIndex + ", avgColor=" + avgColor + ")";
        }

        @Override
        public SpecialRenderModel bake(BakingLifecycle.ModelBakingContext ctx, SpecialRenderModel wrapped) {
            return new StandardMyceliumModel(wrapped, this);
        }
    }

    public static final class MyceliumRenderData implements SpecialRenderData {
        public final Integer tuftIndex;

        public MyceliumRenderData(Integer tuftIndex) {
            this.tuftIndex = tuftIndex;
        }

        @Override
        public boolean canRenderInLayer(RenderType layer) {
            return tuftIndex != null && layer == Layers.tufts;
        }
    }

    public static final class StandardMyceliumModel extends HalfBaked.HalfBakedSpecialWrapper {
        private final Caching.LazyMapInvalidatable<StandardMyceliumKey, List<HalfBakedQuad>[]>.Delegate tuftModels;
        public final LightingPreferredFace tuftLighting = new LightingPreferredFace(Direction.UP);

        public StandardMyceliumModel(SpecialRenderModel wrapped, StandardMyceliumKey key) {
            super(wrapped);
            this.tuftModels = myceliumTuftModels.delegate(key);
        }

        @Override
        public Object prepare(BlockContext.BlockCtx ctx, RandomSource random) {
            if (!MainConfig.Config.enabled.get()) {
                return null;
            }
            return new MyceliumRenderData(
                    Collections.idxOrNull(random, tuftModels.get(), () ->
                            MainConfig.Config.shortGrass.enabled(random)
                                    && MainConfig.Config.shortGrass.myceliumEnabled.get()
                                    && ctx.state(Direction.UP).isAir()
                    )
            );
        }

        @Override
        public void renderLayer(RenderCtxBase ctx, Object data, RenderType layer) {
            super.renderLayer(ctx, data, layer);
            if (data instanceof MyceliumRenderData) {
                MyceliumRenderData renderData = (MyceliumRenderData) data;
                if (renderData.tuftIndex != null && layer == Layers.tufts) {
                    ctx.vertexLighter = tuftLighting;
                    ctx.renderQuads(tuftModels.get()[renderData.tuftIndex]);
                }
            }
        }

        private static final SpriteSetDelegate myceliumTuftSprites = new SpriteSetDelegate(
                Sprites.Atlas.BLOCKS,
                idx -> ResourceLocation.fromNamespaceAndPath(BetterFoliageMod.MOD_ID, "blocks/better_mycel_" + idx)
        );

        private static final Caching.LazyInvalidatable<TuftMeshes.TuftShapeKey[]> myceliumTuftShapes =
                BetterFoliage.modelManager.lazy(() -> {
                    MainConfig.ShortGrassConfig config = MainConfig.Config.shortGrass;
                    return TuftMeshes.tuftShapeSet(
                            config.size.get(),
                            config.heightMin.get(),
                            config.heightMax.get(),
                            config.hOffset.get()
                    );
                });

        private static final Caching.LazyMapInvalidatable<StandardMyceliumKey, List<HalfBakedQuad>[]> myceliumTuftModels =
                BetterFoliage.modelManager.lazyMap(key ->
                        TuftMeshes.buildTufts(
                                TuftMeshes.tuftModelSet(
                                        myceliumTuftShapes.get(),
                                        key.avgColor,
                                        key.tintIndex,
                                        idx -> myceliumTuftSprites.get().get(Random.randomI())
                                ),
                                false
                        )
                );
    }
}