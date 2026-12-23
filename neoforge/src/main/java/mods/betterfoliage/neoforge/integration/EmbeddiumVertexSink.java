package mods.betterfoliage.neoforge.integration;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.embeddedt.embeddium.impl.model.quad.properties.ModelQuadFacing;
import org.embeddedt.embeddium.impl.render.chunk.compile.ChunkBuildBuffers;
import org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material;
import org.embeddedt.embeddium.impl.render.chunk.vertex.builder.ChunkMeshBufferBuilder;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexEncoder;

/**
 * Collects the quads of Better Foliage models and writes them into the mesh buffers of an Embeddium chunk build.
 */
public class EmbeddiumVertexSink implements VertexConsumer {

    private final ChunkVertexEncoder.Vertex[] quad = ChunkVertexEncoder.Vertex.uninitializedQuad();
    private int vertexIdx = 0;

    private Material material;
    private ChunkMeshBufferBuilder target;

    private boolean hasPendingVertex = false;
    private float x, y, z, u, v;
    private int color = -1;
    private int light;

    public void begin(ChunkBuildBuffers buffers, Material material) {
        this.material = material;
        this.target = buffers.get(material).getVertexBuffer(ModelQuadFacing.UNASSIGNED);
        this.vertexIdx = 0;
        this.hasPendingVertex = false;
    }

    public void end() {
        commitPendingVertex();
        this.material = null;
        this.target = null;
        this.vertexIdx = 0;
    }

    @Override
    public void addVertex(float x, float y, float z, int color, float u, float v,
                          int packedOverlay, int packedLight, float normalX, float normalY, float normalZ) {
        commitPendingVertex();
        emit(x, y, z, argbToAbgr(color), u, v, packedLight);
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
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        this.color = (alpha & 0xFF) << 24 | (blue & 0xFF) << 16 | (green & 0xFF) << 8 | (red & 0xFF);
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

    /** Embeddium vertex colors are ABGR */
    private void emit(float x, float y, float z, int abgr, float u, float v, int light) {
        ChunkVertexEncoder.Vertex vertex = quad[vertexIdx];
        vertex.x = x;
        vertex.y = y;
        vertex.z = z;
        vertex.color = abgr;
        vertex.u = u;
        vertex.v = v;
        vertex.light = light;
        if (++vertexIdx == 4) {
            vertexIdx = 0;
            target.push(quad, material);
        }
    }

    private static int argbToAbgr(int argb) {
        return (argb & 0xFF00FF00) | ((argb & 0x00FF0000) >>> 16) | ((argb & 0x000000FF) << 16);
    }
}
