package mods.betterfoliage.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.datafixers.util.Pair;
import mods.betterfoliage.chunk.BlockContext.BlockCtx;
import mods.betterfoliage.render.pipeline.RenderCtxBase;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.util.random.WeightedEntry;
import net.minecraft.util.random.WeightedRandom;

import javax.annotation.Nullable;
import java.util.List;
import net.minecraft.util.RandomSource;

public final class SpecialRenderModels {

    private SpecialRenderModels() {
    }

    public interface SpecialRenderModel extends BakedModel {
        Object prepare(BlockCtx ctx, RandomSource random);

        void renderLayer(RenderCtxBase ctx, Object data, RenderType layer);

        default SpecialRenderModel resolve(RandomSource random) {
            return this;
        }
    }

    public interface SpecialRenderData {
        default boolean canRenderInLayer(RenderType layer) {
            return false;
        }
    }

    public static final class WeightedModelWrapper implements SpecialRenderModel {
        private final List<WeightedModel> models;
        private final SpecialRenderModel baseModel;
        private final int totalWeight;

        public WeightedModelWrapper(List<WeightedModel> models, SpecialRenderModel baseModel) {
            this.models = models;
            this.baseModel = baseModel;
            int sum = 0;
            for (WeightedModel model : models) {
                sum += model.itemWeight;
            }
            this.totalWeight = sum;
        }

        public static final class WeightedModel extends WeightedEntry.IntrusiveBase {
            public final SpecialRenderModel model;
            public final int itemWeight;

            public WeightedModel(SpecialRenderModel model, int weight) {
                super(weight);
                this.model = model;
                this.itemWeight = weight;
            }
        }

        public WeightedModel getModel(RandomSource random) {
            return WeightedRandom.getWeightedItem(models, random.nextInt(totalWeight)).orElse(models.get(0));
        }

        @Override
        public SpecialRenderModel resolve(RandomSource random) {
            return getModel(random).model.resolve(random);
        }

        @Override
        public Object prepare(BlockCtx ctx, RandomSource random) {
            SpecialRenderModel actual = getModel(random).model;
            return new WeightedRenderData(actual, actual.prepare(ctx, random));
        }

        @Override
        public void renderLayer(RenderCtxBase ctx, Object data, RenderType layer) {
            if (data instanceof WeightedRenderData) {
                WeightedRenderData weighted = (WeightedRenderData) data;
                weighted.model.renderLayer(ctx, weighted.modelRenderData, layer);
            } else {
                getModel(ctx.random).model.renderLayer(ctx, data, layer);
            }
        }

        @Override
        public List<net.minecraft.client.renderer.block.model.BakedQuad> getQuads(
                @Nullable BlockState state,
                @Nullable Direction side,
                RandomSource rand
        ) {
            return baseModel.getQuads(state, side, rand);
        }


        @Override
        public boolean useAmbientOcclusion() {
            return baseModel.useAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {
            return baseModel.isGui3d();
        }

        @Override
        public boolean usesBlockLight() {
            return baseModel.usesBlockLight();
        }

        @Override
        public boolean isCustomRenderer() {
            return baseModel.isCustomRenderer();
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return baseModel.getParticleIcon();
        }


        @Override
        public ItemOverrides getOverrides() {
            return baseModel.getOverrides();
        }

        @Override
        public ItemTransforms getTransforms() {
            return baseModel.getTransforms();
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
        public boolean canRenderInLayer(RenderType layer) {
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