package mods.betterfoliage.client.render;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.texture.LeafRegistry;
import mods.octarinecore.client.render.AbstractEntityFX;
import mods.octarinecore.client.render.Geometry;
import mods.octarinecore.client.render.PixelFormat.HSB;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import org.lwjgl.opengl.GL11;

import java.util.Random;

import static mods.octarinecore.Utils.PI2;
import static mods.octarinecore.Utils.minmax;
import static mods.octarinecore.Utils.random;
import static net.minecraftforge.common.util.ForgeDirection.DOWN;

public class EntityFallingLeavesFX extends AbstractEntityFX {

    public static final float biomeBrightnessMultiplier = 0.5f;

    public int particleRot;
    public boolean rotPositive = true;
    public final boolean isMirrored;
    public boolean wasOnGround = false;

    public EntityFallingLeavesFX(World world, int x, int y, int z) {
        super(world, (double) x + 0.5, (double) y, (double) z + 0.5);
        particleRot = rand.nextInt(64);
        isMirrored = (rand.nextInt() & 1) == 1;

        particleMaxAge = MathHelper.floor_double(random(0.6, 1.0) * Config.fallingLeaves.lifetime.get() * 20.0);
        motionY = -Config.fallingLeaves.speed.get();
        particleScale = (float) (Config.fallingLeaves.size.get() * 0.1);

        Block block = world.getBlock(x, y, z);
        LeafRegistry.LeafInfo leafInfo = LeafRegistry.leaves.get(block.getIcon(world, x, y, z, DOWN.ordinal()));
        if (leafInfo != null) {
            particleIcon = leafInfo.particleTextures().get(rand.nextInt(1024));
            calculateParticleColor(leafInfo.averageColor, block.colorMultiplier(world, x, y, z));
        }
    }

    @Override
    public boolean isValid() {
        return particleIcon != null;
    }

    @Override
    public void update() {
        if (rand.nextFloat() > 0.95f) rotPositive = !rotPositive;
        if (particleAge > particleMaxAge - 20) particleAlpha = 0.05f * (particleMaxAge - particleAge);

        if (onGround || wasOnGround) {
            velocity.setTo(0.0, 0.0, 0.0);
            if (!wasOnGround) {
                particleAge = Math.max(particleAge, particleMaxAge - 20);
                wasOnGround = true;
            }
        } else {
            velocity.setTo(cos[particleRot], 0.0, sin[particleRot]).mul(Config.fallingLeaves.perturb.get())
                .add(LeafWindTracker.current).add(0.0, -1.0, 0.0).mul(Config.fallingLeaves.speed.get());
            particleRot = (particleRot + (rotPositive ? 1 : -1)) & 63;
        }
    }

    @Override
    public void render(Tessellator tessellator, float partialTickTime) {
        if (Config.fallingLeaves.opacityHack.get()) GL11.glDepthMask(true);
        renderParticleQuad(tessellator, partialTickTime, currentPos, prevPos, particleScale, particleRot, particleIcon, isMirrored, particleAlpha);
    }

    public void calculateParticleColor(int textureAvgColor, int blockColor) {
        HSB texture = HSB.fromColor(textureAvgColor);
        HSB block = HSB.fromColor(blockColor);

        float weightTex = texture.saturation / (texture.saturation + block.saturation);
        float weightBlock = 1.0f - weightTex;

        HSB particle = new HSB(
            weightTex * texture.hue + weightBlock * block.hue,
            weightTex * texture.saturation + weightBlock * block.saturation,
            weightTex * texture.brightness + weightBlock * block.brightness * biomeBrightnessMultiplier
        );
        setColor(particle.asColor());
    }

    @SideOnly(Side.CLIENT)
    public static class LeafWindTracker {
        public static final LeafWindTracker INSTANCE = new LeafWindTracker();

        public static Random random = new Random();
        public static final Geometry.Double3 target = Geometry.Double3.zero();
        public static final Geometry.Double3 current = Geometry.Double3.zero();
        public static long nextChange = 0;

        static {
            MinecraftForge.EVENT_BUS.register(INSTANCE);
            FMLCommonHandler.instance().bus().register(INSTANCE);
        }

        public static void changeWind(World world) {
            INSTANCE.changeWindInstance(world);
        }

        public void changeWindInstance(World world) {
            nextChange = world.getWorldInfo().getWorldTime() + 120 + random.nextInt(80);
            double direction = PI2 * random.nextDouble();
            double speed = Math.abs(random.nextGaussian()) * Config.fallingLeaves.windStrength.get() +
                (!world.isRaining() ? 0.0 : Math.abs(random.nextGaussian()) * Config.fallingLeaves.stormStrength.get());
            target.setTo(Math.cos(direction) * speed, 0.0, Math.sin(direction) * speed);
        }

        @SubscribeEvent
        public void handleWorldTick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.START) {
                World world = Minecraft.getMinecraft().theWorld;
                if (world != null) {
                    if (world.getWorldInfo().getWorldTime() >= nextChange) changeWindInstance(world);

                    double changeRate = world.isRaining() ? 0.015 : 0.005;
                    current.add(
                        minmax(target.x - current.x, -changeRate, changeRate),
                        0.0,
                        minmax(target.z - current.z, -changeRate, changeRate)
                    );
                }
            }
        }

        @SubscribeEvent
        public void handleWorldLoad(WorldEvent.Load event) {
            if (event.world.isRemote) changeWindInstance(event.world);
        }
    }
}
