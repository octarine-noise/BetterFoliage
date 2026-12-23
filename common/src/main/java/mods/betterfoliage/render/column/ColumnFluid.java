package mods.betterfoliage.render.column;

import mods.betterfoliage.chunk.BlockContext;
import mods.betterfoliage.integration.ShadersModIntegration;
import mods.betterfoliage.render.pipeline.RenderCtxVanilla;
import mods.betterfoliage.util.Geometry;
import com.mojang.blaze3d.vertex.QuadInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FluidState;
import org.joml.Vector3f;

import java.util.List;

/**
 * Fluid surface inside the block of a round log standing at the waterline (or the surface of lava or any other
 * fluid). The log takes up the whole block as far as the game is concerned, so without this the cut off corners are
 * holes in the fluid.
 */
public final class ColumnFluid {


    /** Source state of the fluid next to a corner, and the height of its surface */
    private record Surface(FluidState fluid, float height) {}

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
        if (above.getType() == fluid.getType()) return null;
        // the default state of a fluid is its source
        FluidState source = fluid.getType().defaultFluidState();
        return new Surface(source, fluid.getOwnHeight());
    }

    private static Surface join(Surface first, Surface second) {
        if (first == null) return second;
        if (second == null || second.fluid.getType() != first.fluid.getType()) return first;
        return first.height >= second.height ? first : second;
    }

    /** Render the corners with fluids */
    public void render(RenderCtxVanilla ctx) {
        FluidState lastFluid = null;
        List<FluidQuadCapture.Vertex> surface = null;
        BakedQuad.MaterialInfo material = null;
        int light = -1;
        for (int i = 0; i < corners.length; i++) {
            Surface corner = corners[i];
            if (corner == null) continue;
            if (corner.fluid != lastFluid) {
                lastFluid = corner.fluid;
                surface = FluidQuadCapture.surfaceOf(ctx.getWorld(), ctx.getPos(), corner.fluid);
                material = materialOf(corner.fluid);
            }
            if (light == -1) light = surroundingLight(ctx);

            List<FluidQuadCapture.Vertex> quads = surface;
            BakedQuad.MaterialInfo quadMaterial = material;
            float x = i < 2 ? 0.0f : 0.5f;
            float z = i % 2 == 0 ? 0.0f : 0.5f;
            int packedLight = light;
            ShadersModIntegration.fluid(ctx, corner.fluid.createLegacyBlock(), () -> {
                for (int start = 0; start + 4 <= quads.size(); start += 4) {
                    quarter(ctx, quads.subList(start, start + 4), quadMaterial, x, z, corner.height, packedLight);
                }
            });
        }
    }

    private static BakedQuad.MaterialInfo materialOf(FluidState fluid) {
        FluidModel model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid);
        RenderType itemType = Sheets.translucentBlockItemSheet();
        // fluids are shaded by the capture already, UP keeps the renderer from shading them again
        return new BakedQuad.MaterialInfo(model.stillMaterial().sprite(), model.layer(), itemType, itemType, itemType, -1, Direction.UP, 0);
    }

    /** The log's own position is dark, take the light of the space around it */
    private static int surroundingLight(RenderCtxVanilla ctx) {
        BlockPos pos = ctx.getPos();
        int light = LightCoordsUtil.getLightCoords(ctx.getWorld(), pos.above());
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int neighbor = LightCoordsUtil.getLightCoords(ctx.getWorld(), pos.relative(side));
            light = Math.max(light & 0xFFFF, neighbor & 0xFFFF)
                    | Math.max(light & 0xFFFF0000, neighbor & 0xFFFF0000);
        }
        return light;
    }

    /** Draw the part of a full block surface quad that lies in the quarter starting at (x0, z0) */
    private static void quarter(RenderCtxVanilla ctx, List<FluidQuadCapture.Vertex> quad, BakedQuad.MaterialInfo material,
                                float x0, float z0, float height, int light) {
        // texture coordinates of the full quad, indexed by the block edge the vertex is on
        FluidQuadCapture.Vertex[][] edges = new FluidQuadCapture.Vertex[2][2];
        for (FluidQuadCapture.Vertex vertex : quad) {
            edges[vertex.x > 0.5f ? 1 : 0][vertex.z > 0.5f ? 1 : 0] = vertex;
        }
        if (edges[0][0] == null || edges[0][1] == null || edges[1][0] == null || edges[1][1] == null) return;

        Vector3f[] positions = new Vector3f[4];
        long[] uvs = new long[4];
        QuadInstance instance = new QuadInstance();
        for (int i = 0; i < 4; i++) {
            FluidQuadCapture.Vertex vertex = quad.get(i);
            float x = vertex.x > 0.5f ? x0 + 0.5f : x0;
            float z = vertex.z > 0.5f ? z0 + 0.5f : z0;
            float u = Mth.lerp(z, Mth.lerp(x, edges[0][0].u, edges[1][0].u), Mth.lerp(x, edges[0][1].u, edges[1][1].u));
            float v = Mth.lerp(z, Mth.lerp(x, edges[0][0].v, edges[1][0].v), Mth.lerp(x, edges[0][1].v, edges[1][1].v));
            positions[i] = new Vector3f(x, height, z);
            uvs[i] = UVPair.pack(u, v);
            instance.setBrightness(i, (short) vertex.brightness);
            instance.setLightCoords(i, light);
        }
        instance.setColor(quad.get(0).color);
        BakedQuad baked = new BakedQuad(
                positions[0], positions[1], positions[2], positions[3],
                uvs[0], uvs[1], uvs[2], uvs[3],
                Direction.UP, material
        );
        ctx.output.put(ctx.x, ctx.y, ctx.z, baked, instance);
    }
}