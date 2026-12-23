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
import mods.betterfoliage.util.Geometry;
import mods.betterfoliage.util.Random;
import mods.betterfoliage.util.Sprites;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Map;

public final class Netherrack {

    private Netherrack() {
    }

    public static final class StandardNetherrackDiscovery extends ParametrizedModelDiscovery {
        public static final StandardNetherrackDiscovery INSTANCE = new StandardNetherrackDiscovery();

        private StandardNetherrackDiscovery() {
        }

        @Override
        public void processModel(BakingLifecycle.ModelDiscoveryContext ctx, Map<String, String> params) {
            ctx.addReplacement(StandardNetherrackKey.INSTANCE);
            Layers.extendLayers(ctx.blockState.getBlock());
        }
    }

    public static final class StandardNetherrackKey extends HalfBaked.HalfBakedWrapperKey {
        public static final StandardNetherrackKey INSTANCE = new StandardNetherrackKey();

        private StandardNetherrackKey() {
        }

        @Override
        public SpecialRenderModel bake(BakingLifecycle.ModelBakingContext ctx, SpecialRenderModel wrapped) {
            return new StandardNetherrackModel(wrapped);
        }
    }

    public static final class NetherrackRenderData implements SpecialRenderData {
        public final Integer tuftIndex;

        public NetherrackRenderData(Integer tuftIndex) {
            this.tuftIndex = tuftIndex;
        }

        @Override
        public boolean canRenderInLayer(ChunkSectionLayer layer) {
            return tuftIndex != null && layer == Layers.tufts;
        }
    }

    public static final class StandardNetherrackModel extends HalfBaked.HalfBakedSpecialWrapper {
        public final LightingPreferredFace tuftLighting = new LightingPreferredFace(Direction.DOWN);

        public StandardNetherrackModel(SpecialRenderModel wrapped) {
            super(wrapped);
        }

        @Override
        public Object prepare(BlockContext.BlockCtx ctx, RandomSource random) {
            if (!MainConfig.Config.enabled.get()) {
                return null;
            }
            return new NetherrackRenderData(
                    mods.betterfoliage.util.Collections.idxOrNull(random, netherrackTuftModels.get(), () ->
                            MainConfig.Config.netherrack.enabled.get()
                                    && ctx.isAir(Direction.DOWN)
                    )
            );
        }

        @Override
        public void renderLayer(RenderCtxBase ctx, Object data, ChunkSectionLayer layer) {
            super.renderLayer(ctx, data, layer);
            if (data instanceof NetherrackRenderData) {
                NetherrackRenderData renderData = (NetherrackRenderData) data;
                if (renderData.tuftIndex != null && layer == Layers.tufts) {
                    ctx.vertexLighter = tuftLighting;
                    ctx.renderQuads(netherrackTuftModels.get()[renderData.tuftIndex]);
                }
            }
        }

        private static final SpriteSetDelegate netherrackTuftSprites = new SpriteSetDelegate(
                Sprites.Atlas.BLOCKS,
                idx -> Identifier.fromNamespaceAndPath(BetterFoliageMod.MOD_ID, "blocks/better_netherrack_" + idx)
        );

        private static final Caching.LazyInvalidatable<List<HalfBakedQuad>[]> netherrackTuftModels =
                BetterFoliage.modelManager.lazy(() -> {
                    MainConfig.NetherrackConfig config = MainConfig.Config.netherrack;
                    TuftMeshes.TuftShapeKey[] shapes = TuftMeshes.tuftShapeSet(
                            config.size.get(),
                            config.heightMin.get(),
                            config.heightMax.get(),
                            config.hOffset.get()
                    );
                    List<List<Quads.Quad>> models = TuftMeshes.tuftModelSet(
                            shapes,
                            Quads.Color.white(),
                            -1,
                            idx -> netherrackTuftSprites.get().get(Random.randomI())
                    );
                    return TuftMeshes.buildTufts(
                            TuftMeshes.transform(models, (quad, index) ->
                                    quad.rotate(Geometry.Rotation.fromUp[Direction.DOWN.ordinal()]).rotateUV(2)
                            ),
                            false
                    );
                });
    }
}