package mods.betterfoliage.render.column;

import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.world.level.CardinalLighting;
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
final class FluidQuadCapture {

    static final class Vertex {
        float x, z, u, v;
        int color = -1;
        int brightness = 255;
    }

    private FluidQuadCapture() {}

    /** @return the vertices of the surface quads, with x and z relative to the block */
    static List<Vertex> surfaceOf(BlockAndTintGetter world, BlockPos pos, FluidState fluid) {
        List<Vertex> vertices = new ArrayList<>(8);
        FluidRenderer.Output capture = (layer, x, y, z, quad, color, brightness, lightCoords) -> {
            for (int i = 0; i < 4; i++) {
                Vertex vertex = new Vertex();
                // the positions of the quad are relative to the block
                vertex.x = quad.position(i).x();
                vertex.z = quad.position(i).z();
                vertex.u = UVPair.unpackU(quad.packedUV(i));
                vertex.v = UVPair.unpackV(quad.packedUV(i));
                vertex.color = color;
                vertex.brightness = brightness;
                vertices.add(vertex);
            }
        };
        new FluidRenderer(Minecraft.getInstance().getModelManager().getFluidStateModelSet()).tesselate(
                new Pool(world, pos, fluid.createLegacyBlock()), pos, capture, fluid.createLegacyBlock(), fluid);
        return vertices;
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
        public CardinalLighting cardinalLighting() {
            return world.cardinalLighting();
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
        public int getMinY() {
            return world.getMinY();
        }
    }
}
