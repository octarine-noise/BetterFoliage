package mods.betterfoliage.client.render;

import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.texture.LeafParticleRegistry;
import mods.betterfoliage.client.texture.LeafRegistry;
import mods.octarinecore.Utils;
import mods.octarinecore.client.render.AbstractEntityFX;
import mods.octarinecore.client.render.PixelFormat;
import mods.octarinecore.common.Geometry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import java.util.Random;

@SideOnly(Side.CLIENT)
public class EntityFallingLeavesFX extends AbstractEntityFX {

    public static final float biomeBrightnessMultiplier = 0.5f;

    public int particleRot = rand.nextInt(64);
    public boolean rotPositive = true;
    public final boolean isMirrored = (rand.nextInt() & 1) == 1;
    public boolean wasCollided = false;

    public EntityFallingLeavesFX(World world, BlockPos pos) {
        super(world, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        particleMaxAge = MathHelper.floor(Utils.random(0.6, 1.0) * Config.INSTANCE.fallingLeaves.lifetime.get() * 20.0);
        motionY = -Config.INSTANCE.fallingLeaves.speed.get();
        particleScale = (float) (Config.INSTANCE.fallingLeaves.size.get() * 0.1);

        net.minecraft.block.state.IBlockState state = world.getBlockState(pos);
        int blockColor = Minecraft.getMinecraft().getBlockColors().colorMultiplier(state, world, pos, 0);
        LeafRegistry.LeafInfo leafInfo = LeafRegistry.INSTANCE.get(state, world, pos);
        if (leafInfo != null) {
            particleTexture = leafInfo.particleTextures().get(rand.nextInt(1024));
            calculateParticleColor(leafInfo.averageColor, blockColor);
        } else {
            particleTexture = LeafParticleRegistry.INSTANCE.get("default").get(rand.nextInt(1024));
            setColor(blockColor);
        }
    }

    @Override
    public boolean isValid() {
        return particleTexture != null;
    }

    @Override
    public void update() {
        if (rand.nextFloat() > 0.95f) rotPositive = !rotPositive;
        if (particleAge > particleMaxAge - 20) particleAlpha = 0.05f * (particleMaxAge - particleAge);

        if (onGround || wasCollided) {
            velocity.setTo(0.0, 0.0, 0.0);
            if (!wasCollided) {
                particleAge = Math.max(particleAge, particleMaxAge - 20);
                wasCollided = true;
            }
        } else {
            velocity.setTo(cos[particleRot], 0.0, sin[particleRot]).mul(Config.INSTANCE.fallingLeaves.perturb.get())
                .add(LeafWindTracker.INSTANCE.current).add(0.0, -1.0, 0.0).mul(Config.INSTANCE.fallingLeaves.speed.get());
            particleRot = (particleRot + (rotPositive ? 1 : -1)) & 63;
        }
    }

    @Override
    public void render(BufferBuilder worldRenderer, float partialTickTime) {
        if (Config.INSTANCE.fallingLeaves.opacityHack.get()) GL11.glDepthMask(true);
        renderParticleQuad(worldRenderer, partialTickTime, currentPos, prevPos, particleScale, particleRot, particleTexture, isMirrored, particleAlpha);
    }

    public void calculateParticleColor(int textureAvgColor, int blockColor) {
        PixelFormat.HSB texture = PixelFormat.HSB.fromColor(textureAvgColor);
        PixelFormat.HSB block = PixelFormat.HSB.fromColor(blockColor);

        float weightTex = texture.saturation / (texture.saturation + block.saturation);
        float weightBlock = 1.0f - weightTex;

        PixelFormat.HSB particle = new PixelFormat.HSB(
            weightTex * texture.hue + weightBlock * block.hue,
            weightTex * texture.saturation + weightBlock * block.saturation,
            weightTex * texture.brightness + weightBlock * block.brightness * biomeBrightnessMultiplier
        );
        setColor(particle.asColor());
    }

    @SideOnly(Side.CLIENT)
    public static class LeafWindTracker {
        public static final LeafWindTracker INSTANCE = new LeafWindTracker();

        public Random random = new Random();
        public final Geometry.Double3 target = Geometry.Double3.zero();
        public final Geometry.Double3 current = Geometry.Double3.zero();
        public long nextChange = 0;

        private LeafWindTracker() {
            MinecraftForge.EVENT_BUS.register(this);
        }

        public void changeWind(World world) {
            nextChange = world.getWorldInfo().getWorldTime() + 120 + random.nextInt(80);
            double direction = Utils.PI2 * random.nextDouble();
            double speed = Math.abs(random.nextGaussian()) * Config.INSTANCE.fallingLeaves.windStrength.get()
                + (!world.isRaining() ? 0.0 : Math.abs(random.nextGaussian()) * Config.INSTANCE.fallingLeaves.stormStrength.get());
            target.setTo(Math.cos(direction) * speed, 0.0, Math.sin(direction) * speed);
        }

        @SubscribeEvent
        public void handleWorldTick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.START && Minecraft.getMinecraft().world != null) {
                World world = Minecraft.getMinecraft().world;
                if (world.getWorldInfo().getWorldTime() >= nextChange) changeWind(world);
                double changeRate = world.isRaining() ? 0.015 : 0.005;
                current.add(
                    Utils.minmax(target.x - current.x, -changeRate, changeRate),
                    0.0,
                    Utils.minmax(target.z - current.z, -changeRate, changeRate)
                );
            }
        }

        @SubscribeEvent
        public void handleWorldLoad(WorldEvent.Load event) {
            if (event.getWorld().isRemote) changeWind(event.getWorld());
        }
    }
}
