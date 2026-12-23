package mods.betterfoliage.render.column;

import mods.betterfoliage.chunk.BlockContext;
import mods.betterfoliage.integration.ShadersModIntegration;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderData;
import mods.betterfoliage.render.pipeline.RenderCtxVanilla;
import mods.betterfoliage.util.Geometry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.joml.Vector3f;

import java.util.List;

/**
 * Fluid surface inside the block of a round log standing at the waterline (or the surface of lava or any other
 * fluid). The log takes up the whole block as far as the game is concerned, so without this the cut off corners are
 * holes in the fluid.
 */
public final class ColumnFluid implements SpecialRenderData {

    /** Source state of the fluid next to a corner, and the height of its surface */
    private record Surface(FluidState fluid, float height) {
        RenderType layer() {
            return ItemBlockRenderTypes.getRenderLayer(fluid);
        }
    }

    /** Surfaces of the quarters of the block, null where there is no fluid */
    private final Surface[] corners;

    private ColumnFluid(Surface[] corners) {
        this.corners = corners;
    }

    /** @return null if there is no fluid surface next to the block */
    public static ColumnFluid around(BlockContext.BlockCtx ctx) {
        if (!ctx.getState().getFluidState().isEmpty() || !ctx.state(Direction.UP).getFluidState().isEmpty()) {
            return null;
        }
        Surface north = surface(ctx, Direction.NORTH);
        Surface south = surface(ctx, Direction.SOUTH);
        Surface west = surface(ctx, Direction.WEST);
        Surface east = surface(ctx, Direction.EAST);
        if (north == null && south == null && west == null && east == null) {
            return null;
        }
        return new ColumnFluid(new Surface[]{
                join(west, north), join(west, south), join(east, north), join(east, south)
        });
    }

    private static Surface surface(BlockContext.BlockCtx ctx, Direction side) {
        FluidState fluid = ctx.state(side).getFluidState();
        if (fluid.isEmpty()) return null;
        FluidState above = ctx.state(new Geometry.Int3(side.getStepX(), 1, side.getStepZ())).getFluidState();
        if (above.getType().isSame(fluid.getType())) return null;
        FluidState source = fluid.getType() instanceof FlowingFluid flowing
                ? flowing.getSource().defaultFluidState()
                : fluid.getType().defaultFluidState();
        return new Surface(source, fluid.getOwnHeight());
    }

    private static Surface join(Surface first, Surface second) {
        if (first == null) return second;
        if (second == null || !second.fluid.getType().isSame(first.fluid.getType())) return first;
        return first.height >= second.height ? first : second;
    }

    @Override
    public boolean canRenderInLayer(RenderType layer) {
        for (Surface corner : corners) {
            if (corner != null && corner.layer() == layer) return true;
        }
        return false;
    }

    /** Render the corners with fluids belonging to this layer. Lava is in the same layer as the log itself. */
    public void render(RenderCtxVanilla ctx, RenderType layer) {
        FluidState lastFluid = null;
        List<FluidQuadCapture.Vertex> surface = null;
        int light = -1;
        for (int i = 0; i < corners.length; i++) {
            Surface corner = corners[i];
            if (corner == null || corner.layer() != layer) continue;
            if (corner.fluid != lastFluid) {
                lastFluid = corner.fluid;
                surface = FluidQuadCapture.surfaceOf(ctx.getWorld(), ctx.getPos(), corner.fluid);
            }
            if (light == -1) light = surroundingLight(ctx);

            List<FluidQuadCapture.Vertex> quads = surface;
            float x = i < 2 ? 0.0f : 0.5f;
            float z = i % 2 == 0 ? 0.0f : 0.5f;
            int packedLight = light;
            ShadersModIntegration.fluid(ctx, corner.fluid.createLegacyBlock(), () -> {
                for (int start = 0; start + 4 <= quads.size(); start += 4) {
                    quarter(ctx, quads.subList(start, start + 4), x, z, corner.height, packedLight);
                }
            });
        }
    }

    /** The log's own position is dark, take the light of the space around it */
    private static int surroundingLight(RenderCtxVanilla ctx) {
        BlockPos pos = ctx.getPos();
        int light = LevelRenderer.getLightColor(ctx.getWorld(), pos.above());
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int neighbor = LevelRenderer.getLightColor(ctx.getWorld(), pos.relative(side));
            light = Math.max(light & 0xFFFF, neighbor & 0xFFFF)
                    | Math.max(light & 0xFFFF0000, neighbor & 0xFFFF0000);
        }
        return light;
    }

    /** Draw the part of a full block surface quad that lies in the quarter starting at (x0, z0) */
    private static void quarter(RenderCtxVanilla ctx, List<FluidQuadCapture.Vertex> quad,
                                float x0, float z0, float height, int light) {
        // texture coordinates of the full quad, indexed by the block edge the vertex is on
        FluidQuadCapture.Vertex[][] edges = new FluidQuadCapture.Vertex[2][2];
        for (FluidQuadCapture.Vertex vertex : quad) {
            edges[vertex.x > 0.5f ? 1 : 0][vertex.z > 0.5f ? 1 : 0] = vertex;
        }
        if (edges[0][0] == null || edges[0][1] == null || edges[1][0] == null || edges[1][1] == null) return;

        for (FluidQuadCapture.Vertex vertex : quad) {
            float x = vertex.x > 0.5f ? x0 + 0.5f : x0;
            float z = vertex.z > 0.5f ? z0 + 0.5f : z0;
            float u = Mth.lerp(z, Mth.lerp(x, edges[0][0].u, edges[1][0].u), Mth.lerp(x, edges[0][1].u, edges[1][1].u));
            float v = Mth.lerp(z, Mth.lerp(x, edges[0][0].v, edges[1][0].v), Mth.lerp(x, edges[0][1].v, edges[1][1].v));
            Vector3f position = ctx.matrixStack.last().pose().transformPosition(x, height, z, new Vector3f());
            ctx.buffer.vertex(
                    position.x(), position.y(), position.z(),
                    ((vertex.color >> 16) & 255) / 255.0f, ((vertex.color >> 8) & 255) / 255.0f,
                    (vertex.color & 255) / 255.0f, (vertex.color >>> 24) / 255.0f,
                    u, v, OverlayTexture.NO_OVERLAY, light, 0.0f, 1.0f, 0.0f
            );
        }
    }
}
