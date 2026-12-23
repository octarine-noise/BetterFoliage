package mods.betterfoliage.render.column;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;

import java.util.ArrayList;
import java.util.List;

/**
 * Asks the game's fluid renderer what the still surface of a fluid looks like at a position. This way the textures
 * and colors of lava and modded fluids are right without knowing anything about them.
 */
final class FluidQuadCapture implements VertexConsumer {

    static final class Vertex {
        float x, z, u, v;
        int color = -1;
    }

    private final List<Vertex> vertices = new ArrayList<>(8);
    private final BlockPos pos;
    private Vertex current;

    private FluidQuadCapture(BlockPos pos) {
        this.pos = pos;
    }

    /** @return the vertices of the surface quads, with x and z relative to the block */
    static List<Vertex> surfaceOf(BlockAndTintGetter world, BlockPos pos, FluidState fluid) {
        FluidQuadCapture capture = new FluidQuadCapture(pos);
        Minecraft.getInstance().getBlockRenderer().renderLiquid(
                pos, new Pool(world, pos, fluid.createLegacyBlock()), capture, fluid.createLegacyBlock(), fluid);
        return capture.vertices;
    }

    @Override
    public VertexConsumer vertex(double x, double y, double z) {
        current = new Vertex();
        // the fluid renderer works in chunk section coordinates
        current.x = (float) x - (pos.getX() & 15);
        current.z = (float) z - (pos.getZ() & 15);
        vertices.add(current);
        return this;
    }

    @Override
    public VertexConsumer color(int red, int green, int blue, int alpha) {
        current.color = (alpha & 0xFF) << 24 | (red & 0xFF) << 16 | (green & 0xFF) << 8 | (blue & 0xFF);
        return this;
    }

    @Override
    public VertexConsumer uv(float u, float v) {
        current.u = u;
        current.v = v;
        return this;
    }

    @Override
    public VertexConsumer overlayCoords(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer uv2(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer normal(float x, float y, float z) {
        return this;
    }

    @Override
    public void endVertex() {
    }

    @Override
    public void defaultColor(int red, int green, int blue, int alpha) {
    }

    @Override
    public void unsetDefaultColor() {
    }

    /**
     * The world as if the block and everything around it at this height and below was one pool of the fluid, so that
     * only the surface is drawn.
     */
    private record Pool(BlockAndTintGetter world, BlockPos origin, BlockState fluid) implements BlockAndTintGetter {

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return pos.getY() > origin.getY() ? Blocks.AIR.defaultBlockState() : fluid;
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        public BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public float getShade(Direction direction, boolean shade) {
            return world.getShade(direction, shade);
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return world.getLightEngine();
        }

        @Override
        public int getBrightness(LightLayer layer, BlockPos pos) {
            return world.getBrightness(layer, pos);
        }

        @Override
        public int getRawBrightness(BlockPos pos, int amount) {
            return world.getRawBrightness(pos, amount);
        }

        @Override
        public int getBlockTint(BlockPos pos, ColorResolver resolver) {
            return world.getBlockTint(pos, resolver);
        }

        @Override
        public int getHeight() {
            return world.getHeight();
        }

        @Override
        public int getMinBuildHeight() {
            return world.getMinBuildHeight();
        }
    }
}
