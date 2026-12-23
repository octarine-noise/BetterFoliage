package mods.betterfoliage.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.datafixers.util.Pair;
import mods.betterfoliage.chunk.BlockContext.BlockCtx;
import mods.betterfoliage.model.Quads.Quad;
import mods.betterfoliage.model.Quads.UV;
import mods.betterfoliage.model.Quads.Color;
import mods.betterfoliage.model.Quads.Vertex;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.render.pipeline.RenderCtxBase;
import mods.betterfoliage.render.pipeline.Layers;
import mods.betterfoliage.resource.discovery.BakingLifecycle.ModelBakingContext;
import mods.betterfoliage.resource.discovery.BakingLifecycle.ModelBakingKey;
import mods.betterfoliage.util.Geometry;
import mods.betterfoliage.util.Geometry.Double3;
import mods.betterfoliage.util.Misc;
import mods.betterfoliage.util.Collections;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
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

    public static class HalfBakedSimpleModelWrapper implements SpecialRenderModel {
        protected final SimpleBakedModel baseModel;
        protected final List<HalfBakedQuad> baseQuads;

        public HalfBakedSimpleModelWrapper(SimpleBakedModel baseModel) {
            this.baseModel = baseModel;
            this.baseQuads = unbakeQuads(baseModel);
        }

        @Override
        public Object prepare(BlockCtx ctx, RandomSource random) {
            return null;
        }

        @Override
        public void renderLayer(RenderCtxBase ctx, Object data, RenderType layer) {
            BlockState testState = data instanceof BlockState ? (BlockState) data : ctx.getState();
            if (Layers.isOriginalLayer(testState, layer)) {
                ctx.renderQuads(baseQuads);
            }
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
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

    public static class HalfBakedSpecialWrapper implements SpecialRenderModel {
        public final SpecialRenderModel baseModel;

        public HalfBakedSpecialWrapper(SpecialRenderModel baseModel) {
            this.baseModel = baseModel;
        }

        @Override
        public Object prepare(BlockCtx ctx, RandomSource random) {
            return baseModel.prepare(ctx, random);
        }

        @Override
        public void renderLayer(RenderCtxBase ctx, Object data, RenderType layer) {
            baseModel.renderLayer(ctx, data, layer);
        }

        @Override
        public SpecialRenderModel resolve(RandomSource random) {
            return baseModel.resolve(random);
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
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

    public abstract static class HalfBakedWrapperKey extends Misc.HasLogger implements ModelBakingKey {
        @Override
        public BakedModel bake(ModelBakingContext ctx) {
            BakedModel baseModel = ModelBakingKey.super.bake(ctx);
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
        int stride = DefaultVertexFormat.BLOCK.getVertexSize() / 4;
        int[] vertexData = new int[stride * 4];
        Double3 quadNormal = quad.getNormal();
        for (int vIdx = 0; vIdx < 4; vIdx++) {
            Vertex vertex = quad.verts[vIdx];
            int offset = vIdx * stride;
            vertexData[offset] = Float.floatToRawIntBits((float) (vertex.xyz.x + 0.5));
            vertexData[offset + 1] = Float.floatToRawIntBits((float) (vertex.xyz.y + 0.5));
            vertexData[offset + 2] = Float.floatToRawIntBits((float) (vertex.xyz.z + 0.5));
            vertexData[offset + 3] = packBytes(vertex.color.red, vertex.color.green, vertex.color.blue, vertex.color.alpha);
            vertexData[offset + 4] = Float.floatToRawIntBits(
                    quad.sprite.getU0() + (quad.sprite.getU1() - quad.sprite.getU0()) * (float) (vertex.uv.u + 0.5));
            vertexData[offset + 5] = Float.floatToRawIntBits(
                    quad.sprite.getV0() + (quad.sprite.getV1() - quad.sprite.getV0()) * (float) (vertex.uv.v + 0.5));
            vertexData[offset + 6] = 0;
            Double3 normal = vertex.normal != null ? vertex.normal : quadNormal;
            vertexData[offset + 7] = packBytes(normalByte(normal.x), normalByte(normal.y), normalByte(normal.z), 0);
        }
        BakedQuad baked = new BakedQuad(vertexData, quad.colorIndex, quad.face(), quad.sprite, applyDiffuseLighting);
        return new HalfBakedQuad(quad, baked);
    }

    /** Packs 4 bytes in memory order, as {@link DefaultVertexFormat#BLOCK} stores colors and normals */
    private static int packBytes(int b0, int b1, int b2, int b3) {
        return (b0 & 255) | (b1 & 255) << 8 | (b2 & 255) << 16 | (b3 & 255) << 24;
    }

    private static int normalByte(double value) {
        return (byte) (Math.max(-1.0, Math.min(1.0, value)) * 127.0);
    }

    public static HalfBakedQuad unbake(BakedQuad bakedQuad) {
        int size = DefaultVertexFormat.BLOCK.getVertexSize() / 4;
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
            for (BakedQuad quad : model.getQuads(null, face, RandomSource.create())) {
                result.add(unbake(quad));
            }
        }
        return result;
    }
}