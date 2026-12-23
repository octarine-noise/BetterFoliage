package mods.betterfoliage.model;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.datafixers.util.Pair;
import mods.betterfoliage.chunk.BlockContext.BlockCtx;
import mods.betterfoliage.render.pipeline.RenderCtxBase;
import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraft.client.renderer.model.ItemOverrideList;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraft.util.WeightedRandom;
import net.minecraftforge.client.extensions.IForgeBakedModel;
import net.minecraftforge.client.model.data.IModelData;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

public final class SpecialRenderModels {

    private SpecialRenderModels() {
    }

    public interface SpecialRenderModel extends IBakedModel {
        Object prepare(BlockCtx ctx, Random random);

        void renderLayer(RenderCtxBase ctx, Object data, RenderType layer);

        default SpecialRenderModel resolve(Random random) {
            return this;
        }
    }

    public interface SpecialRenderData {
        default boolean canRenderInLayer(RenderType layer) {
            return false;
        }
    }

    public static final class WeightedModelWrapper implements SpecialRenderModel, IForgeBakedModel {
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

        public static final class WeightedModel extends WeightedRandom.Item {
            public final SpecialRenderModel model;
            public final int itemWeight;

            public WeightedModel(SpecialRenderModel model, int weight) {
                super(weight);
                this.model = model;
                this.itemWeight = weight;
            }
        }

        public WeightedModel getModel(Random random) {
            return (WeightedModel) WeightedRandom.getWeightedItem(models, random.nextInt(totalWeight));
        }

        @Override
        public SpecialRenderModel resolve(Random random) {
            return getModel(random).model.resolve(random);
        }

        @Override
        public Object prepare(BlockCtx ctx, Random random) {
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
        public List<net.minecraft.client.renderer.model.BakedQuad> getQuads(
                @Nullable BlockState state,
                @Nullable Direction side,
                Random rand
        ) {
            return baseModel.getQuads(state, side, rand);
        }

        @Override
        public List<net.minecraft.client.renderer.model.BakedQuad> getQuads(
                @Nullable BlockState state,
                @Nullable Direction side,
                Random rand,
                IModelData extraData
        ) {
            return ((IForgeBakedModel) baseModel).getQuads(state, side, rand, extraData);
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
        public TextureAtlasSprite getParticleTexture(IModelData data) {
            return ((IForgeBakedModel) baseModel).getParticleTexture(data);
        }

        @Override
        public ItemOverrideList getOverrides() {
            return baseModel.getOverrides();
        }

        @Override
        public ItemCameraTransforms getTransforms() {
            return baseModel.getTransforms();
        }

        @Override
        public IBakedModel getBakedModel() {
            return baseModel.getBakedModel();
        }

        @Override
        public boolean isAmbientOcclusion(BlockState state) {
            return baseModel.isAmbientOcclusion(state);
        }

        @Override
        public boolean doesHandlePerspectives() {
            return baseModel.doesHandlePerspectives();
        }

        @Override
        public IBakedModel handlePerspective(ItemCameraTransforms.TransformType cameraTransformType, MatrixStack mat) {
            return baseModel.handlePerspective(cameraTransformType, mat);
        }

        @Override
        public IModelData getModelData(IBlockDisplayReader world, BlockPos pos, BlockState state, IModelData tileData) {
            return baseModel.getModelData(world, pos, state, tileData);
        }

        @Override
        public boolean isLayered() {
            return baseModel.isLayered();
        }

        @Override
        public List<Pair<IBakedModel, RenderType>> getLayerModels(ItemStack itemStack, boolean fabulous) {
            return baseModel.getLayerModels(itemStack, fabulous);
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