package mods.betterfoliage.integration;

import net.caffeinemc.mods.sodium.client.render.chunk.terrain.material.Material;
import net.caffeinemc.mods.sodium.client.render.frapi.mesh.MutableQuadViewImpl;

/**
 * Access to the quad output of the Sodium block renderer, implemented on it by a mixin.
 */
public interface SodiumBlockRendererExt {

    /** @return the cleared quad editor of the renderer */
    MutableQuadViewImpl betterfoliage$beginQuad();

    /**
     * Writes a finished quad into the chunk build buffers. Sodium takes care of translucency sorting,
     * animated textures and the shader data of Iris.
     */
    void betterfoliage$bufferQuad(MutableQuadViewImpl quad, Material material);

    /** Sets the offset added to the block-local vertex positions */
    void betterfoliage$setPosOffset(float x, float y, float z);
}
