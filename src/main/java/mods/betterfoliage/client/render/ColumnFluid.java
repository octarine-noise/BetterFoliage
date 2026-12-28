package mods.betterfoliage.client.render;

import mods.betterfoliage.client.integration.ShadersModIntegration;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.ModelRenderer;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fluids.BlockFluidBase;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.IFluidBlock;

/**
 * Keeps the liquid around a rounded column up to its edges. The corners cut away from the block would otherwise show
 * a hole in the liquid surface, so the surface of the neighboring liquid is continued into them.
 */
public final class ColumnFluid {
    private ColumnFluid() {}

    private static final class Surface {
        final IBlockState state;
        final Block block;
        final float height;
        final BlockPos pos;

        Surface(IBlockState state, float height, BlockPos pos) {
            this.state = state;
            this.block = state.getBlock();
            this.height = height;
            this.pos = pos;
        }

        boolean isIn(BlockRenderLayer layer) {
            return block.canRenderInLayer(state, layer);
        }
    }

    /** Draw the liquid surface across the cut-away corners of the rounded column. */
    public static boolean render(final AbstractBlockRenderingHandler.BlockContext ctx, final BufferBuilder renderer, final BlockRenderLayer layer) {
        IBlockAccess world = ctx.world;
        if (isLiquid(world, ctx.pos) || isLiquid(world, ctx.pos.up())) return false;

        Surface north = surface(world, ctx.pos.north());
        Surface south = surface(world, ctx.pos.south());
        Surface west = surface(world, ctx.pos.west());
        Surface east = surface(world, ctx.pos.east());
        if (north == null && south == null && west == null && east == null) return false;

        boolean drew = false;
        final Surface[] corners = {
            join(west, north), join(west, south), join(east, north), join(east, south)
        };
        for (int i = 0; i < corners.length; i++) {
            final Surface corner = corners[i];
            if (corner == null || !corner.isIn(layer)) continue;
            final float x0 = i < 2 ? 0.0f : 0.5f;
            final float z0 = i % 2 == 0 ? 0.0f : 0.5f;
            ShadersModIntegration.renderAs(corner.state, EnumBlockRenderType.LIQUID, renderer, new Runnable() {
                @Override
                public void run() {
                    quarter(ctx, renderer, corner, x0, z0);
                }
            });
            drew = true;
        }
        return drew;
    }

    private static Surface surface(IBlockAccess world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (!isLiquid(state)) return null;
        if (sameLiquid(state, world.getBlockState(pos.up()))) return null;
        return new Surface(state, liquidHeight(world, state, pos), pos);
    }

    private static Surface join(Surface first, Surface second) {
        if (first == null) return second;
        if (second == null) return first;
        return sameLiquid(first.state, second.state) && second.height > first.height ? second : first;
    }

    public static boolean isLiquid(IBlockAccess world, BlockPos pos) {
        return isLiquid(world.getBlockState(pos));
    }

    public static boolean isLiquid(IBlockState state) {
        if (state == null) return false;
        Block block = state.getBlock();
        if (block == null || block == Blocks.AIR) return false;
        Material material = state.getMaterial();
        return (material != null && material.isLiquid()) || block instanceof IFluidBlock;
    }

    private static boolean sameLiquid(IBlockState first, IBlockState second) {
        if (!isLiquid(first) || !isLiquid(second)) return false;
        Block firstBlock = first.getBlock();
        Block secondBlock = second.getBlock();
        if (firstBlock instanceof IFluidBlock && secondBlock instanceof IFluidBlock) {
            Fluid firstFluid = ((IFluidBlock) firstBlock).getFluid();
            Fluid secondFluid = ((IFluidBlock) secondBlock).getFluid();
            return firstFluid != null && firstFluid == secondFluid;
        }
        return first.getMaterial() == second.getMaterial();
    }

    private static float liquidHeight(IBlockAccess world, IBlockState state, BlockPos pos) {
        if (sameLiquid(state, world.getBlockState(pos.up()))) return 1.0f;
        Block block = state.getBlock();
        if (block instanceof BlockFluidBase) {
            return ((BlockFluidBase) block).getFluidHeightForRender(world, pos, world.getBlockState(pos.up()));
        }
        if (block instanceof IFluidBlock && world instanceof net.minecraft.world.World) {
            float filled = ((IFluidBlock) block).getFilledPercentage((net.minecraft.world.World) world, pos);
            return filled < 0.0f ? 1.0f + filled : filled;
        }
        if (block instanceof BlockLiquid) {
            int level = state.getValue(BlockLiquid.LEVEL);
            return 1.0f - BlockLiquid.getLiquidHeightPercent(level);
        }
        return 0.875f;
    }

    /** Continue the neighboring liquid's still surface across one cut-away corner. */
    private static void quarter(AbstractBlockRenderingHandler.BlockContext ctx, BufferBuilder renderer, Surface corner, float x0, float z0) {
        TextureAtlasSprite icon = stillIcon(corner);
        if (icon == null) return;

        int color = Minecraft.getMinecraft().getBlockColors().colorMultiplier(corner.state, ctx.world, corner.pos, 0);
        int light = corner.state.getPackedLightmapCoords(ctx.world, corner.pos);
        float red = (color >> 16 & 255) / 255.0f;
        float green = (color >> 8 & 255) / 255.0f;
        float blue = (color & 255) / 255.0f;
        float y = ctx.pos.getY() + corner.height - 0.001f;
        float u0 = icon.getInterpolatedU(x0 * 16.0f);
        float u1 = icon.getInterpolatedU((x0 + 0.5f) * 16.0f);
        float v0 = icon.getInterpolatedV(z0 * 16.0f);
        float v1 = icon.getInterpolatedV((z0 + 0.5f) * 16.0f);
        int sky = light >> 16 & 65535;
        int block = light & 65535;
        float x = ctx.pos.getX();
        float z = ctx.pos.getZ();

        ModelRenderer.ensureSpaceForQuads(renderer, 3);
        renderer.pos(x + x0, y, z + z0).color(red, green, blue, 1.0f).tex(u0, v0).lightmap(sky, block).endVertex();
        renderer.pos(x + x0, y, z + z0 + 0.5f).color(red, green, blue, 1.0f).tex(u0, v1).lightmap(sky, block).endVertex();
        renderer.pos(x + x0 + 0.5f, y, z + z0 + 0.5f).color(red, green, blue, 1.0f).tex(u1, v1).lightmap(sky, block).endVertex();
        renderer.pos(x + x0 + 0.5f, y, z + z0).color(red, green, blue, 1.0f).tex(u1, v0).lightmap(sky, block).endVertex();
        renderer.pos(x + x0, y, z + z0).color(red, green, blue, 1.0f).tex(u0, v0).lightmap(sky, block).endVertex();
        renderer.pos(x + x0 + 0.5f, y, z + z0).color(red, green, blue, 1.0f).tex(u1, v0).lightmap(sky, block).endVertex();
        renderer.pos(x + x0 + 0.5f, y, z + z0 + 0.5f).color(red, green, blue, 1.0f).tex(u1, v1).lightmap(sky, block).endVertex();
        renderer.pos(x + x0, y, z + z0 + 0.5f).color(red, green, blue, 1.0f).tex(u0, v1).lightmap(sky, block).endVertex();
    }

    private static TextureAtlasSprite stillIcon(Surface corner) {
        TextureMap atlas = Minecraft.getMinecraft().getTextureMapBlocks();
        if (corner.block instanceof IFluidBlock) {
            Fluid fluid = ((IFluidBlock) corner.block).getFluid();
            if (fluid != null && fluid.getStill() != null) {
                TextureAtlasSprite sprite = atlas.getAtlasSprite(fluid.getStill().toString());
                if (sprite != null) return sprite;
            }
        }
        if (corner.state.getMaterial() == Material.LAVA) {
            return atlas.getAtlasSprite("minecraft:blocks/lava_still");
        }
        if (corner.state.getMaterial() == Material.WATER) {
            return atlas.getAtlasSprite("minecraft:blocks/water_still");
        }
        return atlas.getAtlasSprite("minecraft:blocks/water_still");
    }
}
