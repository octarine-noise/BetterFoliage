package mods.betterfoliage.render.lighting;

public interface ForgeVertexLighter {

    void updateVertexLightmap(float[] normal, float[] lightmap, float x, float y, float z);

    void updateVertexColor(float[] normal, float[] color, float x, float y, float z, float tint, int multiplier);

    interface ForgeVertexLighterAccess {
        ForgeVertexLighter getVertexLighter();
        void setVertexLighter(ForgeVertexLighter vertexLighter);
    }
}