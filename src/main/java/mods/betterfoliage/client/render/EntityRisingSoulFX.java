package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.octarinecore.Utils;
import mods.octarinecore.client.render.AbstractEntityFX;
import mods.octarinecore.client.resource.ResourceHandler;
import mods.octarinecore.common.Geometry;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Level;

import java.util.Deque;
import java.util.LinkedList;

@SideOnly(Side.CLIENT)
public class EntityRisingSoulFX extends AbstractEntityFX {

    public final Deque<Geometry.Double3> particleTrail = new LinkedList<Geometry.Double3>();
    public final int initialPhase = rand.nextInt(64);

    public EntityRisingSoulFX(World world, BlockPos pos) {
        super(world, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        motionY = 0.1;
        particleGravity = 0.0f;
        particleTexture = RisingSoulTextures.INSTANCE.headIcons.get(rand.nextInt(256));
        particleMaxAge = MathHelper.floor((0.6 + 0.4 * rand.nextDouble()) * Config.INSTANCE.risingSoul.lifetime.get() * 20.0);
    }

    @Override
    public boolean isValid() {
        return true;
    }

    @Override
    public void update() {
        int phase = (initialPhase + particleAge) % 64;
        velocity.setTo(cos[phase] * Config.INSTANCE.risingSoul.perturb.get(), 0.1, sin[phase] * Config.INSTANCE.risingSoul.perturb.get());

        particleTrail.addFirst(currentPos.copy());
        while (particleTrail.size() > Config.INSTANCE.risingSoul.trailLength.get()) particleTrail.removeLast();

        if (!Config.INSTANCE.enabled.get()) setExpired();
    }

    @Override
    public void render(BufferBuilder worldRenderer, float partialTickTime) {
        float alpha = Config.INSTANCE.risingSoul.opacity.get();
        if (particleAge > particleMaxAge - 40) alpha *= (particleMaxAge - particleAge) / 40.0f;

        renderParticleQuad(worldRenderer, partialTickTime, currentPos, prevPos,
            Config.INSTANCE.risingSoul.headSize.get() * 0.25, 0, particleTexture, false, alpha);

        final float[] scale = new float[] { (float) (Config.INSTANCE.risingSoul.trailSize.get() * 0.25) };
        final float[] trailAlpha = new float[] { alpha };
        Utils.forEachPairIndexed(particleTrail, new Utils.PairIndexedConsumer<Geometry.Double3>() {
            @Override
            public void accept(int idx, Geometry.Double3 current, Geometry.Double3 previous) {
                scale[0] *= Config.INSTANCE.risingSoul.sizeDecay.get();
                trailAlpha[0] *= Config.INSTANCE.risingSoul.opacityDecay.get();
                if (idx % Config.INSTANCE.risingSoul.trailDensity.get() == 0) {
                    renderParticleQuad(worldRenderer, partialTickTime, current, previous, scale[0], 0,
                        RisingSoulTextures.INSTANCE.trackIcon.icon, false, trailAlpha[0]);
                }
            }
        });
    }

    @SideOnly(Side.CLIENT)
    public static class RisingSoulTextures extends ResourceHandler {
        public static final RisingSoulTextures INSTANCE = new RisingSoulTextures();

        public final IconSet headIcons = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "blocks/rising_soul_%d");
        public final IconHolder trackIcon = iconStatic(BetterFoliageMod.LEGACY_DOMAIN, "blocks/soul_track");

        private RisingSoulTextures() {
            super(BetterFoliageMod.MOD_ID);
        }

        @Override
        public void afterPreStitch() {
            Client.log(Level.INFO, "Registered " + headIcons.num + " soul particle textures");
        }
    }
}
