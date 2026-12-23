package mods.betterfoliage.integration;

import com.mojang.blaze3d.vertex.QuadInstance;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.material.DefaultMaterials;
import net.caffeinemc.mods.sodium.client.render.model.MutableQuadViewImpl;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.joml.Vector3fc;

/** Passes the quads of Better Foliage models to the Sodium block renderer. */
public class SodiumQuadOutput implements BlockQuadOutput {

    private SodiumBlockRendererExt renderer;
    private boolean forceOpaque;
    private final float[] brightness = new float[4];

    void begin(SodiumBlockRendererExt renderer, boolean forceOpaque) {
        this.renderer = renderer;
        this.forceOpaque = forceOpaque;
    }

    void end() {
        this.renderer = null;
    }

    public SodiumBlockRendererExt getRenderer() {
        return renderer;
    }

    @Override
    public void put(float x, float y, float z, BakedQuad baked, QuadInstance instance) {
        MutableQuadViewImpl quad = renderer.betterfoliage$beginQuad();
        for (int vertex = 0; vertex < 4; vertex++) {
            Vector3fc position = baked.position(vertex);
            long uv = baked.packedUV(vertex);
            brightness[vertex] = instance.getBrightness(vertex) / 255.0f;
            quad.setPos(vertex, x + position.x(), y + position.y(), z + position.z());
            quad.setColor(vertex, instance.getColor());
            quad.setUV(vertex, UVPair.unpackU(uv), UVPair.unpackV(uv));
            quad.setLight(vertex, instance.getLightCoords(vertex));
        }
        quad.cachedSprite(baked.materialInfo().sprite());
        ChunkSectionLayer layer = forceOpaque ? ChunkSectionLayer.SOLID : baked.materialInfo().layer();
        renderer.betterfoliage$bufferQuad(quad, brightness, DefaultMaterials.forChunkLayer(layer));
    }
}
