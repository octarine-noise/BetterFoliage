package mods.betterfoliage.model;

import mods.betterfoliage.chunk.BlockContext.BlockCtx;
import mods.betterfoliage.render.pipeline.RenderCtxBase;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;

import java.util.ArrayList;
import java.util.List;

public final class SpecialRenderModels {

    private SpecialRenderModels() {
    }

    public interface SpecialRenderModel extends BlockStateModel {
        Object prepare(BlockCtx ctx, RandomSource random);

        void renderLayer(RenderCtxBase ctx, Object data, ChunkSectionLayer layer);

        default SpecialRenderModel resolve(RandomSource random) {
            return this;
        }

        List<BakedQuad> getQuads(Direction side);

        boolean useAmbientOcclusion();

        @Override
        default void collectParts(RandomSource random, List<BlockModelPart> parts) {
            parts.add(new SpecialModelPart(resolve(random)));
        }

        @Override
        default TextureAtlasSprite particleIcon() {
            return baseParticleIcon();
        }

        TextureAtlasSprite baseParticleIcon();
    }

    /** BlockModelPart view of a special model. Kept separate so particleIcon maps to one intermediary name. */
    public static final class SpecialModelPart implements BlockModelPart {
        private final SpecialRenderModel model;

        public SpecialModelPart(SpecialRenderModel model) {
            this.model = model;
        }

        @Override
        public List<BakedQuad> getQuads(Direction side) {
            return model.getQuads(side);
        }

        @Override
        public boolean useAmbientOcclusion() {
            return model.useAmbientOcclusion();
        }

        @Override
        public TextureAtlasSprite particleIcon() {
            return model.particleIcon();
        }
    }

    public interface SpecialRenderData {
        default boolean canRenderInLayer(ChunkSectionLayer layer) {
            return false;
        }
    }

    public static final class WeightedModelWrapper implements SpecialRenderModel {
        private final WeightedList<SpecialRenderModel> models;
        private final SpecialRenderModel baseModel;

        public WeightedModelWrapper(List<WeightedModel> models, SpecialRenderModel baseModel) {
            List<Weighted<SpecialRenderModel>> entries = new ArrayList<>(models.size());
            for (WeightedModel model : models) {
                entries.add(new Weighted<>(model.model, model.itemWeight));
            }
            this.models = WeightedList.of(entries);
            this.baseModel = baseModel;
        }

        public static final class WeightedModel {
            public final SpecialRenderModel model;
            public final int itemWeight;

            public WeightedModel(SpecialRenderModel model, int weight) {
                this.model = model;
                this.itemWeight = weight;
            }
        }

        public WeightedModel getModel(RandomSource random) {
            SpecialRenderModel picked = models.getRandomOrThrow(random);
            return new WeightedModel(picked, 1);
        }

        @Override
        public SpecialRenderModel resolve(RandomSource random) {
            return models.getRandomOrThrow(random).resolve(random);
        }

        @Override
        public Object prepare(BlockCtx ctx, RandomSource random) {
            SpecialRenderModel actual = models.getRandomOrThrow(random);
            return new WeightedRenderData(actual, actual.prepare(ctx, random));
        }

        @Override
        public void renderLayer(RenderCtxBase ctx, Object data, ChunkSectionLayer layer) {
            if (data instanceof WeightedRenderData) {
                WeightedRenderData weighted = (WeightedRenderData) data;
                weighted.model.renderLayer(ctx, weighted.modelRenderData, layer);
            } else {
                models.getRandomOrThrow(ctx.random).renderLayer(ctx, data, layer);
            }
        }

        @Override
        public List<BakedQuad> getQuads(Direction side) {
            return baseModel.getQuads(side);
        }

        @Override
        public boolean useAmbientOcclusion() {
            return baseModel.useAmbientOcclusion();
        }

        @Override
        public TextureAtlasSprite baseParticleIcon() {
            return baseModel.particleIcon();
        }
    }

    public static final class WeightedRenderData implements SpecialRenderData {
        public final SpecialRenderModel model;
        public final Object modelRenderData;

        public WeightedRenderData(SpecialRenderModel model, Object modelRenderData) {
            this.model = model;
            this.modelRenderData = modelRenderData;
        }

        @Override
        public boolean canRenderInLayer(ChunkSectionLayer layer) {
            if (modelRenderData instanceof SpecialRenderData) {
                return ((SpecialRenderData) modelRenderData).canRenderInLayer(layer);
            }
            return false;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof WeightedRenderData)) return false;
            WeightedRenderData that = (WeightedRenderData) o;
            return java.util.Objects.equals(model, that.model)
                    && java.util.Objects.equals(modelRenderData, that.modelRenderData);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(model, modelRenderData);
        }

        @Override
        public String toString() {
            return "WeightedRenderData(model=" + model + ", modelRenderData=" + modelRenderData + ")";
        }

        public WeightedRenderData copy(SpecialRenderModel model, Object modelRenderData) {
            return new WeightedRenderData(model, modelRenderData);
        }

        public WeightedRenderData copy() {
            return copy(this.model, this.modelRenderData);
        }
    }
}
