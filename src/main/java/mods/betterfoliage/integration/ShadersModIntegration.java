package mods.betterfoliage.integration;

import com.mojang.blaze3d.vertex.IVertexBuilder;
import mods.betterfoliage.BetterFoliage;
import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.CommonRefs;
import mods.betterfoliage.render.pipeline.RenderCtxBase;
import mods.betterfoliage.render.pipeline.RenderCtxVanilla;
import mods.betterfoliage.util.Reflection;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraftforge.client.model.pipeline.LightUtil;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Logger;

public final class ShadersModIntegration {

    private static final Logger LOGGER = BetterFoliageMod.logger(ShadersModIntegration.class);

    public static final boolean isEffectsAvailable = Reflection.allAvailable(
            CommonRefs.SVertexBuilder.INSTANCE.pushState,
            CommonRefs.SVertexBuilder.INSTANCE.popState,
            CommonRefs.BlockAliases.INSTANCE.getAliasBlockId
    );
    public static final boolean isDiffuseAvailable = Reflection.allAvailable(
            CommonRefs.Shaders.INSTANCE.shaderPackLoaded,
            CommonRefs.Shaders.INSTANCE.blockLightLevel05,
            CommonRefs.Shaders.INSTANCE.blockLightLevel06,
            CommonRefs.Shaders.INSTANCE.blockLightLevel08
    );

    /** Oculus block ID hook of the active Sodium-based chunk renderer, null if Oculus is not available */
    public static ChunkBufferRenderAs oculusRenderAs = null;

    public interface ChunkBufferRenderAs {
        void renderAs(IVertexBuilder buffer, BlockState renderAsState, BlockState actualState, Runnable func);
    }

    public static final BlockState defaultLeaves = Blocks.OAK_LEAVES.defaultBlockState();
    public static final BlockState defaultGrass = Blocks.GRASS.defaultBlockState();

    public static float[] diffuseShades = computeDiffuseShades(LightUtil::diffuseLight);

    static {
        LOGGER.log(Level.INFO, "ShadersMod diffuse shading integration is " + (isDiffuseAvailable ? "enabled" : "disabled"));
        LOGGER.log(Level.INFO, "ShadersMod vertex shader integration is " + (isEffectsAvailable ? "enabled" : "disabled"));

        if (isDiffuseAvailable) {
            BetterFoliage.modelManager.onInvalidate(() -> {
                if (Boolean.TRUE.equals(CommonRefs.Shaders.INSTANCE.shaderPackLoaded.getStatic())) {
                    diffuseShades = computeDiffuseShades(face -> {
                        switch (face) {
                            case DOWN:
                                return CommonRefs.Shaders.INSTANCE.blockLightLevel05.getStatic();
                            case WEST:
                            case EAST:
                                return CommonRefs.Shaders.INSTANCE.blockLightLevel06.getStatic();
                            case NORTH:
                            case SOUTH:
                                return CommonRefs.Shaders.INSTANCE.blockLightLevel08.getStatic();
                            default:
                                return LightUtil.diffuseLight(face);
                        }
                    });
                } else {
                    diffuseShades = computeDiffuseShades(LightUtil::diffuseLight);
                }
            });
        }
    }

    private ShadersModIntegration() {}

    private static float[] computeDiffuseShades(java.util.function.Function<Direction, Float> func) {
        Direction[] faces = Direction.values();
        float[] result = new float[faces.length];
        for (int idx = 0; idx < faces.length; idx++) {
            result[idx] = func.apply(faces[idx]);
        }
        return result;
    }

    public static BlockState getBlockStateOverride(BlockState state, IBlockDisplayReader world, BlockPos pos) {
        if (BetterFoliage.blockTypes.leaf.contains(state)) {
            return defaultLeaves;
        }
        return state;
    }

    public static void renderAs(
            BufferBuilder buffer,
            BlockState state,
            BlockRenderType renderType,
            boolean enabled,
            Runnable func
    ) {
        if (isEffectsAvailable && enabled) {
            Integer aliasBlockId = (Integer) CommonRefs.BlockAliases.INSTANCE.getAliasBlockId.invokeStatic(state);
            Object sVertexBuilder = CommonRefs.BufferBuilder_sVertexBuilder.get(buffer);
            CommonRefs.SVertexBuilder.INSTANCE.pushState.invoke(sVertexBuilder, aliasBlockId != null ? aliasBlockId.longValue() : 0L);
            func.run();
            CommonRefs.SVertexBuilder.INSTANCE.popState.invoke(sVertexBuilder);
        } else {
            func.run();
        }
    }

    public static void renderAs(BufferBuilder buffer, BlockState state, BlockRenderType renderType, Runnable func) {
        renderAs(buffer, state, renderType, true, func);
    }

    public static void grass(RenderCtxBase ctx, boolean enabled, Runnable func) {
        renderAs(ctx, defaultGrass, enabled, func);
    }

    public static void grass(RenderCtxBase ctx, Runnable func) {
        grass(ctx, true, func);
    }

    public static void leaves(RenderCtxBase ctx, boolean enabled, Runnable func) {
        renderAs(ctx, defaultLeaves, enabled, func);
    }

    public static void fluid(RenderCtxBase ctx, BlockState fluidBlock, Runnable func) {
        renderAs(ctx, fluidBlock, true, func);
    }

    private static void renderAs(RenderCtxBase ctx, BlockState state, boolean enabled, Runnable func) {
        Object buffer = ctx instanceof RenderCtxVanilla ? ((RenderCtxVanilla) ctx).buffer : null;
        if (buffer instanceof BufferBuilder) {
            renderAs((BufferBuilder) buffer, state, BlockRenderType.MODEL, enabled, func);
        } else if (oculusRenderAs != null && enabled && buffer != null) {
            oculusRenderAs.renderAs((IVertexBuilder) buffer, state, ctx.getState(), func);
        } else {
            func.run();
        }
    }

    public static void leaves(RenderCtxBase ctx, Runnable func) {
        leaves(ctx, true, func);
    }
}