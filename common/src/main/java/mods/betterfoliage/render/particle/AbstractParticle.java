package mods.betterfoliage.render.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import mods.betterfoliage.model.Quads.Color;
import mods.betterfoliage.model.Quads.HSB;
import mods.betterfoliage.util.Geometry.Double3;
import mods.betterfoliage.util.Collections;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import com.mojang.math.Axis;
import org.joml.Quaternionf;

public abstract class AbstractParticle extends TextureSheetParticle {

    public final Collections.Pair<Double3, Double3> billboardRot = Collections.Pair.of(
            Double3.zero(), Double3.zero());
    public final Double3 currentPos = Double3.zero();
    public final Double3 prevPos = Double3.zero();
    public final Double3 velocity = Double3.zero();

    public AbstractParticle(ClientLevel world, double x, double y, double z) {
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
    public void render(VertexConsumer vertexBuilder, Camera camera, float tickDelta) {
        super.render(vertexBuilder, camera, tickDelta);
    }

    public void renderParticleQuad(
            VertexConsumer vertexConsumer,
            Camera camera,
            float tickDelta,
            Double3 currentPos,
            Double3 prevPos,
            double size,
            float currentAngle,
            float prevAngle,
            TextureAtlasSprite sprite,
            float alpha) {

        Double3 center = Double3.lerp(tickDelta, prevPos, currentPos);
        float angle = Mth.lerp(tickDelta, prevAngle, currentAngle);
        Quaternionf rotation = new Quaternionf(camera.rotation());
        rotation.mul(Axis.ZP.rotation(angle));
        int lightmapCoord = getLightColor(tickDelta);

        // Camera.rotation() faces the opposite way since 1.20.5, so the corners are mirrored to keep the front side visible
        Double3[] coords = new Double3[]{
                new Double3(1.0, -1.0, 0.0),
                new Double3(1.0, 1.0, 0.0),
                new Double3(-1.0, 1.0, 0.0),
                new Double3(-1.0, -1.0, 0.0)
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

    public void renderParticleQuad(VertexConsumer vertexConsumer, Camera camera, float tickDelta) {
        renderParticleQuad(
                vertexConsumer, camera, tickDelta,
                currentPos, prevPos,
                quadSize, roll, oRoll, this.sprite, this.alpha);
    }

    private void renderVertex(
            VertexConsumer vertexConsumer, Double3 vertex, float u, float v, float alpha, int lightmapCoord) {
        vertexConsumer
                .addVertex((float) vertex.x, (float) vertex.y, (float) vertex.z)
                .setUv(u, v)
                .setColor(rCol, gCol, bCol, alpha)
                .setLight(lightmapCoord);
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