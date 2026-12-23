package mods.betterfoliage.render.block.vanilla;

import net.minecraft.util.RandomSource;
import mods.betterfoliage.BetterFoliage;
import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.chunk.BlockContext;
import mods.betterfoliage.config.MainConfig;
import mods.betterfoliage.integration.ShadersModIntegration;
import mods.betterfoliage.model.HalfBaked;
import mods.betterfoliage.model.HalfBaked.HalfBakedQuad;
import mods.betterfoliage.model.Quads;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.model.SpriteSets.SpriteSetDelegate;
import mods.betterfoliage.model.TuftMeshes;
import mods.betterfoliage.render.pipeline.RenderCtxBase;
import mods.betterfoliage.resource.discovery.BakingLifecycle;
import mods.betterfoliage.resource.discovery.RuleBasedDiscovery.ParametrizedModelDiscovery;
import mods.betterfoliage.util.Caching;
import mods.betterfoliage.util.Collections;
import mods.betterfoliage.util.Sprites;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Map;

public final class Lilypad {

    private Lilypad() {
    }

    public static final class StandardLilypadDiscovery extends ParametrizedModelDiscovery {
        public static final StandardLilypadDiscovery INSTANCE = new StandardLilypadDiscovery();

        private StandardLilypadDiscovery() {
        }

        @Override
        public void processModel(BakingLifecycle.ModelDiscoveryContext ctx, Map<String, String> params) {
            ctx.addReplacement(StandardLilypadKey.INSTANCE);
        }
    }

    public static final class StandardLilypadKey extends HalfBaked.HalfBakedWrapperKey {
        public static final StandardLilypadKey INSTANCE = new StandardLilypadKey();

        private StandardLilypadKey() {
        }

        @Override
        public SpecialRenderModel bake(BakingLifecycle.ModelBakingContext ctx, SpecialRenderModel wrapped) {
            return new StandardLilypadModel(wrapped);
        }
    }

    public static final class LilypadRenderData {
        public final int rootIdx;
        public final Integer flowerIdx;

        public LilypadRenderData(int rootIdx, Integer flowerIdx) {
            this.rootIdx = rootIdx;
            this.flowerIdx = flowerIdx;
        }
    }

    public static final class StandardLilypadModel extends HalfBaked.HalfBakedSpecialWrapper {
        public StandardLilypadModel(SpecialRenderModel wrapped) {
            super(wrapped);
        }

        @Override
        public Object prepare(BlockContext.BlockCtx ctx, RandomSource random) {
            if (!MainConfig.Config.enabled.get()) {
                return null;
            }
            return new LilypadRenderData(
                    Collections.idx(random, lilypadRootModels.get()),
                    Collections.idxOrNull(random, lilypadFlowerModels.get(), () ->
                            MainConfig.Config.lilypad.enabled(random)
                    )
            );
        }

        @Override
        public void renderLayer(RenderCtxBase ctx, Object data, ChunkSectionLayer layer) {
            ctx.checkSides = false;
            super.renderLayer(ctx, data, layer);
            if (data instanceof LilypadRenderData) {
                LilypadRenderData renderData = (LilypadRenderData) data;
                if (renderData.flowerIdx != null) {
                    ctx.renderQuads(lilypadFlowerModels.get()[renderData.flowerIdx]);
                }
                ShadersModIntegration.grass(ctx, MainConfig.Config.lilypad.shaderWind.get(), () ->
                        ctx.renderQuads(lilypadRootModels.get()[renderData.rootIdx])
                );
            }
        }

        private static final SpriteSetDelegate lilypadRootSprites = new SpriteSetDelegate(
                Sprites.Atlas.BLOCKS,
                idx -> Identifier.fromNamespaceAndPath(BetterFoliageMod.MOD_ID, "blocks/better_lilypad_roots_" + idx)
        );

        private static final SpriteSetDelegate lilypadFlowerSprites = new SpriteSetDelegate(
                Sprites.Atlas.BLOCKS,
                idx -> Identifier.fromNamespaceAndPath(BetterFoliageMod.MOD_ID, "blocks/better_lilypad_flower_" + idx)
        );

        private static final Caching.LazyInvalidatable<List<HalfBakedQuad>[]> lilypadRootModels =
                BetterFoliage.modelManager.lazy(() -> {
                    TuftMeshes.TuftShapeKey[] shapes = TuftMeshes.tuftShapeSet(
                            1.0, 1.0, 1.0, MainConfig.Config.lilypad.hOffset.get()
                    );
                    List<List<Quads.Quad>> models = TuftMeshes.tuftModelSet(
                            shapes,
                            Quads.Color.white(),
                            -1,
                            idx -> lilypadRootSprites.get().get(idx)
                    );
                    return TuftMeshes.buildTufts(
                            TuftMeshes.transform(models, (quad, index) ->
                                    quad.move(Collections.Pair.of(2.0, Direction.DOWN))
                            ),
                            false
                    );
                });

        private static final Caching.LazyInvalidatable<List<HalfBakedQuad>[]> lilypadFlowerModels =
                BetterFoliage.modelManager.lazy(() -> {
                    TuftMeshes.TuftShapeKey[] shapes = TuftMeshes.tuftShapeSet(
                            0.5, 0.5, 0.5, MainConfig.Config.lilypad.hOffset.get()
                    );
                    List<List<Quads.Quad>> models = TuftMeshes.tuftModelSet(
                            shapes,
                            Quads.Color.white(),
                            -1,
                            idx -> lilypadFlowerSprites.get().get(idx)
                    );
                    return TuftMeshes.buildTufts(
                            TuftMeshes.transform(models, (quad, index) ->
                                    quad.move(Collections.Pair.of(1.0, Direction.DOWN))
                            ),
                            false
                    );
                });
    }
}