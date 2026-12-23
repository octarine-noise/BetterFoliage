package mods.betterfoliage.render.particle;

import com.mojang.blaze3d.vertex.IVertexBuilder;
import mods.betterfoliage.model.Quads.Color;
import mods.betterfoliage.model.Quads.HSB;
import mods.betterfoliage.util.Geometry.Double3;
import mods.betterfoliage.util.Collections;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.SpriteTexturedParticle;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Quaternion;
import net.minecraft.util.math.vector.Vector3f;

public abstract class AbstractParticle extends SpriteTexturedParticle {

    public final Collections.Pair<Double3, Double3> billboardRot = Collections.Pair.of(
            Double3.zero(), Double3.zero());
    public final Double3 currentPos = Double3.zero();
    public final Double3 prevPos = Double3.zero();
    public final Double3 velocity = Double3.zero();

    public AbstractParticle(ClientWorld world, double x, double y, double z) {
        super(world, x, y, z);
    }

    @Override
    public void tick() {
        super.tick();
        currentPos.setTo(x, y, z);
        prevPos.setTo(xo, yo, zo);
        velocity.setTo(xd, yd, zd);
        update();
        x = currentPos.x;
        y = currentPos.y;
        z = currentPos.z;
        xd = velocity.x;
        yd = velocity.y;
        zd = velocity.z;
    }

  /** Update particle on world tick. */
    public abstract void update();

    /** True if the particle is renderable. */
    public abstract boolean isValid();

    /** Add the particle to the effect renderer if it is valid. */
    public void addIfValid() {
        if (isValid()) {
            Minecraft.getInstance().particleEngine.add(this);
        }
    }

    @Override
    public void render(IVertexBuilder vertexBuilder, ActiveRenderInfo camera, float tickDelta) {
        super.render(vertexBuilder, camera, tickDelta);
    }

    public void renderParticleQuad(
            IVertexBuilder vertexConsumer,
            ActiveRenderInfo camera,
            float tickDelta,
            Double3 currentPos,
            Double3 prevPos,
            double size,
            float currentAngle,
            float prevAngle,
            TextureAtlasSprite sprite,
            float alpha) {

        Double3 center = Double3.lerp(tickDelta, prevPos, currentPos);
        float angle = MathHelper.lerp(tickDelta, prevAngle, currentAngle);
        Quaternion rotation = camera.rotation().copy();
        rotation.mul(Vector3f.ZP.rotation(angle));
        int lightmapCoord = getLightColor(tickDelta);

        Double3[] coords = new Double3[]{
                new Double3(-1.0, -1.0, 0.0),
                new Double3(-1.0, 1.0, 0.0),
                new Double3(1.0, 1.0, 0.0),
                new Double3(1.0, -1.0, 0.0)
        };
        Double3 cameraPos = new Double3(camera.getPosition().x(), camera.getPosition().y(), camera.getPosition().z());
        for (int i = 0; i < coords.length; i++) {
            coords[i] = coords[i].rotate(rotation).mul(size).add(center).sub(cameraPos);
        }

        renderVertex(vertexConsumer, coords[0], sprite.getU1(), sprite.getV1(), alpha, lightmapCoord);
        renderVertex(vertexConsumer, coords[1], sprite.getU1(), sprite.getV0(), alpha, lightmapCoord);
        renderVertex(vertexConsumer, coords[2], sprite.getU0(), sprite.getV0(), alpha, lightmapCoord);
        renderVertex(vertexConsumer, coords[3], sprite.getU0(), sprite.getV1(), alpha, lightmapCoord);
    }

    public void renderParticleQuad(IVertexBuilder vertexConsumer, ActiveRenderInfo camera, float tickDelta) {
        renderParticleQuad(
                vertexConsumer, camera, tickDelta,
                currentPos, prevPos,
                quadSize, roll, oRoll, this.sprite, this.alpha);
    }

    private void renderVertex(
            IVertexBuilder vertexConsumer, Double3 vertex, float u, float v, float alpha, int lightmapCoord) {
        vertexConsumer
                .vertex(vertex.x, vertex.y, vertex.z)
                .uv(u, v)
                .color(rCol, gCol, bCol, alpha)
                .uv2(lightmapCoord)
                .endVertex();
    }

    public void setColor(Color color) {
        rCol = color.red / 256.0f;
        gCol = color.green / 256.0f;
        bCol = color.blue / 256.0f;
    }

    public void setColor(Color color1, Color color2) {
        HSB hsb1 = color1.asHSB();
        HSB hsb2 = color2.asHSB();
        setColor(hsb1.saturation > hsb2.saturation ? color1 : color2);
    }
}