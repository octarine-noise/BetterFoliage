package mods.betterfoliage.render.column;

import mods.betterfoliage.chunk.BlockContext;
import mods.betterfoliage.integration.ShadersModIntegration;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderData;
import mods.betterfoliage.render.pipeline.RenderCtxVanilla;
import mods.betterfoliage.util.Geometry;
import com.mojang.math.Vector4f;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps the liquid around a rounded column up to its edges. The corners cut away from the block would otherwise show
 * a hole in the liquid surface, so the surface of the neighboring liquid is continued into them.
 */
public final class ColumnFluid implements SpecialRenderData {

    private static final class Surface {
        final FluidState fluid;
        final float height;

        Surface(FluidState fluid, float height) {
            this.fluid = fluid;
            this.height = height;
        }

        RenderType layer() {
            return ItemBlockRenderTypes.getRenderLayer(fluid);
        }
    }

    /** Liquid surfaces of the corner quarters, in the order (west, north), (west, south), (east, north), (east, south) */
    private final Surface[] corners;

    private ColumnFluid(Surface[] corners) {
        this.corners = corners;
    }

    /** @return the liquid around the block, or null if there is no liquid surface next to it */
    public static ColumnFluid around(BlockContext.BlockCtx ctx) {
        if (!ctx.getState().getFluidState().isEmpty() || !ctx.state(Direction.UP).getFluidState().isEmpty()) return null;
        Surface north = surface(ctx, Direction.NORTH);
        Surface south = surface(ctx, Direction.SOUTH);
        Surface west = surface(ctx, Direction.WEST);
        Surface east = surface(ctx, Direction.EAST);
        if (north == null && south == null && west == null && east == null) return null;
        return new ColumnFluid(new Surface[] {
                join(west, north), join(west, south), join(east, north), join(east, south)
        });
    }

    private static Surface surface(BlockContext.BlockCtx ctx, Direction side) {
        FluidState fluid = ctx.state(side).getFluidState();
        if (fluid.isEmpty()) return null;
        // no surface if the liquid continues upwards
        FluidState above = ctx.state(new Geometry.Int3(side.getStepX(), 1, side.getStepZ())).getFluidState();
        if (above.getType().isSame(fluid.getType())) return null;
        FluidState source = fluid.getType() instanceof FlowingFluid
                ? ((FlowingFluid) fluid.getType()).getSource().defaultFluidState()
                : fluid.getType().defaultFluidState();
        return new Surface(source, fluid.getOwnHeight());
    }

    private static Surface join(Surface first, Surface second) {
        if (first == null) return second;
        if (second == null) return first;
        return first.fluid.getType().isSame(second.fluid.getType()) && second.height > first.height ? second : first;
    }

    @Override
    public boolean canRenderInLayer(RenderType layer) {
        for (Surface corner : corners) {
            if (corner != null && corner.layer() == layer) return true;
        }
        return false;
    }

    public void render(RenderCtxVanilla ctx, RenderType layer) {
        final Map<FluidState, List<FluidQuadCapture.Vertex>> surfaces = new HashMap<>();
        for (int i = 0; i < corners.length; i++) {
            final Surface corner = corners[i];
            if (corner == null || corner.layer() != layer) continue;

            final List<FluidQuadCapture.Vertex> surface = surfaces.computeIfAbsent(corner.fluid, fluid ->
                    FluidQuadCapture.surfaceOf(ctx.getWorld(), ctx.getPos(), fluid));
            final int light = surroundingLight(ctx);
            final float x = i < 2 ? 0.0f : 0.5f;
            final float z = i % 2 == 0 ? 0.0f : 0.5f;
            ShadersModIntegration.fluid(ctx, corner.fluid.createLegacyBlock(), () -> {
                for (int start = 0; start + 4 <= surface.size(); start += 4) {
                    quarter(ctx, surface.subList(start, start + 4), x, z, corner.height, light);
                    ctx.hasRendered = true;
                }
            });
        }
    }

    private static int surroundingLight(RenderCtxVanilla ctx) {
        BlockPos pos = ctx.getPos();
        int light = LevelRenderer.getLightColor(ctx.getWorld(), pos.above());
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int neighbor = LevelRenderer.getLightColor(ctx.getWorld(), pos.relative(side));
            light = Math.max(light & 0xFFFF, neighbor & 0xFFFF) | Math.max(light & 0xFFFF0000, neighbor & 0xFFFF0000);
        }
        return light;
    }

    /** Draw the part of the captured surface quad that covers the quarter block starting at the given point */
    private static void quarter(
            RenderCtxVanilla ctx, List<FluidQuadCapture.Vertex> quad, float x0, float z0, float height, int light
    ) {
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
            Vector4f position = new Vector4f(x, height, z, 1.0f);
            position.transform(ctx.matrixStack.last().pose());
            ctx.buffer.vertex(
                    position.x(), position.y(), position.z(),
                    ((vertex.color >> 16) & 255) / 255.0f, ((vertex.color >> 8) & 255) / 255.0f,
                    (vertex.color & 255) / 255.0f, (vertex.color >>> 24) / 255.0f,
                    u, v, OverlayTexture.NO_OVERLAY, light, 0.0f, 1.0f, 0.0f
            );
        }
    }
}
