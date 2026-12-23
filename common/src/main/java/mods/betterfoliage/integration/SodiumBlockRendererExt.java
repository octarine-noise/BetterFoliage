package mods.betterfoliage.integration;

import net.caffeinemc.mods.sodium.client.render.chunk.terrain.material.Material;
import net.caffeinemc.mods.sodium.client.render.model.MutableQuadViewImpl;

public interface SodiumBlockRendererExt {

    MutableQuadViewImpl betterfoliage$beginQuad();

    void betterfoliage$bufferQuad(MutableQuadViewImpl quad, float[] brightness, Material material);

    void betterfoliage$setPosOffset(float x, float y, float z);
}
