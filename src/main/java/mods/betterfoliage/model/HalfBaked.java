package mods.betterfoliage.model;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.datafixers.util.Pair;
import mods.betterfoliage.chunk.BlockContext.BlockCtx;
import mods.betterfoliage.model.Quads.Quad;
import mods.betterfoliage.model.Quads.UV;
import mods.betterfoliage.model.Quads.Color;
import mods.betterfoliage.model.Quads.Vertex;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.render.pipeline.RenderCtxBase;
import mods.betterfoliage.render.pipeline.Layers;
import mods.betterfoliage.render.pipeline.Layers.WrappedLayerPredicate;
import mods.betterfoliage.resource.discovery.BakingLifecycle.ModelBakingContext;
import mods.betterfoliage.resource.discovery.BakingLifecycle.ModelBakingKey;
import mods.betterfoliage.util.Geometry;
import mods.betterfoliage.util.Geometry.Double3;
import mods.betterfoliage.util.Misc;
import mods.betterfoliage.util.Collections;
import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderTypeLookup;
import net.minecraft.client.renderer.model.BakedQuad;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraft.client.renderer.model.ItemOverrideList;
import net.minecraft.client.renderer.model.SimpleBakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormatElement;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraftforge.client.extensions.IForgeBakedModel;
import net.minecraftforge.client.model.data.IModelData;
import net.minecraftforge.client.model.pipeline.BakedQuadBuilder;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

public final class HalfBaked {

    private HalfBaked() {
    }

    public static final class HalfBakedQuad {
        public final Quad raw;
        public final BakedQuad baked;

        public HalfBakedQuad(Quad raw, BakedQuad baked) {
            this.raw = raw;
            this.baked = baked;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof HalfBakedQuad)) return false;
            HalfBakedQuad that = (HalfBakedQuad) o;
            return java.util.Objects.equals(raw, that.raw) && java.util.Objects.equals(baked, that.baked);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(raw, baked);
        }

        @Override
        public String toString() {
            return "HalfBakedQuad(raw=" + raw + ", baked=" + baked + ")";
        }

        public HalfBakedQuad copy(Quad raw, BakedQuad baked) {
            return new HalfBakedQuad(raw, baked);
        }

        public HalfBakedQuad copy() {
            return copy(this.raw, this.baked);
        }
    }

    public static class HalfBakedSimpleModelWrapper implements SpecialRenderModel, IForgeBakedModel {
        protected final SimpleBakedModel baseModel;
        protected final List<HalfBakedQuad> baseQuads;

        public HalfBakedSimpleModelWrapper(SimpleBakedModel baseModel) {
            this.baseModel = baseModel;
            this.baseQuads = unbakeQuads(baseModel);
        }

        @Override
        public Object prepare(BlockCtx ctx, Random random) {
            return null;
        }

        @Override
        public void renderLayer(RenderCtxBase ctx, Object data, RenderType layer) {
            BlockState testState = data instanceof BlockState ? (BlockState) data : ctx.getState();
            Predicate<RenderType> predicate = Layers.getLayerPredicate(testState.getBlock());
            boolean shouldRender;
            if (predicate instanceof WrappedLayerPredicate) {
                shouldRender = ((WrappedLayerPredicate) predicate).original.test(layer);
            } else {
                shouldRender = RenderTypeLookup.canRenderInLayer(testState, layer);
            }
            if (shouldRender) {
                ctx.renderQuads(baseQuads);
            }
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, Random rand) {
            return baseModel.getQuads(state, side, rand);
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, Random rand, IModelData extraData) {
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

    public static class HalfBakedSpecialWrapper implements SpecialRenderModel, IForgeBakedModel {
        public final SpecialRenderModel baseModel;

        public HalfBakedSpecialWrapper(SpecialRenderModel baseModel) {
            this.baseModel = baseModel;
        }

        @Override
        public Object prepare(BlockCtx ctx, Random random) {
            return baseModel.prepare(ctx, random);
        }

        @Override
        public void renderLayer(RenderCtxBase ctx, Object data, RenderType layer) {
            baseModel.renderLayer(ctx, data, layer);
        }

        @Override
        public SpecialRenderModel resolve(Random random) {
            return baseModel.resolve(random);
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, Random rand) {
            return baseModel.getQuads(state, side, rand);
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, Random rand, IModelData extraData) {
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

    public abstract static class HalfBakedWrapperKey extends Misc.HasLogger implements ModelBakingKey {
        @Override
        public IBakedModel bake(ModelBakingContext ctx) {
            IBakedModel baseModel = ModelBakingKey.super.bake(ctx);
            SpecialRenderModel halfBaked = null;
            if (baseModel instanceof SimpleBakedModel) {
                halfBaked = new HalfBakedSimpleModelWrapper((SimpleBakedModel) baseModel);
            }
            if (halfBaked == null) {
                return baseModel;
            }
            return bake(ctx, halfBaked);
        }

        public abstract SpecialRenderModel bake(ModelBakingContext ctx, SpecialRenderModel wrapped);
    }

    public static List<HalfBakedQuad> bake(List<Quad> quads, boolean applyDiffuseLighting) {
        List<HalfBakedQuad> result = new ArrayList<>(quads.size());
        for (Quad quad : quads) {
            result.add(bakeQuad(quad, applyDiffuseLighting));
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    public static List<HalfBakedQuad>[] bake(List<Quad>[] quadLists, boolean applyDiffuseLighting) {
        return Collections.mapArray(quadLists, List[]::new, list -> bake(list, applyDiffuseLighting));
    }

    private static HalfBakedQuad bakeQuad(Quad quad, boolean applyDiffuseLighting) {
        if (quad.sprite == null) {
            throw new IllegalStateException("Quad must have a texture assigned before baking");
        }
        BakedQuadBuilder builder = new BakedQuadBuilder(quad.sprite);
        builder.setApplyDiffuseLighting(applyDiffuseLighting);
        builder.setQuadOrientation(quad.face());
        builder.setQuadTint(quad.colorIndex);
        Double3 quadNormal = quad.getNormal();
        for (Vertex vertex : quad.verts) {
            for (int idx = 0; idx < DefaultVertexFormats.BLOCK.getElements().size(); idx++) {
                VertexFormatElement element = DefaultVertexFormats.BLOCK.getElements().get(idx);
                if (element.getUsage() == VertexFormatElement.Usage.POSITION) {
                    builder.put(
                            idx,
                            (float) (vertex.xyz.x + 0.5),
                            (float) (vertex.xyz.y + 0.5),
                            (float) (vertex.xyz.z + 0.5),
                            1.0f
                    );
                } else if (element.getUsage() == VertexFormatElement.Usage.UV
                        && element.getType() == VertexFormatElement.Type.FLOAT) {
                    builder.put(
                            idx,
                            quad.sprite.getU0() + (quad.sprite.getU1() - quad.sprite.getU0()) * (float) (vertex.uv.u + 0.5),
                            quad.sprite.getV0() + (quad.sprite.getV1() - quad.sprite.getV0()) * (float) (vertex.uv.v + 0.5),
                            0.0f,
                            1.0f
                    );
                } else if (element.getUsage() == VertexFormatElement.Usage.COLOR) {
                    builder.put(
                            idx,
                            (vertex.color.red & 255) / 255.0f,
                            (vertex.color.green & 255) / 255.0f,
                            (vertex.color.blue & 255) / 255.0f,
                            (vertex.color.alpha & 255) / 255.0f
                    );
                } else if (element.getUsage() == VertexFormatElement.Usage.NORMAL) {
                    Double3 normal = vertex.normal != null ? vertex.normal : quadNormal;
                    builder.put(idx, (float) normal.x, (float) normal.y, (float) normal.z, 0.0f);
                } else {
                    builder.put(idx);
                }
            }
        }
        return new HalfBakedQuad(quad, builder.build());
    }

    public static HalfBakedQuad unbake(BakedQuad bakedQuad) {
        int size = DefaultVertexFormats.BLOCK.getIntegerSize();
        Vertex[] verts = new Vertex[4];
        for (int vIdx = 0; vIdx < 4; vIdx++) {
            int[] vertices = bakedQuad.getVertices();
            float x = Float.intBitsToFloat(vertices[vIdx * size + 0]) - 0.5f;
            float y = Float.intBitsToFloat(vertices[vIdx * size + 1]) - 0.5f;
            float z = Float.intBitsToFloat(vertices[vIdx * size + 2]) - 0.5f;
            int color = vertices[vIdx * size + 3];
            float u = Float.intBitsToFloat(vertices[vIdx * size + 4]);
            float v = Float.intBitsToFloat(vertices[vIdx * size + 5]);
            verts[vIdx] = new Vertex(new Double3(x, y, z), new UV(u, v), new Color(color));
        }
        Quad unbaked = new Quad(
                verts[0],
                verts[1],
                verts[2],
                verts[3],
                null,
                bakedQuad.isTinted() ? bakedQuad.getTintIndex() : -1,
                bakedQuad.getDirection()
        );
        return new HalfBakedQuad(unbaked, bakedQuad);
    }

    public static List<HalfBakedQuad> unbakeQuads(SimpleBakedModel model) {
        List<HalfBakedQuad> result = new ArrayList<>();
        for (Direction face : Geometry.directionsAndNull) {
            for (BakedQuad quad : model.getQuads(null, face, new Random())) {
                result.add(unbake(quad));
            }
        }
        return result;
    }
}