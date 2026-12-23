package mods.betterfoliage.render.block.vanilla;

import mods.betterfoliage.BetterFoliage;
import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.chunk.BlockContext;
import mods.betterfoliage.config.MainConfig;
import mods.betterfoliage.config.MiscDefaults;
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
import mods.betterfoliage.util.Geometry;
import mods.betterfoliage.util.Random;
import mods.betterfoliage.util.Sprites;
import net.minecraft.world.level.material.Material;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class Sand {

    private Sand() {
    }

    public static final class StandardSandDiscovery extends ParametrizedModelDiscovery {
        public static final StandardSandDiscovery INSTANCE = new StandardSandDiscovery();

        private StandardSandDiscovery() {
        }

        @Override
        public void processModel(BakingLifecycle.ModelDiscoveryContext ctx, Map<String, String> params) {
            ctx.addReplacement(StandardSandKey.INSTANCE);
            Layers.extendLayers(ctx.blockState.getBlock());
        }
    }

    public static final class StandardSandKey extends HalfBaked.HalfBakedWrapperKey {
        public static final StandardSandKey INSTANCE = new StandardSandKey();

        private StandardSandKey() {
        }

        @Override
        public SpecialRenderModel bake(BakingLifecycle.ModelBakingContext ctx, SpecialRenderModel wrapped) {
            return new StandardSandModel(wrapped);
        }
    }

    public static final class SandRenderData implements SpecialRenderData {
        public final Integer[] crustIdx;
        public final Integer[] tuftIdx;

        public SandRenderData(Integer[] crustIdx, Integer[] tuftIdx) {
            this.crustIdx = crustIdx;
            this.tuftIdx = tuftIdx;
        }

        @Override
        public boolean canRenderInLayer(RenderType layer) {
            boolean hasCoral = false;
            for (int i = 0; i < 6; i++) {
                if (crustIdx[i] != null || tuftIdx[i] != null) {
                    hasCoral = true;
                    break;
                }
            }
            return hasCoral && layer == Layers.coral;
        }
    }

    public static final class StandardSandModel extends HalfBaked.HalfBakedSpecialWrapper {
        public final LightingPreferredFace[] coralLighting = Collections.mapArray(
                Geometry.allDirections,
                LightingPreferredFace[]::new,
                LightingPreferredFace::new
        );

        public StandardSandModel(SpecialRenderModel wrapped) {
            super(wrapped);
        }

        @Override
        public Object prepare(BlockContext.BlockCtx ctx, java.util.Random random) {
            if (!MainConfig.Config.enabled.get()) {
                return null;
            }
            if (!MainConfig.Config.coral.enabled(random)) {
                return null;
            }
            if (ctx.getBiome() == null || !MiscDefaults.SALTWATER_BIOMES.contains(ctx.getBiome().getBiomeCategory())) {
                return null;
            }

            Integer[] crustIdx = new Integer[6];
            Integer[] tuftIdx = new Integer[6];
            Arrays.fill(crustIdx, null);
            Arrays.fill(tuftIdx, null);

            List<Direction> coralFaces = new ArrayList<>();
            for (Direction face : Geometry.allDirections) {
                if (random.nextInt(64) < MainConfig.Config.coral.chance.get()) {
                    coralFaces.add(face);
                }
            }
            for (Direction face : coralFaces) {
                boolean isWater = ctx.state(face).getMaterial() == Material.WATER;
                boolean isDeepWater = isWater && ctx.offset(face).state(Direction.UP).getMaterial() == Material.WATER;
                if (isDeepWater) {
                    int ordinal = face.ordinal();
                    crustIdx[ordinal] = Collections.idx(random, coralCrustModels.get());
                    tuftIdx[ordinal] = Collections.idx(random, coralTuftModels.get());
                }
            }
            return new SandRenderData(crustIdx, tuftIdx);
        }

        @Override
        public void renderLayer(RenderCtxBase ctx, Object data, RenderType layer) {
            super.renderLayer(ctx, data, layer);
            if (data instanceof SandRenderData && layer == Layers.coral) {
                SandRenderData renderData = (SandRenderData) data;
                for (int face = 0; face < 6; face++) {
                    ctx.vertexLighter = coralLighting[face];
                    if (renderData.crustIdx[face] != null) {
                        ctx.renderQuads(coralCrustModels.get()[face][renderData.crustIdx[face]]);
                    }
                    if (renderData.tuftIdx[face] != null) {
                        ctx.renderQuads(coralTuftModels.get()[face][renderData.tuftIdx[face]]);
                    }
                }
            }
        }

        private static final SpriteSetDelegate coralTuftSprites = new SpriteSetDelegate(
                Sprites.Atlas.BLOCKS,
                idx -> new ResourceLocation(BetterFoliageMod.MOD_ID, "blocks/better_coral_" + idx)
        );

        private static final SpriteSetDelegate coralCrustSprites = new SpriteSetDelegate(
                Sprites.Atlas.BLOCKS,
                idx -> new ResourceLocation(BetterFoliageMod.MOD_ID, "blocks/better_crust_" + idx)
        );

        private static final Caching.LazyInvalidatable<List<HalfBakedQuad>[][]> coralTuftModels =
                BetterFoliage.modelManager.lazy(() -> {
                    MainConfig.CoralConfig config = MainConfig.Config.coral;
                    TuftMeshes.TuftShapeKey[] shapes = TuftMeshes.tuftShapeSet(
                            config.size.get(),
                            1.0,
                            1.0,
                            config.hOffset.get()
                    );
                    List<HalfBakedQuad>[][] byFace = new List[Geometry.allDirections.length][];
                    for (Direction face : Geometry.allDirections) {
                        List<List<Quads.Quad>> models = TuftMeshes.tuftModelSet(
                                shapes,
                                Quads.Color.white(),
                                -1,
                                idx -> coralTuftSprites.get().get(Random.randomI())
                        );
                        byFace[face.ordinal()] = TuftMeshes.buildTufts(
                                TuftMeshes.transform(models, (quad, index) ->
                                        quad.rotate(Geometry.Rotation.fromUp[face.ordinal()])
                                ),
                                false
                        );
                    }
                    return byFace;
                });

        @SuppressWarnings("unchecked")
        private static final Caching.LazyInvalidatable<List<HalfBakedQuad>[][]> coralCrustModels =
                BetterFoliage.modelManager.lazy(() -> {
                    MainConfig.CoralConfig config = MainConfig.Config.coral;
                    List<HalfBakedQuad>[][] byFace = new List[Geometry.allDirections.length][];
                    for (Direction face : Geometry.allDirections) {
                        List<HalfBakedQuad>[] variants = new List[64];
                        for (int idx = 0; idx < 64; idx++) {
                            Quads.Quad quad = Quads.Quad.horizontalRectangle(-0.5, -0.5, 0.5, 0.5, 0.0)
                                    .scale(config.crustSize.get())
                                    .move(Collections.Pair.of(0.5 + Random.randomD(0.01, config.vOffset.get()), Direction.UP))
                                    .rotate(Geometry.Rotation.fromUp[face.ordinal()])
                                    .mirrorUV(Random.randomB(), Random.randomB())
                                    .rotateUV(Random.randomI(0, 4))
                                    .sprite(coralCrustSprites.get().get(idx))
                                    .colorAndIndex(null);
                            List<Quads.Quad> quadList = new ArrayList<>();
                            quadList.add(quad);
                            variants[idx] = HalfBaked.bake(quadList, false);
                        }
                        byFace[face.ordinal()] = variants;
                    }
                    return byFace;
                });
    }
}