package mods.betterfoliage.forge.integration;

import com.mojang.blaze3d.vertex.VertexConsumer;
import me.jellysquid.mods.sodium.client.model.quad.properties.ModelQuadFacing;
import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.material.Material;
import me.jellysquid.mods.sodium.client.render.chunk.vertex.builder.ChunkMeshBufferBuilder;
import me.jellysquid.mods.sodium.client.render.chunk.vertex.format.ChunkVertexEncoder;

/**
 * Collects the quads of Better Foliage models and writes them into the mesh buffers of an Embeddium chunk build.
 */
public class EmbeddiumVertexSink implements VertexConsumer {

    private final ChunkVertexEncoder.Vertex[] quad = ChunkVertexEncoder.Vertex.uninitializedQuad();
    private int vertexIdx = 0;

    private ChunkBuildBuffers buffers;
    private Material material;
    private ChunkMeshBufferBuilder target;

    private float x, y, z, u, v;
    private int color = -1;
    private int light;
    private boolean hasDefaultColor = false;
    private int defaultColor = -1;

    public void begin(ChunkBuildBuffers buffers, Material material) {
        this.buffers = buffers;
        this.material = material;
        this.target = buffers.get(material).getVertexBuffer(ModelQuadFacing.UNASSIGNED);
        this.vertexIdx = 0;
    }

    public void end() {
        this.buffers = null;
        this.material = null;
        this.target = null;
        this.vertexIdx = 0;
    }

    public ChunkBuildBuffers getBuffers() {
        return buffers;
    }

    @Override
    public void vertex(float x, float y, float z, float red, float green, float blue, float alpha,
                       float texU, float texV, int overlayUV, int lightmapUV,
                       float normalX, float normalY, float normalZ) {
        emit(x, y, z, packColor(component(red), component(green), component(blue), component(alpha)), texU, texV, lightmapUV);
    }

    @Override
    public VertexConsumer vertex(double x, double y, double z) {
        this.x = (float) x;
        this.y = (float) y;
        this.z = (float) z;
        return this;
    }

    @Override
    public VertexConsumer color(int red, int green, int blue, int alpha) {
        this.color = packColor(red, green, blue, alpha);
        return this;
    }

    @Override
    public VertexConsumer uv(float u, float v) {
        this.u = u;
        this.v = v;
        return this;
    }

    @Override
    public VertexConsumer overlayCoords(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer uv2(int u, int v) {
        this.light = (u & 0xFFFF) | (v << 16);
        return this;
    }

    @Override
    public VertexConsumer normal(float x, float y, float z) {
        return this;
    }

    @Override
    public void endVertex() {
        emit(x, y, z, hasDefaultColor ? defaultColor : color, u, v, light);
    }

    @Override
    public void defaultColor(int red, int green, int blue, int alpha) {
        this.hasDefaultColor = true;
        this.defaultColor = packColor(red, green, blue, alpha);
    }

    @Override
    public void unsetDefaultColor() {
        this.hasDefaultColor = false;
    }

    private void emit(float x, float y, float z, int color, float u, float v, int light) {
        ChunkVertexEncoder.Vertex vertex = quad[vertexIdx];
        vertex.x = x;
        vertex.y = y;
        vertex.z = z;
        vertex.color = color;
        vertex.u = u;
        vertex.v = v;
        vertex.light = light;
        if (++vertexIdx == 4) {
            vertexIdx = 0;
            target.push(quad, material);
        }
    }

    private static int component(float value) {
        return Math.max(0, Math.min(255, (int) (value * 255.0F)));
    }

    /** Embeddium vertex colors are ABGR */
    private static int packColor(int red, int green, int blue, int alpha) {
        return (alpha & 0xFF) << 24 | (blue & 0xFF) << 16 | (green & 0xFF) << 8 | (red & 0xFF);
    }
}
