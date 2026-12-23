package mods.betterfoliage.render.block.vanilla;

import net.minecraft.util.RandomSource;
import mods.betterfoliage.BetterFoliage;
import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.chunk.BlockContext;
import mods.betterfoliage.config.MainConfig;
import mods.betterfoliage.model.HalfBaked;
import mods.betterfoliage.model.HalfBaked.HalfBakedQuad;
import mods.betterfoliage.model.Quads;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.model.SpriteSets.SpriteSetDelegate;
import mods.betterfoliage.model.TuftMeshes;
import mods.betterfoliage.render.lighting.VanillaVertexLighter.LightingPreferredFace;
import mods.betterfoliage.render.lighting.VanillaVertexLighter;
import mods.betterfoliage.render.pipeline.RenderCtxBase;
import mods.betterfoliage.resource.discovery.BakingLifecycle;
import mods.betterfoliage.resource.discovery.RuleBasedDiscovery.ParametrizedModelDiscovery;
import mods.betterfoliage.util.Caching;
import mods.betterfoliage.util.Collections;
import mods.betterfoliage.util.Geometry;
import mods.betterfoliage.util.Random;
import mods.betterfoliage.util.Sprites;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;

public final class Cactus {

    private Cactus() {
    }

    public static final class StandardCactusDiscovery extends ParametrizedModelDiscovery {
        public static final StandardCactusDiscovery INSTANCE = new StandardCactusDiscovery();

        private StandardCactusDiscovery() {
        }

        @Override
        public void processModel(BakingLifecycle.ModelDiscoveryContext ctx, Map<String, String> params) {
            ctx.addReplacement(StandardCactusKey.INSTANCE);
            ctx.sprites.add(StandardCactusModel.cactusCrossSprite);
        }
    }

    public static final class StandardCactusKey extends HalfBaked.HalfBakedWrapperKey {
        public static final StandardCactusKey INSTANCE = new StandardCactusKey();

        private StandardCactusKey() {
        }

        @Override
        public SpecialRenderModel bake(BakingLifecycle.ModelBakingContext ctx, SpecialRenderModel wrapped) {
            return new StandardCactusModel(wrapped);
        }
    }

    public static final class CactusRenderData {
        public final int armSide;
        public final int armIdx;
        public final int crossIdx;

        public CactusRenderData(int armSide, int armIdx, int crossIdx) {
            this.armSide = armSide;
            this.armIdx = armIdx;
            this.crossIdx = crossIdx;
        }
    }

    public static final class StandardCactusModel extends HalfBaked.HalfBakedSpecialWrapper {
        public final LightingPreferredFace[] armLighting;

        public StandardCactusModel(SpecialRenderModel wrapped) {
            super(wrapped);
            armLighting = Collections.mapArray(
                    Geometry.horizontalDirections.toArray(new Direction[0]),
                    LightingPreferredFace[]::new,
                    LightingPreferredFace::new
            );
        }

        @Override
        public Object prepare(BlockContext.BlockCtx ctx, RandomSource random) {
            if (!MainConfig.Config.enabled.get() || !MainConfig.Config.cactus.enabled.get()) {
                return null;
            }
            return new CactusRenderData(
                    random.nextInt() & 3,
                    Collections.idx(random, cactusArmModels.get()),
                    Collections.idx(random, cactusCrossModels.get())
            );
        }

        @Override
        public void renderLayer(RenderCtxBase ctx, Object data, RenderType layer) {
            super.renderLayer(ctx, data, layer);
            if (data instanceof CactusRenderData) {
                CactusRenderData renderData = (CactusRenderData) data;
                ctx.vertexLighter = armLighting[renderData.armSide];
                ctx.renderQuads(cactusArmModels.get()[renderData.armSide][renderData.armIdx]);
                ctx.vertexLighter = VanillaVertexLighter.RoundLeafLighting.INSTANCE;
                ctx.renderQuads(cactusCrossModels.get()[renderData.crossIdx]);
            }
        }

        public static final ResourceLocation cactusCrossSprite =
                ResourceLocation.fromNamespaceAndPath(BetterFoliageMod.MOD_ID, "blocks/better_cactus");

        private static final SpriteSetDelegate cactusArmSprites = new SpriteSetDelegate(
                Sprites.Atlas.BLOCKS,
                idx -> ResourceLocation.fromNamespaceAndPath(BetterFoliageMod.MOD_ID, "blocks/better_cactus_arm_" + idx)
        );

        @SuppressWarnings("unchecked")
        private static final Caching.LazyInvalidatable<List<HalfBakedQuad>[][]> cactusArmModels =
                BetterFoliage.modelManager.lazy(() -> {
                    MainConfig.CactusConfig config = MainConfig.Config.cactus;
                    TuftMeshes.TuftShapeKey[] shapes = TuftMeshes.tuftShapeSet(0.8, 0.8, 0.8, 0.2);
                    List<List<Quads.Quad>> models = TuftMeshes.tuftModelSet(
                            shapes,
                            Quads.Color.white(),
                            -1,
                            idx -> cactusArmSprites.get().get(Random.randomI())
                    );
                    List<HalfBakedQuad>[][] result = new List[Geometry.horizontalDirections.size()][];
                    int sideIdx = 0;
                    for (Direction side : Geometry.horizontalDirections) {
                        result[sideIdx] = TuftMeshes.buildTufts(
                                TuftMeshes.transform(models, (quad, index) ->
                                        quad.move(Collections.Pair.of(0.0625, Direction.DOWN))
                                                .rotate(Geometry.Rotation.fromUp[side.ordinal()])
                                ),
                                false
                        );
                        sideIdx++;
                    }
                    return result;
                });

        private static final Caching.LazyInvalidatable<List<HalfBakedQuad>[]> cactusCrossModels =
                BetterFoliage.modelManager.lazy(() -> {
                    MainConfig.CactusConfig config = MainConfig.Config.cactus;
                    List<List<Quads.Quad>> models = TuftMeshes.transform(
                            TuftMeshes.crossModelsRaw(64, config.size.get(), 0.0, 0.0),
                            (quad, index) -> quad.rotateZ(Random.randomD(-config.sizeVariation.get(), config.sizeVariation.get()))
                    );
                    return TuftMeshes.crossModelsTextured(
                            models,
                            Quads.Color.white(),
                            -1,
                            true,
                            idx -> cactusCrossSprite
                    );
                });
    }
}