package mods.betterfoliage.client.integration;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.loader.Refs;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.init.Blocks;
import org.apache.logging.log4j.Level;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import static mods.octarinecore.metaprog.Reflection.allAvailable;

/**
 * Integration for ShadersMod.
 */
@SideOnly(Side.CLIENT)
public class ShadersModIntegration {

    public static final ShadersModIntegration INSTANCE = new ShadersModIntegration();

    public static boolean isPresent = false;
    public static final int tallGrassEntityData = entityDataFor(Blocks.tallgrass);
    public static final int leavesEntityData = entityDataFor(Blocks.leaves);

    private static boolean angelicaResolved = false;
    private static boolean angelicaPresent = false;
    private static Method setShaderMaterialOverride;
    private static Method resetShaderMaterialOverride;
    private static Object blockRenderingSettings;
    private static Method shouldUseSeparateAo;
    private static Method activeTessellator;
    private static Field tessellatorBrightness;
    private static Field tessellatorColor;
    private static Field tessellatorHasColor;
    private static Field tessellatorHasBrightness;

    public static int entityDataFor(Block block) {
        return (Block.blockRegistry.getIDForObject(block) & 65535) |
            ((block.getRenderType() & 65535) << 16);
    }

    /**
     * Called from transformed ShadersMod code.
     * @see mods.betterfoliage.loader.BetterFoliageTransformer
     */
    public static int getBlockIdOverride(int original, Block block) {
        if (Config.blocks.leaves.matchesID(original & 65535)) return leavesEntityData;
        if (Config.blocks.crops.matchesID(original & 65535)) return tallGrassEntityData;
        return original;
    }

    static {
        if (allAvailable(Refs.INSTANCE.pushEntity_I, Refs.INSTANCE.popEntity)) {
            Client.log(Level.INFO, "ShadersMod integration enabled");
            isPresent = true;
        }
    }

    /** Quads rendered inside this block will use the given block entity data in shader programs. */
    public static void renderAs(int blockEntityData, boolean enabled, Runnable func) {
        if (isPresent && enabled) Refs.INSTANCE.pushEntity_I.invokeStatic(blockEntityData);
        func.run();
        if (isPresent && enabled) Refs.INSTANCE.popEntity.invokeStatic();
    }

    /** Quads rendered inside this block will use the given block entity data in shader programs. */
    public static void renderAs(Block block, boolean enabled, Runnable func) {
        renderAs(block, metaFor(block), enabled, func);
    }

    public static void renderAs(Block block, Runnable func) {
        renderAs(block, true, func);
    }

    /** Quads rendered inside this block will behave as tallgrass blocks in shader programs. */
    public static void grass(boolean enabled, Runnable func) {
        if (isPresent) {
            renderAs(tallGrassEntityData, enabled, func);
            return;
        }
        renderAs(Blocks.tallgrass, 1, enabled, func);
    }

    public static void grass(Runnable func) {
        grass(true, func);
    }

    /** Quads rendered inside this block will behave as leaf blocks in shader programs. */
    public static void leaves(boolean enabled, Runnable func) {
        if (isPresent) {
            renderAs(leavesEntityData, enabled, func);
            return;
        }
        AbstractBlockRenderingHandler.BlockContext ctx = AbstractBlockRenderingHandler.blockContext();
        if (ctx.world != null && Config.blocks.leaves.matchesID(ctx.block())) {
            renderAs(ctx.block(), ctx.meta(), enabled, func);
        } else {
            renderAs(Blocks.leaves, 0, enabled, func);
        }
    }

    public static void leaves(Runnable func) {
        leaves(true, func);
    }

    /**
     * Complementary and similar packs ask Angelica for separate AO. Angelica then
     * skips vanilla AO on the capture renderer, so the AO fields Better Foliage
     * reads stay at zero and the models come out black.
     */
    public static boolean shaderSeparateAo() {
        resolveAngelica();
        if (!angelicaPresent || shouldUseSeparateAo == null) return false;
        try {
            return Boolean.TRUE.equals(shouldUseSeparateAo.invoke(blockRenderingSettings));
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Reads the face color and brightness Angelica's shader path just wrote to the
     * active tessellator. Returns false if that state is unavailable.
     */
    public static boolean readShaderFaceShading(int[] brightness, float[] rgb) {
        resolveAngelica();
        Tessellator tessellator = activeTessellator();
        if (tessellator == null || tessellatorBrightness == null || tessellatorColor == null) return false;
        try {
            boolean hasBrightness = tessellatorHasBrightness == null || tessellatorHasBrightness.getBoolean(tessellator);
            boolean hasColor = tessellatorHasColor == null || tessellatorHasColor.getBoolean(tessellator);
            if (!hasBrightness || !hasColor) return false;
            brightness[0] = tessellatorBrightness.getInt(tessellator);
            int packed = tessellatorColor.getInt(tessellator);
            rgb[0] = (packed & 255) / 255.0f;
            rgb[1] = ((packed >> 8) & 255) / 255.0f;
            rgb[2] = ((packed >> 16) & 255) / 255.0f;
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void renderAs(Block block, int meta, boolean enabled, Runnable func) {
        if (isPresent) {
            renderAs(entityDataFor(block), enabled, func);
            return;
        }
        boolean overridden = enabled && beginAngelicaOverride(block, meta);
        try {
            func.run();
        } finally {
            if (overridden) endAngelicaOverride();
        }
    }

    private static int metaFor(Block block) {
        AbstractBlockRenderingHandler.BlockContext ctx = AbstractBlockRenderingHandler.blockContext();
        if (ctx.world != null && ctx.block() == block) return ctx.meta();
        return 0;
    }

    private static boolean beginAngelicaOverride(Block block, int meta) {
        resolveAngelica();
        if (!angelicaPresent || setShaderMaterialOverride == null) return false;
        try {
            setShaderMaterialOverride.invoke(null, block, meta);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void endAngelicaOverride() {
        try {
            resetShaderMaterialOverride.invoke(null);
        } catch (Throwable ignored) {
        }
    }

    private static Tessellator activeTessellator() {
        if (activeTessellator != null) {
            try {
                Object tessellator = activeTessellator.invoke(null);
                if (tessellator instanceof Tessellator) return (Tessellator) tessellator;
            } catch (Throwable ignored) {
            }
        }
        return Tessellator.instance;
    }

    private static synchronized void resolveAngelica() {
        if (angelicaResolved) return;
        angelicaResolved = true;
        try {
            Class<?> iris = Class.forName("net.coderbot.iris.Iris");
            setShaderMaterialOverride = iris.getMethod("setShaderMaterialOverride", Block.class, int.class);
            resetShaderMaterialOverride = iris.getMethod("resetShaderMaterialOverride");
            Class<?> settings = Class.forName("net.coderbot.iris.block_rendering.BlockRenderingSettings");
            blockRenderingSettings = settings.getField("INSTANCE").get(null);
            shouldUseSeparateAo = settings.getMethod("shouldUseSeparateAo");
            try {
                Class<?> manager = Class.forName("com.gtnewhorizon.gtnhlib.client.renderer.TessellatorManager");
                activeTessellator = manager.getMethod("get");
            } catch (Throwable ignored) {
                activeTessellator = null;
            }
            tessellatorBrightness = tessellatorField("brightness", "field_78401_l", "j");
            tessellatorColor = tessellatorField("color", "field_78402_m", "k");
            tessellatorHasColor = tessellatorField("hasColor", "field_78399_n", "l");
            tessellatorHasBrightness = tessellatorField("hasBrightness", "field_78414_p", "n");
            angelicaPresent = true;
            Client.log(Level.INFO, "Angelica shader integration enabled");
        } catch (Throwable ignored) {
            angelicaPresent = false;
        }
    }

    private static Field tessellatorField(String mcp, String srg, String notch) throws NoSuchFieldException {
        Field field;
        try {
            field = Tessellator.class.getDeclaredField(mcp);
        } catch (NoSuchFieldException missingMcp) {
            try {
                field = Tessellator.class.getDeclaredField(srg);
            } catch (NoSuchFieldException missingSrg) {
                field = Tessellator.class.getDeclaredField(notch);
            }
        }
        field.setAccessible(true);
        return field;
    }
}
