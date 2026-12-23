package mods.betterfoliage.render.block.vanilla;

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
import mods.betterfoliage.resource.generated.CenteringTextureGenerator.CenteredSprite;
import mods.betterfoliage.util.Caching;
import mods.betterfoliage.util.Collections;
import mods.betterfoliage.util.Geometry;
import mods.betterfoliage.util.Misc;
import mods.betterfoliage.util.Random;
import mods.betterfoliage.util.Sprites;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;

public final class Dirt {

    private Dirt() {
    }

    public static final class StandardDirtDiscovery extends ParametrizedModelDiscovery {
        public static final StandardDirtDiscovery INSTANCE = new StandardDirtDiscovery();

        private StandardDirtDiscovery() {
        }

        @Override
        public void processModel(BakingLifecycle.ModelDiscoveryContext ctx, Map<String, String> params) {
            BetterFoliage.blockTypes.dirt.add(ctx.blockState);
            ctx.addReplacement(StandardDirtKey.INSTANCE);
            Layers.extendLayers(ctx.blockState.getBlock());
        }
    }

    public static final class StandardDirtKey extends HalfBaked.HalfBakedWrapperKey {
        public static final StandardDirtKey INSTANCE = new StandardDirtKey();

        private StandardDirtKey() {
        }

        @Override
        public SpecialRenderModel bake(BakingLifecycle.ModelBakingContext ctx, SpecialRenderModel wrapped) {
            return new StandardDirtModel(wrapped);
        }
    }

    public static final class DirtRenderData implements SpecialRenderData {
        public final SpecialRenderModel connectedGrassModel;
        public final Integer algaeIdx;
        public final Integer reedIdx;

        public DirtRenderData(SpecialRenderModel connectedGrassModel, Integer algaeIdx, Integer reedIdx) {
            this.connectedGrassModel = connectedGrassModel;
            this.algaeIdx = algaeIdx;
            this.reedIdx = reedIdx;
        }

        @Override
        public boolean canRenderInLayer(RenderType layer) {
            if (connectedGrassModel != null && layer == Layers.connectedDirt) {
                return true;
            }
            return (algaeIdx != null || reedIdx != null) && layer == Layers.tufts;
        }
    }

    public static final class StandardDirtModel extends HalfBaked.HalfBakedSpecialWrapper {
        public final LightingPreferredFace vanillaTuftLighting = new LightingPreferredFace(Direction.UP);

        public StandardDirtModel(SpecialRenderModel wrapped) {
            super(wrapped);
        }

        @Override
        public Object prepare(BlockContext.BlockCtx ctx, java.util.Random random) {
            if (!MainConfig.Config.enabled.get()) {
                return null;
            }
            BlockState stateUp = ctx.state(Direction.UP);
            BlockState state2Up = ctx.state(new Geometry.Int3(0, 2, 0));
            boolean isConnectedGrass = MainConfig.Config.connectedGrass.enabled.get()
                    && BetterFoliage.blockTypes.grass.contains(stateUp)
                    && (MainConfig.Config.connectedGrass.snowEnabled.get() || !MiscDefaults.isSnow(state2Up));

            boolean isWater = stateUp.getMaterial() == Material.WATER;
            boolean isDeepWater = isWater && state2Up.getMaterial() == Material.WATER;
            boolean isShallowWater = isWater && state2Up.isAir();
            boolean isSaltWater = isWater && ctx.getBiome() != null
                    && MiscDefaults.SALTWATER_BIOMES.contains(ctx.getBiome().getBiomeCategory());

            SpecialRenderModel connectedGrassModel = null;
            if (isConnectedGrass) {
                net.minecraft.client.resources.model.BakedModel model = Misc.getBlockModel(stateUp);
                if (model instanceof SpecialRenderModel) {
                    SpecialRenderModel grassModel = ((SpecialRenderModel) model).resolve(random);
                    if (!(grassModel instanceof Grass.StandardGrassModel)
                            || !((Grass.StandardGrassModel) grassModel).key.noConnect) {
                        connectedGrassModel = grassModel;
                    }
                }
            }

            return new DirtRenderData(
                    connectedGrassModel,
                    Collections.idxOrNull(random, algaeModels.get(), () ->
                            MainConfig.Config.algae.enabled(random) && isDeepWater && isSaltWater
                    ),
                    Collections.idxOrNull(random, reedModels.get(), () ->
                            MainConfig.Config.reed.enabled(random) && isShallowWater && !isSaltWater
                    )
            );
        }

        @Override
        public void renderLayer(RenderCtxBase ctx, Object data, RenderType layer) {
            if (data instanceof DirtRenderData) {
                DirtRenderData renderData = (DirtRenderData) data;
                if (renderData.connectedGrassModel != null) {
                    ctx.renderMasquerade(Geometry.offset(Direction.UP), () ->
                            renderData.connectedGrassModel.renderLayer(ctx, ctx.state(Direction.UP), layer)
                    );
                } else {
                    super.renderLayer(ctx, data, layer);
                }

                if (layer == Layers.tufts) {
                    if (renderData.algaeIdx != null) {
                        ctx.vertexLighter = vanillaTuftLighting;
                        int algaeIndex = renderData.algaeIdx;
                        ShadersModIntegration.grass(ctx, MainConfig.Config.algae.shaderWind.get(), () ->
                                ctx.renderQuads(algaeModels.get()[algaeIndex])
                        );
                    }
                    if (renderData.reedIdx != null) {
                        ctx.vertexLighter = vanillaTuftLighting;
                        int reedIndex = renderData.reedIdx;
                        ShadersModIntegration.grass(ctx, MainConfig.Config.reed.shaderWind.get(), () ->
                                ctx.renderQuads(reedModels.get()[reedIndex])
                        );
                    }
                }
            } else {
                super.renderLayer(ctx, data, layer);
            }
        }

        private static final SpriteSetDelegate algaeSprites = new SpriteSetDelegate(
                Sprites.Atlas.BLOCKS,
                idx -> new ResourceLocation(BetterFoliageMod.MOD_ID, "blocks/better_algae_" + idx)
        );

        private static final SpriteSetDelegate reedSprites = new SpriteSetDelegate(
                Sprites.Atlas.BLOCKS,
                id -> new CenteredSprite(id, 2, 1).register(BetterFoliage.generatedPack),
                idx -> new ResourceLocation(BetterFoliageMod.MOD_ID, "blocks/better_reed_" + idx)
        );

        private static final Caching.LazyInvalidatable<List<HalfBakedQuad>[]> algaeModels =
                BetterFoliage.modelManager.lazy(() -> {
                    MainConfig.AlgaeConfig config = MainConfig.Config.algae;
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
                            idx -> algaeSprites.get().get(Random.randomI())
                    );
                    return TuftMeshes.buildTufts(models, false);
                });

        private static final Caching.LazyInvalidatable<List<HalfBakedQuad>[]> reedModels =
                BetterFoliage.modelManager.lazy(() -> {
                    MainConfig.ReedConfig config = MainConfig.Config.reed;
                    TuftMeshes.TuftShapeKey[] shapes = TuftMeshes.tuftShapeSet(
                            2.0,
                            config.heightMin.get(),
                            config.heightMax.get(),
                            config.hOffset.get()
                    );
                    List<List<Quads.Quad>> models = TuftMeshes.tuftModelSet(
                            shapes,
                            Quads.Color.white(),
                            -1,
                            idx -> reedSprites.get().get(Random.randomI())
                    );
                    return TuftMeshes.buildTufts(models, false);
                });
    }
}