package mods.octarinecore.client.render;

import mods.octarinecore.Utils;
import mods.octarinecore.client.render.ModelRenderer.RenderVertex;
import mods.octarinecore.client.render.ModelRenderer.ShadingContext;
import net.minecraftforge.common.util.ForgeDirection;

import static mods.octarinecore.client.render.Geometry.axis;
import static mods.octarinecore.client.render.Geometry.face;
import static mods.octarinecore.client.render.Geometry.faceCorners;
import static mods.octarinecore.client.render.Geometry.nearestAngle;
import static mods.octarinecore.client.render.Geometry.nearestPosition;
import static mods.octarinecore.client.render.Geometry.perpendiculars;
import static mods.octarinecore.client.render.Geometry.vec;
import static mods.octarinecore.client.render.PixelFormat.brWeighted;

public final class Shading {
    private Shading() {}

    public interface EdgeShaderFactory {
        Shader apply(ForgeDirection face, ForgeDirection edge);
    }

    public interface CornerShaderFactory {
        Shader apply(ForgeDirection face, ForgeDirection dir1, ForgeDirection dir2);
    }

    public interface ShaderFactory {
        Shader apply(Model.Quad quad, Model.Vertex vertex);
    }

    public static class AoData {
        public boolean valid = false;
        public int brightness = 0;
        public float red = 0.0f;
        public float green = 0.0f;
        public float blue = 0.0f;

        public void reset() {
            valid = false;
        }

        public void set(int brightness, float red, float green, float blue) {
            if (valid) return;
            this.valid = true;
            this.brightness = brightness;
            this.red = red;
            this.green = green;
            this.blue = blue;
        }

        public static final AoData black = new AoData();
    }

    public interface Shader {
        void shade(ShadingContext context, RenderVertex vertex);

        Shader rotate(Geometry.Rotation rot);
    }

    public static void shade(RenderVertex vertex, AoData shading) {
        vertex.brightness = shading.brightness;
        vertex.red = shading.red;
        vertex.green = shading.green;
        vertex.blue = shading.blue;
    }

    public static void shade(RenderVertex vertex, AoData shading1, AoData shading2, float weight1, float weight2) {
        vertex.red = Math.min(shading1.red * weight1 + shading2.red * weight2, 1.0f);
        vertex.green = Math.min(shading1.green * weight1 + shading2.green * weight2, 1.0f);
        vertex.blue = Math.min(shading1.blue * weight1 + shading2.blue * weight2, 1.0f);
        vertex.brightness = brWeighted(shading1.brightness, weight1, shading2.brightness, weight2);
    }

    public static void shade(RenderVertex vertex, AoData shading1, AoData shading2) {
        shade(vertex, shading1, shading2, 0.5f, 0.5f);
    }

    public static void shade(RenderVertex vertex, int brightness, int color) {
        vertex.brightness = brightness;
        vertex.setColor(color);
    }

    public static ShaderFactory faceOrientedAuto(ForgeDirection overrideFace, CornerShaderFactory corner, EdgeShaderFactory edge) {
        return (quad, vertex) -> {
            ForgeDirection quadFace = overrideFace != null ? overrideFace : vertexNormalFace(quad);
            Utils.Pair<Utils.Pair<ForgeDirection, ForgeDirection>, Double> nearestCorner = nearestPosition(
                vertex.xyz,
                faceCorners.get(quadFace.ordinal()).asList,
                it -> vec(quadFace).plus(vec(it.first)).plus(vec(it.second)).times(0.5)
            );
            Utils.Pair<ForgeDirection, Double> nearestEdge = nearestPosition(
                vertex.xyz,
                perpendiculars(quadFace),
                it -> vec(quadFace).plus(vec(it)).times(0.5)
            );
            if (edge != null && (nearestEdge.second < nearestCorner.second || corner == null)) {
                return edge.apply(quadFace, nearestEdge.first);
            } else {
                return corner.apply(quadFace, nearestCorner.first.first, nearestCorner.first.second);
            }
        };
    }

    public static ShaderFactory faceOrientedAuto(CornerShaderFactory corner, EdgeShaderFactory edge) {
        return faceOrientedAuto(null, corner, edge);
    }

    public static ShaderFactory faceOrientedAuto(ForgeDirection overrideFace, CornerShaderFactory corner) {
        return faceOrientedAuto(overrideFace, corner, null);
    }

    private static ForgeDirection vertexNormalFace(Model.Quad quad) {
        return quad.normal().nearestCardinal();
    }

    public static ShaderFactory edgeOrientedAuto(Utils.Pair<ForgeDirection, ForgeDirection> overrideEdge, CornerShaderFactory corner) {
        return (quad, vertex) -> {
            Utils.Pair<ForgeDirection, ForgeDirection> edgeDir = overrideEdge != null
                ? overrideEdge
                : nearestAngle(quad.normal(), Geometry.boxEdges, it -> vec(it.first).plus(vec(it.second))).first;
            ForgeDirection nearestFace = nearestPosition(
                vertex.xyz,
                java.util.Arrays.asList(edgeDir.first, edgeDir.second),
                Geometry::vec
            ).first;
            Utils.Pair<ForgeDirection, ForgeDirection> nearestCorner = nearestPosition(
                vertex.xyz,
                faceCorners.get(nearestFace.ordinal()).asList,
                it -> vec(nearestFace).plus(vec(it.first)).plus(vec(it.second)).times(0.5)
            ).first;
            return corner.apply(nearestFace, nearestCorner.first, nearestCorner.second);
        };
    }

    public static ShaderFactory edgeOrientedAuto(CornerShaderFactory corner) {
        return edgeOrientedAuto(null, corner);
    }

    public static ShaderFactory faceOrientedInterpolate(ForgeDirection overrideFace) {
        return (quad, vertex) -> {
            ShaderFactory resolver = faceOrientedAuto(overrideFace, null, (face, edgeDir) -> {
                Geometry.Axis found = null;
                for (Geometry.Axis axis : Geometry.axes) {
                    if (axis != axis(face) && axis != axis(edgeDir)) {
                        found = axis;
                        break;
                    }
                }
                Geometry.Double3 vec = new Geometry.Double3(face(Utils.pair(found, Geometry.Dir.P)));
                double pos = vertex.xyz.dot(vec);
                return new Shaders.EdgeInterpolateFallback(face, edgeDir, pos);
            });
            return resolver.apply(quad, vertex);
        };
    }

    public static ShaderFactory faceOrientedInterpolate() {
        return faceOrientedInterpolate(null);
    }
}
