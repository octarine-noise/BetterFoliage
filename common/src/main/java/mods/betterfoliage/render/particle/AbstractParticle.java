package mods.betterfoliage.render.particle;

import mods.betterfoliage.model.Quads.Color;
import mods.betterfoliage.model.Quads.HSB;
import mods.betterfoliage.util.Geometry.Double3;
import mods.betterfoliage.util.Collections;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import com.mojang.math.Axis;
import org.joml.Quaternionf;

public abstract class AbstractParticle extends SingleQuadParticle {

    public final Collections.Pair<Double3, Double3> billboardRot = Collections.Pair.of(
            Double3.zero(), Double3.zero());
    public final Double3 currentPos = Double3.zero();
    public final Double3 prevPos = Double3.zero();
    public final Double3 velocity = Double3.zero();

    public AbstractParticle(ClientLevel world, double x, double y, double z, TextureAtlasSprite sprite) {
        super(world, x, y, z, sprite);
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

    public abstract void update();

    public abstract boolean isValid();

    public void addIfValid() {
        if (isValid()) {
            Minecraft.getInstance().particleEngine.add(this);
        }
    }

    @Override
    public ParticleRenderType getGroup() {
        return ParticleRenderType.SINGLE_QUADS;
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    @Override
    public void extract(QuadParticleRenderState state, Camera camera, float tickDelta) {
        renderParticleQuad(state, camera, tickDelta);
    }

    public void renderParticleQuad(
            QuadParticleRenderState state,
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
        int lightmapCoord = getLightCoords(tickDelta);
        int color = ARGB.colorFromFloat(alpha, rCol, gCol, bCol);
        var cameraPos = camera.position();
        state.add(
                getLayer(),
                (float) (center.x - cameraPos.x()),
                (float) (center.y - cameraPos.y()),
                (float) (center.z - cameraPos.z()),
                rotation.x(), rotation.y(), rotation.z(), rotation.w(),
                (float) size,
                sprite.getU0(), sprite.getU1(), sprite.getV0(), sprite.getV1(),
                color,
                lightmapCoord
        );
    }

    public void renderParticleQuad(QuadParticleRenderState state, Camera camera, float tickDelta) {
        renderParticleQuad(
                state, camera, tickDelta,
                currentPos, prevPos,
                quadSize, roll, oRoll, this.sprite, this.alpha);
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
