package mods.betterfoliage.client.render;

import mods.betterfoliage.client.integration.ShadersModIntegration;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.IFluidBlock;

/**
 * Keeps the liquid around a rounded column up to its edges. The corners cut away from the block would otherwise show
 * a hole in the liquid surface, so the surface of the neighboring liquid is continued into them.
 */
public final class ColumnFluid {
    private ColumnFluid() {}

    private static final class Surface {
        final Block block;
        final float height;
        final int x;
        final int y;
        final int z;

        Surface(Block block, float height, int x, int y, int z) {
            this.block = block;
            this.height = height;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        boolean isIn(int pass) {
            return block.canRenderInPass(pass);
        }
    }

    /** Draw the liquid surface across the cut-away corners of the rounded column. */
    public static void render(AbstractBlockRenderingHandler.BlockContext ctx, int pass) {
        IBlockAccess world = ctx.world;
        if (isLiquid(world, ctx.x, ctx.y, ctx.z) || isLiquid(world, ctx.x, ctx.y + 1, ctx.z)) return;

        Surface north = surface(world, ctx.x, ctx.y, ctx.z - 1);
        Surface south = surface(world, ctx.x, ctx.y, ctx.z + 1);
        Surface west = surface(world, ctx.x - 1, ctx.y, ctx.z);
        Surface east = surface(world, ctx.x + 1, ctx.y, ctx.z);
        if (north == null && south == null && west == null && east == null) return;

        Surface[] corners = {
            join(west, north), join(west, south), join(east, north), join(east, south)
        };
        for (int i = 0; i < corners.length; i++) {
            final Surface corner = corners[i];
            if (corner == null || !corner.isIn(pass)) continue;
            final float x0 = i < 2 ? 0.0f : 0.5f;
            final float z0 = i % 2 == 0 ? 0.0f : 0.5f;
            ShadersModIntegration.renderAs(corner.block, () -> quarter(ctx, corner, x0, z0));
        }
    }

    private static Surface surface(IBlockAccess world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        if (!isLiquid(block)) return null;
        if (sameLiquid(block, world.getBlock(x, y + 1, z))) return null;
        return new Surface(block, liquidHeight(world, block, x, y, z), x, y, z);
    }

    private static Surface join(Surface first, Surface second) {
        if (first == null) return second;
        if (second == null) return first;
        return sameLiquid(first.block, second.block) && second.height > first.height ? second : first;
    }

    private static boolean isLiquid(IBlockAccess world, int x, int y, int z) {
        return isLiquid(world.getBlock(x, y, z));
    }

    private static boolean isLiquid(Block block) {
        if (block == null) return false;
        Material material = block.getMaterial();
        return material.isLiquid() || block instanceof IFluidBlock;
    }

    private static boolean sameLiquid(Block first, Block second) {
        if (!isLiquid(first) || !isLiquid(second)) return false;
        if (first instanceof IFluidBlock && second instanceof IFluidBlock) {
            Fluid firstFluid = ((IFluidBlock) first).getFluid();
            Fluid secondFluid = ((IFluidBlock) second).getFluid();
            return firstFluid != null && firstFluid == secondFluid;
        }
        return first.getMaterial() == second.getMaterial();
    }

    private static float liquidHeight(IBlockAccess world, Block block, int x, int y, int z) {
        if (sameLiquid(block, world.getBlock(x, y + 1, z))) return 1.0f;
        if (block instanceof net.minecraftforge.fluids.BlockFluidBase) {
            net.minecraftforge.fluids.BlockFluidBase fluid = (net.minecraftforge.fluids.BlockFluidBase) block;
            int meta = world.getBlockMetadata(x, y, z);
            if (meta == fluid.getMaxRenderHeightMeta()) return 0.875f;
            return fluid.getQuantaPercentage(world, x, y, z) * 0.875f;
        }
        if (block instanceof IFluidBlock && world instanceof net.minecraft.world.World) {
            float filled = ((IFluidBlock) block).getFilledPercentage((net.minecraft.world.World) world, x, y, z);
            return filled < 0.0f ? 1.0f + filled : filled;
        }
        int meta = world.getBlockMetadata(x, y, z);
        return 1.0f - net.minecraft.block.BlockLiquid.getLiquidHeightPercent(meta);
    }

    /** Continue the neighboring liquid's still surface across one cut-away corner. */
    private static void quarter(AbstractBlockRenderingHandler.BlockContext ctx, Surface corner, float x0, float z0) {
        IBlockAccess world = ctx.world;
        IIcon icon = stillIcon(world, corner);
        if (icon == null) return;

        int color = corner.block.colorMultiplier(world, corner.x, corner.y, corner.z);
        int light = corner.block.getMixedBrightnessForBlock(world, corner.x, corner.y, corner.z);
        float red = (color >> 16 & 255) / 255.0f;
        float green = (color >> 8 & 255) / 255.0f;
        float blue = (color & 255) / 255.0f;
        float y = ctx.y + corner.height - 0.001f;
        float u0 = icon.getInterpolatedU(x0 * 16.0f);
        float u1 = icon.getInterpolatedU((x0 + 0.5f) * 16.0f);
        float v0 = icon.getInterpolatedV(z0 * 16.0f);
        float v1 = icon.getInterpolatedV((z0 + 0.5f) * 16.0f);

        Tessellator tessellator = Tessellator.instance;
        tessellator.setBrightness(light);
        tessellator.setColorOpaque_F(red, green, blue);
        tessellator.addVertexWithUV(ctx.x + x0, y, ctx.z + z0, u0, v0);
        tessellator.addVertexWithUV(ctx.x + x0, y, ctx.z + z0 + 0.5f, u0, v1);
        tessellator.addVertexWithUV(ctx.x + x0 + 0.5f, y, ctx.z + z0 + 0.5f, u1, v1);
        tessellator.addVertexWithUV(ctx.x + x0 + 0.5f, y, ctx.z + z0, u1, v0);
        tessellator.addVertexWithUV(ctx.x + x0, y, ctx.z + z0, u0, v0);
        tessellator.addVertexWithUV(ctx.x + x0 + 0.5f, y, ctx.z + z0, u1, v0);
        tessellator.addVertexWithUV(ctx.x + x0 + 0.5f, y, ctx.z + z0 + 0.5f, u1, v1);
        tessellator.addVertexWithUV(ctx.x + x0, y, ctx.z + z0 + 0.5f, u0, v1);
    }

    private static IIcon stillIcon(IBlockAccess world, Surface corner) {
        if (corner.block instanceof IFluidBlock) {
            Fluid fluid = ((IFluidBlock) corner.block).getFluid();
            if (fluid != null && fluid.getStillIcon() != null) return fluid.getStillIcon();
        }
        return corner.block.getIcon(1, world.getBlockMetadata(corner.x, corner.y, corner.z));
    }
}
