package mods.betterfoliage.render.particle;

import mods.betterfoliage.config.MainConfig;
import mods.betterfoliage.model.Quads.Color;
import mods.betterfoliage.render.particle.LeafParticleRegistry.LeafParticleKey;
import mods.betterfoliage.util.Geometry.Double3;
import mods.betterfoliage.util.Misc;
import mods.betterfoliage.util.Random;
import net.minecraft.client.particle.IParticleRenderType;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;

public final class FallingLeaves {

    private FallingLeaves() {}

    public static class FallingLeafParticle extends AbstractParticle {

        public static final float biomeBrightnessMultiplier = 0.5f;

        public float rotationSpeed;
        public final boolean isMirrored;
        public boolean wasCollided;

        public FallingLeafParticle(
                ClientWorld world, BlockPos pos, LeafParticleKey leaf, int blockColor, java.util.Random random) {
            super(world, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            rotationSpeed = Random.randomF(random, (float) (Misc.PI2 / 80.0), (float) (Misc.PI2 / 50.0));
            isMirrored = Random.randomB();
            roll = Random.randomF(random, 0.0f, (float) Misc.PI2);
            oRoll = roll - rotationSpeed;
            lifetime = MathHelper.floor(
                    Random.randomD(0.6, 1.0) * MainConfig.Config.fallingLeaves.lifetime.get() * 20.0);
            yd = -MainConfig.Config.fallingLeaves.speed.get();
            quadSize = (float) MainConfig.Config.fallingLeaves.size.get() * 0.1f;
            if (leaf.getTintIndex() == -1) {
                setColor(leaf.getAvgColor());
            } else {
                setColor(leaf.getAvgColor(), new Color(blockColor));
            }
            sprite = LeafParticleRegistry.INSTANCE.get(leaf.getLeafType())
                    .get(Random.randomI(0, 1024));
        }

        @Override
        public boolean isValid() {
            return sprite != null;
        }

        @Override
        public void update() {
            if (random.nextFloat() > 0.95f) {
                rotationSpeed *= -1.0f;
            }
            if (age > lifetime - 20) {
                alpha = 0.05f * (lifetime - age);
            }
            if (onGround || wasCollided) {
                velocity.setTo(0.0, 0.0, 0.0);
                if (!wasCollided) {
                    age = Math.max(age, lifetime - 20);
                    wasCollided = true;
                }
            } else {
                double cosRotation = (float) Math.cos(roll);
                double sinRotation = (float) Math.sin(roll);
                double speed = MainConfig.Config.fallingLeaves.speed.get();
                double perturb = MainConfig.Config.fallingLeaves.perturb.get();
                velocity
                        .setTo(cosRotation, 0.0, sinRotation)
                        .mul(perturb)
                        .add(LeafWindTracker.INSTANCE.current)
                        .add(0.0, -1.0, 0.0)
                        .mul(speed);
                oRoll = roll;
                roll += rotationSpeed;
            }
        }

        @Override
        public IParticleRenderType getRenderType() {
            return IParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }

    public static class LeafWindTracker {
        public static final LeafWindTracker INSTANCE = new LeafWindTracker();

        public java.util.Random random = new java.util.Random();
        public final Double3 target = Double3.zero();
        public final Double3 current = Double3.zero();
        public long nextChange;

        static {
            MinecraftForge.EVENT_BUS.register(INSTANCE);
        }

        private LeafWindTracker() {}

        public void changeWind(World world) {
            nextChange = world.getGameTime() + 120 + random.nextInt(80);
            double direction = Misc.PI2 * random.nextDouble();
            double speed = Math.abs(random.nextGaussian()) * MainConfig.Config.fallingLeaves.windStrength.get()
                    + (world.isRaining() ? Math.abs(random.nextGaussian()) * MainConfig.Config.fallingLeaves.stormStrength.get() : 0.0);
            target.setTo(Math.cos(direction) * speed, 0.0, Math.sin(direction) * speed);
        }

        @SubscribeEvent
        public void handleWorldTick(TickEvent.WorldTickEvent event) {
            if (event.phase == TickEvent.Phase.START && event.side == LogicalSide.CLIENT) {
                World world = event.world;
                if (world.getDayTime() >= nextChange) {
                    changeWind(world);
                }
                double changeRate = world.isRaining() ? 0.015 : 0.005;
                current.add(
                        Misc.minmax(target.x - current.x, -changeRate, changeRate),
                        0.0,
                        Misc.minmax(target.z - current.z, -changeRate, changeRate));
            }
        }
    }
}