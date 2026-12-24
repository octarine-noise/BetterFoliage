package mods.betterfoliage.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.octarinecore.client.render.AbstractEntityFX;
import mods.octarinecore.client.render.Geometry;
import mods.octarinecore.client.resource.ResourceHandler;
import mods.octarinecore.client.resource.ResourceHandler.IconHolder;
import mods.octarinecore.client.resource.ResourceHandler.IconSet;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import org.apache.logging.log4j.Level;

import java.util.Deque;
import java.util.LinkedList;

import static mods.octarinecore.Utils.forEachPairIndexed;

public class EntityRisingSoulFX extends AbstractEntityFX {

    public final Deque<Geometry.Double3> particleTrail = new LinkedList<Geometry.Double3>();
    public final int initialPhase;

    public EntityRisingSoulFX(World world, int x, int y, int z) {
        super(world, (double) x + 0.5, (double) y + 1.0, (double) z + 0.5);
        initialPhase = rand.nextInt(64);
        motionY = 0.1;
        particleGravity = 0.0f;
        particleIcon = RisingSoulTextures.headIcons.get(rand.nextInt(256));
        particleMaxAge = MathHelper.floor_double((0.6 + 0.4 * rand.nextDouble()) * Config.risingSoul.lifetime.get() * 20.0);
    }

    @Override
    public boolean isValid() {
        return true;
    }

    @Override
    public void update() {
        int phase = (initialPhase + particleAge) % 64;
        velocity.setTo(cos[phase] * Config.risingSoul.perturb.get(), 0.1, sin[phase] * Config.risingSoul.perturb.get());

        particleTrail.addFirst(currentPos.copy());
        while (particleTrail.size() > Config.risingSoul.trailLength.get()) particleTrail.removeLast();

        if (!Config.enabled.get()) setDead();
    }

    @Override
    public void render(Tessellator tessellator, float partialTickTime) {
        float alpha = Config.risingSoul.opacity.get();
        if (particleAge > particleMaxAge - 40) alpha *= (particleMaxAge - particleAge) / 40.0f;

        renderParticleQuad(
            tessellator, partialTickTime, currentPos, prevPos,
            Config.risingSoul.headSize.get() * 0.25, 0, particleIcon, false, alpha
        );

        final double[] scale = new double[] { Config.risingSoul.trailSize.get() * 0.25 };
        final float[] trailAlpha = new float[] { alpha };
        forEachPairIndexed(particleTrail, (idx, current, previous) -> {
            scale[0] *= Config.risingSoul.sizeDecay.get();
            trailAlpha[0] *= Config.risingSoul.opacityDecay.get();
            if (idx % Config.risingSoul.trailDensity.get() == 0) {
                renderParticleQuad(
                    tessellator, partialTickTime, current, previous,
                    scale[0], 0, RisingSoulTextures.trackIcon.icon, false, trailAlpha[0]
                );
            }
        });
    }

    @SideOnly(Side.CLIENT)
    public static class RisingSoulTextures extends ResourceHandler {
        public static final RisingSoulTextures INSTANCE = new RisingSoulTextures();

        public static IconSet headIcons;
        public static IconHolder trackIcon;

        public RisingSoulTextures() {
            super(BetterFoliageMod.MOD_ID);
            headIcons = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "rising_soul_%d");
            trackIcon = iconStatic(BetterFoliageMod.LEGACY_DOMAIN, "soul_track");
        }

        @Override
        public void afterStitch() {
            Client.log(Level.INFO, "Registered " + headIcons.num + " soul particle textures");
        }
    }
}
