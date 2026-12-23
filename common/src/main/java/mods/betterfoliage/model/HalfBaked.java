package mods.betterfoliage.model;

import mods.betterfoliage.chunk.BlockContext.BlockCtx;
import mods.betterfoliage.model.Quads.Quad;
import mods.betterfoliage.model.Quads.UV;
import mods.betterfoliage.model.Quads.Color;
import mods.betterfoliage.model.Quads.Vertex;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.render.pipeline.RenderCtxBase;
import mods.betterfoliage.resource.discovery.BakingLifecycle.ModelBakingContext;
import mods.betterfoliage.resource.discovery.BakingLifecycle.ModelBakingKey;
import mods.betterfoliage.util.Geometry;
import mods.betterfoliage.util.Geometry.Double3;
import mods.betterfoliage.util.Misc;
import mods.betterfoliage.util.Collections;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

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

    public static class HalfBakedPartWrapper implements SpecialRenderModel {
        protected final BlockStateModelPart baseModel;
        protected final List<HalfBakedQuad> baseQuads;

        public HalfBakedPartWrapper(BlockStateModelPart baseModel) {
            this.baseModel = baseModel;
            this.baseQuads = unbakeQuads(baseModel);
        }

        @Override
        public Object prepare(BlockCtx ctx, RandomSource random) {
            return null;
        }

        @Override
        public void render(RenderCtxBase ctx, Object data) {
            ctx.renderQuads(baseQuads);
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
        public Material.Baked particleMaterial() {
            return baseModel.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return baseModel.materialFlags();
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
        public void render(RenderCtxBase ctx, Object data) {
            baseModel.render(ctx, data);
        }

        @Override
        public SpecialRenderModel resolve(RandomSource random) {
            return baseModel.resolve(random);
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
        public Material.Baked particleMaterial() {
            return baseModel.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return baseModel.materialFlags();
        }
    }

    public abstract static class HalfBakedWrapperKey extends Misc.HasLogger implements ModelBakingKey {
        @Override
        public net.minecraft.client.renderer.block.dispatch.BlockStateModel bake(ModelBakingContext ctx) {
            BlockStateModelPart baseModel = ctx.getBakedPart();
            return bake(ctx, new HalfBakedPartWrapper(baseModel));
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
        Vector3f[] positions = new Vector3f[4];
        long[] uvs = new long[4];
        for (int vIdx = 0; vIdx < 4; vIdx++) {
            Vertex vertex = quad.verts[vIdx];
            positions[vIdx] = new Vector3f(
                    (float) (vertex.xyz.x + 0.5),
                    (float) (vertex.xyz.y + 0.5),
                    (float) (vertex.xyz.z + 0.5)
            );
            float u = quad.sprite.getU0() + (quad.sprite.getU1() - quad.sprite.getU0()) * (float) (vertex.uv.u + 0.5);
            float v = quad.sprite.getV0() + (quad.sprite.getV1() - quad.sprite.getV0()) * (float) (vertex.uv.v + 0.5);
            uvs[vIdx] = UVPair.pack(u, v);
        }
        BakedQuad baked = new BakedQuad(
                positions[0], positions[1], positions[2], positions[3],
                uvs[0], uvs[1], uvs[2], uvs[3],
                quad.face(), materialOf(quad.sprite, quad.colorIndex, applyDiffuseLighting)
        );
        return new HalfBakedQuad(quad, baked);
    }

    /** Chunk layer by the sprite's transparency. Better Foliage quads are never rendered as translucent. */
    private static BakedQuad.MaterialInfo materialOf(TextureAtlasSprite sprite, int tintIndex, boolean shade) {
        ChunkSectionLayer layer = ChunkSectionLayer.byTransparency(sprite.transparency()) == ChunkSectionLayer.SOLID
                ? ChunkSectionLayer.SOLID
                : ChunkSectionLayer.CUTOUT;
        RenderType itemType = Sheets.cutoutBlockItemSheet();
        // shading "upwards" means no directional shading
        return new BakedQuad.MaterialInfo(sprite, layer, itemType, itemType, itemType, tintIndex, shade ? null : Direction.UP, 0);
    }

    public static HalfBakedQuad unbake(BakedQuad bakedQuad) {
        Vertex[] verts = new Vertex[4];
        for (int vIdx = 0; vIdx < 4; vIdx++) {
            var position = bakedQuad.position(vIdx);
            long packed = bakedQuad.packedUV(vIdx);
            verts[vIdx] = new Vertex(
                    new Double3(position.x() - 0.5f, position.y() - 0.5f, position.z() - 0.5f),
                    new UV(UVPair.unpackU(packed), UVPair.unpackV(packed)),
                    new Color(255, 255, 255, 255)
            );
        }
        Quad unbaked = new Quad(
                verts[0],
                verts[1],
                verts[2],
                verts[3],
                null,
                bakedQuad.materialInfo().tintIndex(),
                bakedQuad.direction()
        );
        return new HalfBakedQuad(unbaked, bakedQuad);
    }

    public static List<HalfBakedQuad> unbakeQuads(BlockStateModelPart model) {
        List<HalfBakedQuad> result = new ArrayList<>();
        for (Direction face : Geometry.directionsAndNull) {
            for (BakedQuad quad : model.getQuads(face)) {
                result.add(unbake(quad));
            }
        }
        return result;
    }

    public static BlockStateModelPart bakePart(ModelBakingContext ctx) {
        return SimpleModelWrapper.bake(ctx.baker, ctx.location, ctx.transform);
    }
}
