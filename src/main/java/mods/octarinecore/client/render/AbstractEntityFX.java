package mods.octarinecore.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import static mods.octarinecore.Utils.PI2;

public abstract class AbstractEntityFX extends EntityFX {

    public static final double[] sin = new double[64];
    public static final double[] cos = new double[64];

    static {
        for (int idx = 0; idx < 64; idx++) {
            sin[idx] = Math.sin(PI2 / 64.0 * idx);
            cos[idx] = Math.cos(PI2 / 64.0 * idx);
        }
    }

    public final mods.octarinecore.Utils.Pair<Geometry.Double3, Geometry.Double3> billboardRot =
        mods.octarinecore.Utils.pair(Geometry.Double3.zero(), Geometry.Double3.zero());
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

    public abstract void render(Tessellator tessellator, float partialTickTime);

    public abstract void update();

    public abstract boolean isValid();

    public void addIfValid() {
        if (isValid()) Minecraft.getMinecraft().effectRenderer.addEffect(this);
    }

    @Override
    public void renderParticle(Tessellator tessellator, float partialTickTime, float rotX, float rotZ, float rotYZ, float rotXY, float rotXZ) {
        billboardRot.first.setTo(rotX + rotXY, rotZ, rotYZ + rotXZ);
        billboardRot.second.setTo(rotX - rotXY, -rotZ, rotYZ - rotXZ);
        render(tessellator, partialTickTime);
    }

    public void renderParticleQuad(Tessellator tessellator, float partialTickTime) {
        renderParticleQuad(tessellator, partialTickTime, this.currentPos, this.prevPos, particleScale, 0, particleIcon, false, particleAlpha);
    }

    public void renderParticleQuad(
        Tessellator tessellator,
        float partialTickTime,
        Geometry.Double3 currentPos,
        Geometry.Double3 prevPos,
        double size,
        int rotation,
        IIcon icon,
        boolean isMirrored,
        float alpha
    ) {
        double minU = (isMirrored ? icon.getMinU() : icon.getMaxU());
        double maxU = (isMirrored ? icon.getMaxU() : icon.getMinU());
        double minV = icon.getMinV();
        double maxV = icon.getMaxV();

        Geometry.Double3 center = currentPos.copy().sub(prevPos).mul(partialTickTime).add(prevPos).sub(interpPosX, interpPosY, interpPosZ);
        Geometry.Double3 v1 = rotation == 0 ? billboardRot.first.times(size) :
            Geometry.Double3.weight(billboardRot.first, cos[rotation & 63] * size, billboardRot.second, sin[rotation & 63] * size);
        Geometry.Double3 v2 = rotation == 0 ? billboardRot.second.times(size) :
            Geometry.Double3.weight(billboardRot.first, -sin[rotation & 63] * size, billboardRot.second, cos[rotation & 63] * size);

        tessellator.setColorRGBA_F(this.particleRed, this.particleGreen, this.particleBlue, alpha);
        tessellator.addVertexWithUV(center.x - v1.x, center.y - v1.y, center.z - v1.z, maxU, maxV);
        tessellator.addVertexWithUV(center.x - v2.x, center.y - v2.y, center.z - v2.z, maxU, minV);
        tessellator.addVertexWithUV(center.x + v1.x, center.y + v1.y, center.z + v1.z, minU, minV);
        tessellator.addVertexWithUV(center.x + v2.x, center.y + v2.y, center.z + v2.z, minU, maxV);
    }

    public void renderParticleQuad(Tessellator tessellator, float partialTickTime, int rotation, boolean isMirrored) {
        renderParticleQuad(tessellator, partialTickTime, this.currentPos, this.prevPos, particleScale, rotation, particleIcon, isMirrored, particleAlpha);
    }

    public void renderParticleQuad(Tessellator tessellator, float partialTickTime, double size, float alpha) {
        renderParticleQuad(tessellator, partialTickTime, this.currentPos, this.prevPos, size, 0, particleIcon, false, alpha);
    }

    public void renderParticleQuad(Tessellator tessellator, float partialTickTime, Geometry.Double3 currentPos, Geometry.Double3 prevPos, double size, float alpha, IIcon icon) {
        renderParticleQuad(tessellator, partialTickTime, currentPos, prevPos, size, 0, icon, false, alpha);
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
