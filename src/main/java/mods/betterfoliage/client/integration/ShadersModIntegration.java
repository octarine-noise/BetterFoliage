package mods.betterfoliage.client.integration;

import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.loader.Refs;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.metaprog.Reflection;
import net.minecraft.block.Block;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Level;

@SideOnly(Side.CLIENT)
public final class ShadersModIntegration {

    public static final ShadersModIntegration INSTANCE = new ShadersModIntegration();

    public static final long grassDefaultBlockId = blockIdFor(Blocks.TALLGRASS.getDefaultState().withProperty(BlockTallGrass.TYPE, BlockTallGrass.EnumType.GRASS));
    public static final long leavesDefaultBlockId = blockIdFor(Blocks.LEAVES.getDefaultState());

    public static long blockIdFor(IBlockState blockState) {
        return Block.REGISTRY.getIDForObject(blockState.getBlock()) & 65535;
    }

    private ShadersModIntegration() {
        Client.log(Level.INFO, "ShadersMod integration is " + (isAvailable() ? "enabled" : "disabled"));
    }

    public static boolean isAvailable() {
        return Reflection.allAvailable(Refs.sVertexBuilder, Refs.pushEntity_state, Refs.pushEntity_num, Refs.popEntity);
    }

    public static void logEntityData(String name, IBlockState blockState) {
        long blockId = Block.REGISTRY.getIDForObject(blockState.getBlock()) & 65535;
        long meta = blockState.getRenderType().ordinal() & 65535;
        long renderType = blockState.getRenderType().ordinal() & 65535;
        Client.log(Level.INFO, "ShadersMod integration for " + name);
        Client.log(Level.INFO, "     blockState=" + blockState);
        Client.log(Level.INFO, "     blockId=" + blockId + ", meta=" + meta + ", type=" + renderType);
    }

    public static long getBlockIdOverride(long original, IBlockState blockState) {
        try {
            if (blockState == null || blockState.getBlock() == null) return original;
            if (Config.INSTANCE.blocks.leavesClasses.matchesClass(blockState.getBlock())) {
                return overrideOrOriginal(original, Config.INSTANCE.shaders.leavesId.get(), leavesDefaultBlockId);
            }
            if (Config.INSTANCE.blocks.crops.matchesClass(blockState.getBlock())) {
                return overrideOrOriginal(original, Config.INSTANCE.shaders.grassId.get(), grassDefaultBlockId);
            }
        } catch (Throwable ignored) {
        }
        return original;
    }

    private static long overrideOrOriginal(long original, long configured, long vanillaDefault) {
        return configured != vanillaDefault ? configured : original;
    }

    private static boolean shadersActive() {
        return isAvailable() || OculusLegacyIntegration.isAvailable();
    }

    public static void renderAs(long blockId, EnumBlockRenderType renderType, BufferBuilder renderer, boolean enabled, Runnable func) {
        if (!enabled || !shadersActive()) {
            func.run();
            return;
        }
        IBlockState shaderState = blockId == grassDefaultBlockId
            ? Blocks.TALLGRASS.getDefaultState().withProperty(BlockTallGrass.TYPE, BlockTallGrass.EnumType.GRASS)
            : Blocks.LEAVES.getDefaultState();
        boolean pushed = pushNumeric(renderer, blockId) || OculusLegacyIntegration.push(renderer, shaderState);
        try {
            func.run();
        } finally {
            if (pushed) pop(renderer);
        }
    }

    public static void renderAs(IBlockState state, EnumBlockRenderType renderType, BufferBuilder renderer, Runnable func) {
        renderAs(state, renderer, true, func);
    }

    public static void renderAs(IBlockState state, BufferBuilder renderer, boolean enabled, Runnable func) {
        if (!enabled || !shadersActive()) {
            func.run();
            return;
        }
        boolean pushed = pushState(renderer, state);
        try {
            func.run();
        } finally {
            if (pushed) pop(renderer);
        }
    }

    public static void grass(BufferBuilder renderer, boolean enabled, Runnable func) {
        long configured = Config.INSTANCE.shaders.grassId.get();
        if (configured != grassDefaultBlockId) {
            if (OculusLegacyIntegration.isAvailable() && !isAvailable()) {
                IBlockState tallGrass = Blocks.TALLGRASS.getDefaultState().withProperty(BlockTallGrass.TYPE, BlockTallGrass.EnumType.GRASS);
                renderAs(tallGrass, renderer, enabled, func);
            } else {
                renderAs(configured, EnumBlockRenderType.MODEL, renderer, enabled, func);
            }
            return;
        }
        IBlockState tallGrass = Blocks.TALLGRASS.getDefaultState().withProperty(BlockTallGrass.TYPE, BlockTallGrass.EnumType.GRASS);
        renderAs(tallGrass, renderer, enabled, func);
    }

    public static void grass(BufferBuilder renderer, Runnable func) {
        grass(renderer, true, func);
    }

    public static void leaves(BufferBuilder renderer, Runnable func) {
        long configured = Config.INSTANCE.shaders.leavesId.get();
        if (configured != leavesDefaultBlockId) {
            if (OculusLegacyIntegration.isAvailable() && !isAvailable()) {
                IBlockState state = AbstractBlockRenderingHandler.blockContext().blockState(mods.octarinecore.common.Geometry.Int3.zero);
                if (state == null || state.getBlock() == null) state = Blocks.LEAVES.getDefaultState();
                renderAs(state, renderer, true, func);
            } else {
                renderAs(configured, EnumBlockRenderType.MODEL, renderer, true, func);
            }
            return;
        }
        IBlockState state = AbstractBlockRenderingHandler.blockContext().blockState(mods.octarinecore.common.Geometry.Int3.zero);
        if (state == null || state.getBlock() == null) state = Blocks.LEAVES.getDefaultState();
        renderAs(state, renderer, true, func);
    }

    private static boolean pushState(BufferBuilder renderer, IBlockState state) {
        if (renderer == null || state == null) return false;
        AbstractBlockRenderingHandler.BlockContext ctx = AbstractBlockRenderingHandler.blockContext();
        IBlockAccess world = ctx.world;
        BlockPos pos = ctx.pos;
        if (world != null && pos != null && Refs.pushEntity_state.getElement() != null) {
            Refs.pushEntity_state.invokeStatic(state, pos, world, renderer);
            return true;
        }
        if (OculusLegacyIntegration.push(renderer, state)) return true;
        return pushNumeric(renderer, blockIdFor(state));
    }

    private static boolean pushNumeric(BufferBuilder renderer, long blockId) {
        Object vertexBuilder = findVertexBuilder(renderer);
        if (vertexBuilder == null) return false;
        if (Refs.pushEntity_num.getElement() != null) {
            Refs.pushEntity_num.invoke(vertexBuilder, blockId);
            return Refs.pushEntity_num.getElement() != null;
        }
        try {
            vertexBuilder.getClass().getMethod("pushEntity", long.class).invoke(vertexBuilder, blockId);
            return true;
        } catch (Throwable ignored) {
        }
        try {
            vertexBuilder.getClass().getMethod("pushEntity", int.class).invoke(vertexBuilder, (int) blockId);
            return true;
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static void pop(BufferBuilder renderer) {
        if (OculusLegacyIntegration.isAvailable() && !isAvailable()) {
            OculusLegacyIntegration.pop(renderer);
            return;
        }
        if (Refs.popEntity_buf.getElement() != null) {
            Refs.popEntity_buf.invokeStatic(renderer);
            return;
        }
        Object vertexBuilder = findVertexBuilder(renderer);
        if (vertexBuilder == null) return;
        if (Refs.popEntity.getElement() != null) {
            Refs.popEntity.invoke(vertexBuilder);
            return;
        }
        try {
            vertexBuilder.getClass().getMethod("popEntity").invoke(vertexBuilder);
        } catch (Throwable ignored) {
        }
    }

    private static Object findVertexBuilder(BufferBuilder renderer) {
        if (renderer == null) return null;
        Object builder = Refs.sVertexBuilder.get(renderer);
        if (builder != null) return builder;
        try {
            for (java.lang.reflect.Field field : renderer.getClass().getDeclaredFields()) {
                if (Refs.SVertexBuilder.getElement() != null && Refs.SVertexBuilder.getElement().isAssignableFrom(field.getType())) {
                    field.setAccessible(true);
                    return field.get(renderer);
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }
}
