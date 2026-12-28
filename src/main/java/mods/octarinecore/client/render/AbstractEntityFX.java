package mods.octarinecore.client.render;

import mods.octarinecore.Utils;
import mods.octarinecore.common.Geometry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

public abstract class AbstractEntityFX extends Particle {

    public static final double[] sin = new double[64];
    public static final double[] cos = new double[64];

    static {
        for (int idx = 0; idx < 64; idx++) {
            sin[idx] = Math.sin(Utils.PI2 / 64.0 * idx);
            cos[idx] = Math.cos(Utils.PI2 / 64.0 * idx);
        }
    }

    public final Utils.Pair<Geometry.Double3, Geometry.Double3> billboardRot =
        Utils.Pair.of(Geometry.Double3.zero(), Geometry.Double3.zero());
    public final Geometry.Double3 currentPos = Geometry.Double3.zero();
    public final Geometry.Double3 prevPos = Geometry.Double3.zero();
    public final Geometry.Double3 velocity = Geometry.Double3.zero();

    public AbstractEntityFX(World world, double x, double y, double z) {
        super(world, x, y, z);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        currentPos.setTo(posX, posY, posZ);
        prevPos.setTo(prevPosX, prevPosY, prevPosZ);
        velocity.setTo(motionX, motionY, motionZ);
        update();
        posX = currentPos.x;
        posY = currentPos.y;
        posZ = currentPos.z;
        motionX = velocity.x;
        motionY = velocity.y;
        motionZ = velocity.z;
    }

    public abstract void render(BufferBuilder worldRenderer, float partialTickTime);

    public abstract void update();

    public abstract boolean isValid();

    public void addIfValid() {
        if (isValid()) Minecraft.getMinecraft().effectRenderer.addEffect(this);
    }

    @Override
    public void renderParticle(BufferBuilder worldRenderer, Entity entity, float partialTickTime, float rotX, float rotZ, float rotYZ, float rotXY, float rotXZ) {
        billboardRot.first.setTo(rotX + rotXY, rotZ, rotYZ + rotXZ);
        billboardRot.second.setTo(rotX - rotXY, -rotZ, rotYZ - rotXZ);
        render(worldRenderer, partialTickTime);
    }

    public void renderParticleQuad(BufferBuilder worldRenderer, float partialTickTime) {
        renderParticleQuad(worldRenderer, partialTickTime, currentPos, prevPos, particleScale, 0, particleTexture, false, particleAlpha);
    }

    public void renderParticleQuad(
        BufferBuilder worldRenderer,
        float partialTickTime,
        Geometry.Double3 currentPos,
        Geometry.Double3 prevPos,
        double size,
        int rotation,
        TextureAtlasSprite icon,
        boolean isMirrored,
        float alpha
    ) {
        double minU = (isMirrored ? icon.getMinU() : icon.getMaxU());
        double maxU = (isMirrored ? icon.getMaxU() : icon.getMinU());
        double minV = icon.getMinV();
        double maxV = icon.getMaxV();

        Geometry.Double3 center = currentPos.copy().sub(prevPos).mul(partialTickTime).add(prevPos)
            .sub(interpPosX, interpPosY, interpPosZ);
        Geometry.Double3 v1 = rotation == 0 ? billboardRot.first.times(size) :
            Geometry.Double3.weight(billboardRot.first, cos[rotation & 63] * size, billboardRot.second, sin[rotation & 63] * size);
        Geometry.Double3 v2 = rotation == 0 ? billboardRot.second.times(size) :
            Geometry.Double3.weight(billboardRot.first, -sin[rotation & 63] * size, billboardRot.second, cos[rotation & 63] * size);

        int renderBrightness = this.getBrightnessForRender(partialTickTime);
        int brLow = renderBrightness >> 16 & 65535;
        int brHigh = renderBrightness & 65535;

        worldRenderer.pos(center.x - v1.x, center.y - v1.y, center.z - v1.z).tex(maxU, maxV)
            .color(particleRed, particleGreen, particleBlue, alpha).lightmap(brLow, brHigh).endVertex();
        worldRenderer.pos(center.x - v2.x, center.y - v2.y, center.z - v2.z).tex(maxU, minV)
            .color(particleRed, particleGreen, particleBlue, alpha).lightmap(brLow, brHigh).endVertex();
        worldRenderer.pos(center.x + v1.x, center.y + v1.y, center.z + v1.z).tex(minU, minV)
            .color(particleRed, particleGreen, particleBlue, alpha).lightmap(brLow, brHigh).endVertex();
        worldRenderer.pos(center.x + v2.x, center.y + v2.y, center.z + v2.z).tex(minU, maxV)
            .color(particleRed, particleGreen, particleBlue, alpha).lightmap(brLow, brHigh).endVertex();
    }

    @Override
    public int getFXLayer() {
        return 1;
    }

    public void setColor(int color) {
        particleBlue = (color & 255) / 256.0f;
        particleGreen = ((color >> 8) & 255) / 256.0f;
        particleRed = ((color >> 16) & 255) / 256.0f;
    }
}
