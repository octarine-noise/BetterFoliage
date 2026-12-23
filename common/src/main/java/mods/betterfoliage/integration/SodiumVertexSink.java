package mods.betterfoliage.integration;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.material.Material;
import net.caffeinemc.mods.sodium.client.render.model.MutableQuadViewImpl;

/**
 * Collects the quads of Better Foliage models and passes them to the Sodium block renderer.
 */
public class SodiumVertexSink implements VertexConsumer {

    private SodiumBlockRendererExt renderer;
    private Material material;
    private MutableQuadViewImpl quad;
    private int vertexIdx = 0;

    private boolean hasPendingVertex = false;
    private float x, y, z, u, v;
    private int color = -1;
    private int light;

    public void begin(SodiumBlockRendererExt renderer, Material material) {
        this.renderer = renderer;
        this.material = material;
        this.quad = renderer.betterfoliage$beginQuad();
        this.vertexIdx = 0;
        this.hasPendingVertex = false;
    }

    public void end() {
        commitPendingVertex();
        this.renderer = null;
        this.material = null;
        this.quad = null;
        this.vertexIdx = 0;
    }

    public SodiumBlockRendererExt getRenderer() {
        return renderer;
    }

    @Override
    public void addVertex(float x, float y, float z, int color, float u, float v,
                          int packedOverlay, int packedLight, float normalX, float normalY, float normalZ) {
        commitPendingVertex();
        emit(x, y, z, color, u, v, packedLight);
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        commitPendingVertex();
        this.x = x;
        this.y = y;
        this.z = z;
        this.hasPendingVertex = true;
        return this;
    }

    @Override
    public VertexConsumer setColor(int argb) {
        this.color = argb;
        return this;
    }

    @Override
    public VertexConsumer setLineWidth(float width) {
        return this;
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        this.color = (alpha & 0xFF) << 24 | (red & 0xFF) << 16 | (green & 0xFF) << 8 | (blue & 0xFF);
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        this.u = u;
        this.v = v;
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        this.light = (u & 0xFFFF) | (v << 16);
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        return this;
    }

    private void commitPendingVertex() {
        if (hasPendingVertex) {
            hasPendingVertex = false;
            emit(x, y, z, color, u, v, light);
        }
    }

    private void emit(float x, float y, float z, int color, float u, float v, int light) {
        quad.setPos(vertexIdx, x, y, z);
        quad.setColor(vertexIdx, color);
        quad.setUV(vertexIdx, u, v);
        quad.setLight(vertexIdx, light);
        if (++vertexIdx == 4) {
            vertexIdx = 0;
            renderer.betterfoliage$bufferQuad(quad, material);
            quad = renderer.betterfoliage$beginQuad();
        }
    }
}
