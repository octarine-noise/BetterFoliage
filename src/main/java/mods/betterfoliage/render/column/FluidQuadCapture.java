package mods.betterfoliage.render.column;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;

import java.util.ArrayList;
import java.util.List;

/**
 * Records what the game's liquid renderer draws, so liquids of any kind look the same as they normally do.
 */
final class FluidQuadCapture implements VertexConsumer {

    static final class Vertex {
        float x, z, u, v;
        int color = -1;
    }

    private final BlockPos pos;
    private final List<Vertex> vertices = new ArrayList<>();
    private Vertex current;

    private FluidQuadCapture(BlockPos pos) {
        this.pos = pos;
    }

    /**
     * @return the vertices of the still surface of the liquid as it would be drawn at the given position,
     * with horizontal coordinates relative to the block
     */
    static List<Vertex> surfaceOf(BlockAndTintGetter world, BlockPos pos, FluidState fluid) {
        FluidQuadCapture capture = new FluidQuadCapture(pos);
        BlockState block = fluid.createLegacyBlock();
        Minecraft.getInstance().getBlockRenderer().renderLiquid(pos, new Pool(world, pos, block), capture, fluid);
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

    /**
     * The world as if the liquid filled everything up to the block's height, so only its flat surface is drawn.
     */
    private static final class Pool implements BlockAndTintGetter {
        private final BlockAndTintGetter world;
        private final BlockPos origin;
        private final BlockState fluid;

        Pool(BlockAndTintGetter world, BlockPos origin, BlockState fluid) {
            this.world = world;
            this.origin = origin;
            this.fluid = fluid;
        }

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
        public int getBlockTint(BlockPos pos, ColorResolver resolver) {
            return world.getBlockTint(pos, resolver);
        }
    }
}
