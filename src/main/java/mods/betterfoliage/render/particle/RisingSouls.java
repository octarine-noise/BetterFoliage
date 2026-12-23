package mods.betterfoliage.render.particle;

import com.mojang.blaze3d.vertex.IVertexBuilder;
import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.config.MainConfig;
import mods.betterfoliage.model.SpriteSets.SpriteDelegate;
import mods.betterfoliage.model.SpriteSets.SpriteSetDelegate;
import mods.betterfoliage.util.Collections;
import mods.betterfoliage.util.Geometry.Double3;
import mods.betterfoliage.util.Misc;
import mods.betterfoliage.util.Random;
import mods.betterfoliage.util.Sprites;
import net.minecraft.client.particle.IParticleRenderType;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

import java.util.Deque;
import java.util.LinkedList;

public final class RisingSouls {

    private RisingSouls() {}

    public static class RisingSoulParticle extends AbstractParticle {

        public final Deque<Double3> particleTrail = new LinkedList<Double3>();
        public final double initialPhase;

        private static final SpriteSetDelegate HEAD_ICONS_DELEGATE = new SpriteSetDelegate(
                Sprites.Atlas.PARTICLES,
                new java.util.function.Function<ResourceLocation, ResourceLocation>() {
                    @Override
                    public ResourceLocation apply(ResourceLocation id) {
                        return id;
                    }
                },
                idx -> new ResourceLocation(BetterFoliageMod.MOD_ID, "particle/rising_soul_" + idx));

        private static final SpriteDelegate TRACK_ICON_DELEGATE = new SpriteDelegate(
                Sprites.Atlas.PARTICLES,
                new java.util.function.Supplier<ResourceLocation>() {
                    @Override
                    public ResourceLocation get() {
                        return new ResourceLocation(BetterFoliageMod.MOD_ID, "particle/soul_track");
                    }
                });

        public RisingSoulParticle(ClientWorld world, BlockPos pos) {
            super(world, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
            initialPhase = Random.randomD(0.0, Misc.PI2);
            yd = 0.1;
            gravity = 0.0f;
            sprite = HEAD_ICONS_DELEGATE.get().get(Random.randomI(0, 1024));
            lifetime = MathHelper.floor(
                    (0.6 + 0.4 * Random.randomD()) * MainConfig.Config.risingSoul.lifetime.get() * 20.0);
        }

        @Override
        public boolean isValid() {
            return true;
        }

        @Override
        public void update() {
            double phase = initialPhase + (age * Misc.PI2 / 64.0);
            double cosPhase = Math.cos(phase);
            double sinPhase = Math.sin(phase);
            double perturb = MainConfig.Config.risingSoul.perturb.get();
            velocity.setTo(new Double3(cosPhase * perturb, 0.1, sinPhase * perturb));

            particleTrail.addFirst(currentPos.copy());
            while (particleTrail.size() > MainConfig.Config.risingSoul.trailLength.get()) {
                particleTrail.removeLast();
            }

            if (!MainConfig.Config.enabled.get()) {
                remove();
            }
        }

        @Override
        public void render(IVertexBuilder vertexBuilder, ActiveRenderInfo camera, float tickDelta) {
            float alpha = (float) MainConfig.Config.risingSoul.opacity.get();
            if (age > lifetime - 40) {
                alpha *= (lifetime - age) / 40.0f;
            }

            renderParticleQuad(
                    vertexBuilder, camera, tickDelta,
                    currentPos, prevPos,
                    MainConfig.Config.risingSoul.headSize.get() * 0.25,
                    roll, oRoll, sprite, alpha);

            final double[] scale = {MainConfig.Config.risingSoul.trailSize.get() * 0.25};
            final float[] trailAlpha = {alpha};
            final float decayOpacity = (float) MainConfig.Config.risingSoul.opacityDecay.get();
            final double sizeDecay = MainConfig.Config.risingSoul.sizeDecay.get();
            final int trailDensity = MainConfig.Config.risingSoul.trailDensity.get();
            final TextureAtlasSprite trackIcon = TRACK_ICON_DELEGATE.get();

            Collections.forEachPairIndexed(particleTrail, new Collections.TriConsumer<Double3>() {
                @Override
                public void accept(int idx, Double3 current, Double3 previous) {
                    scale[0] *= sizeDecay;
                    trailAlpha[0] *= decayOpacity;
                    if (idx % trailDensity == 0) {
                        renderParticleQuad(
                                vertexBuilder, camera, tickDelta,
                                current, previous,
                                scale[0],
                                roll, oRoll, trackIcon, trailAlpha[0]);
                    }
                }
            });
        }

        @Override
        public IParticleRenderType getRenderType() {
            return IParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }
}