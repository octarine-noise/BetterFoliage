package mods.betterfoliage.client.integration;

import mods.betterfoliage.client.Client;
import mods.betterfoliage.loader.Refs;
import mods.octarinecore.Utils;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.common.Geometry;
import mods.octarinecore.metaprog.Reflection;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Level;

import java.util.concurrent.Callable;

@SideOnly(Side.CLIENT)
public final class OptifineCustomColors {

    public static final OptifineCustomColors INSTANCE = new OptifineCustomColors();

    public static boolean isColorAvailable() {
        return Reflection.allAvailable(Refs.CustomColors, Refs.getColorMultiplier);
    }

    public static final Utils.ThreadLocalDelegate<OptifineRenderEnv> renderEnv =
        new Utils.ThreadLocalDelegate<OptifineRenderEnv>(new Callable<OptifineRenderEnv>() {
            @Override
            public OptifineRenderEnv call() {
                return new OptifineRenderEnv();
            }
        });

    private static BakedQuad fakeQuad;

    private OptifineCustomColors() {
        Client.log(Level.INFO, "Optifine custom color support is " + (isColorAvailable() ? "enabled" : "disabled"));
    }

    private static BakedQuad fakeQuad() {
        if (fakeQuad == null) {
            try {
                fakeQuad = new BakedQuad(dummyBlockQuadData(), 0, EnumFacing.UP, null, true, DefaultVertexFormats.BLOCK);
            } catch (Throwable ignored) {
                fakeQuad = null;
            }
        }
        return fakeQuad;
    }

    /** Some renderers read vertex positions in the BakedQuad constructor, so the dummy quad needs a full BLOCK buffer. */
    private static int[] dummyBlockQuadData() {
        int[] data = new int[28];
        float[][] corners = new float[][] {
            { 0.0f, 1.0f, 0.0f },
            { 0.0f, 1.0f, 1.0f },
            { 1.0f, 1.0f, 1.0f },
            { 1.0f, 1.0f, 0.0f }
        };
        for (int i = 0; i < 4; i++) {
            int offset = i * 7;
            data[offset] = Float.floatToRawIntBits(corners[i][0]);
            data[offset + 1] = Float.floatToRawIntBits(corners[i][1]);
            data[offset + 2] = Float.floatToRawIntBits(corners[i][2]);
            data[offset + 3] = 0xFFFFFFFF;
            data[offset + 4] = Float.floatToRawIntBits(corners[i][0]);
            data[offset + 5] = Float.floatToRawIntBits(corners[i][2]);
        }
        return data;
    }

    public static int getBlockColor(AbstractBlockRenderingHandler.BlockContext ctx) {
        return getBlockColor(ctx, ctx.blockState(Geometry.Int3.zero), ctx.pos);
    }

    public static int getBlockColor(AbstractBlockRenderingHandler.BlockContext ctx, IBlockState state, BlockPos pos) {
        Integer ofColor = null;
        try {
            Boolean customColors = Reflection.reflectField(Minecraft.getMinecraft().gameSettings, "ofCustomColors");
            OptifineRenderEnv env = renderEnv.get();
            BakedQuad quad = isColorAvailable() ? fakeQuad() : null;
            if (quad != null && Boolean.TRUE.equals(customColors) && env.wrapped != null && state != null && pos != null) {
                env.reset(state, pos);
                Object result = Refs.getColorMultiplier.invokeStatic(
                    quad, state, ctx.world, pos, env.wrapped
                );
                if (result instanceof Integer) ofColor = (Integer) result;
            }
        } catch (Throwable ignored) {
        }
        if (ofColor != null && ofColor != -1) return ofColor;
        if (state != null && pos != null && ctx.world != null) {
            return Minecraft.getMinecraft().getBlockColors().colorMultiplier(state, ctx.world, pos, 0);
        }
        return ctx.blockData(Geometry.Int3.zero).color;
    }

    public static class OptifineRenderEnv {
        public final Object wrapped;

        public OptifineRenderEnv() {
            wrapped = createRenderEnv();
        }

        private static Object createRenderEnv() {
            Class<?> renderEnvClass = Refs.RenderEnv.getElement();
            if (renderEnvClass == null) return null;
            Class<?> stateClass = Refs.IBlockState.getElement();
            Class<?> posClass = Refs.BlockPos.getElement();
            Object[][] attempts = new Object[][] {
                new Object[] { new Class<?>[] { stateClass, posClass }, new Object[] { null, null } },
                new Object[] { new Class<?>[] { posClass, stateClass }, new Object[] { null, null } },
                new Object[] { new Class<?>[] { stateClass }, new Object[] { null } },
                new Object[] { new Class<?>[] {}, new Object[] {} }
            };
            for (Object[] attempt : attempts) {
                try {
                    Class<?>[] params = (Class<?>[]) attempt[0];
                    boolean missingType = false;
                    for (Class<?> param : params) {
                        if (param == null) missingType = true;
                    }
                    if (missingType) continue;
                    java.lang.reflect.Constructor<?> ctor = renderEnvClass.getDeclaredConstructor(params);
                    ctor.setAccessible(true);
                    return ctor.newInstance((Object[]) attempt[1]);
                } catch (Throwable ignored) {
                }
            }
            return null;
        }

        public void reset(IBlockState state, BlockPos pos) {
            if (wrapped == null) return;
            Refs.RenderEnv_reset.invoke(wrapped, state, pos);
        }
    }
}
