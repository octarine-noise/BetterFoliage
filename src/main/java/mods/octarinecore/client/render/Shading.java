package mods.octarinecore.client.render;

import mods.betterfoliage.loader.Refs;
import mods.octarinecore.Utils;
import mods.octarinecore.common.Geometry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockModelRenderer;
import net.minecraft.util.EnumFacing;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import java.util.function.Function;

import static net.minecraft.util.EnumFacing.DOWN;
import static net.minecraft.util.EnumFacing.EAST;
import static net.minecraft.util.EnumFacing.NORTH;
import static net.minecraft.util.EnumFacing.SOUTH;
import static net.minecraft.util.EnumFacing.UP;
import static net.minecraft.util.EnumFacing.WEST;

public final class Shading {

    private Shading() {}

    public interface EdgeShaderFactory {
        Shader apply(EnumFacing face, EnumFacing edgeDir);
    }

    public interface CornerShaderFactory {
        Shader apply(EnumFacing face, EnumFacing dir1, EnumFacing dir2);
    }

    public interface ShaderFactory {
        Shader apply(Model.Quad quad, Model.Vertex vertex);
    }

    /** Holds shading values for block corners as calculated by vanilla Minecraft rendering. */
    public static class AoData {
        public boolean valid = false;
        public int brightness = 0;
        public float red = 0.0f;
        public float green = 0.0f;
        public float blue = 0.0f;

        public static final AoData black = new AoData();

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

        public void set(int brightness, float colorMultiplier) {
            this.valid = true;
            this.brightness = brightness;
            this.red = colorMultiplier;
            this.green = colorMultiplier;
            this.blue = colorMultiplier;
        }
    }

    public static class AoFaceData {
        public final EnumFacing face;
        public final BlockModelRenderer.AmbientOcclusionFace ao;
        public final EnumFacing top;
        public final EnumFacing left;
        public final AoData topLeft = new AoData();
        public final AoData topRight = new AoData();
        public final AoData bottomLeft = new AoData();
        public final AoData bottomRight = new AoData();
        public final List<AoData> ordered;

        public AoFaceData(EnumFacing face) {
            this.face = face;
            BlockModelRenderer.AmbientOcclusionFace created;
            try {
                created = (BlockModelRenderer.AmbientOcclusionFace) Refs.AmbientOcclusionFace.getElement()
                    .getDeclaredConstructor(Refs.BlockModelRenderer.getElement())
                    .newInstance(new BlockModelRenderer(Minecraft.getMinecraft().getBlockColors()));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            this.ao = created;
            this.top = Geometry.faceCorners.get(face.ordinal()).topLeft.first;
            this.left = Geometry.faceCorners.get(face.ordinal()).topLeft.second;
            switch (face) {
                case DOWN: ordered = Arrays.asList(topLeft, bottomLeft, bottomRight, topRight); break;
                case UP: ordered = Arrays.asList(bottomRight, topRight, topLeft, bottomLeft); break;
                case NORTH: ordered = Arrays.asList(bottomLeft, bottomRight, topRight, topLeft); break;
                case SOUTH: ordered = Arrays.asList(topLeft, bottomLeft, bottomRight, topRight); break;
                case WEST: ordered = Arrays.asList(bottomLeft, bottomRight, topRight, topLeft); break;
                default: ordered = Arrays.asList(topRight, topLeft, bottomLeft, bottomRight); break;
            }
        }

        public void update(Geometry.Int3 offset) {
            update(offset, false, 1.0f);
        }

        public void update(Geometry.Int3 offset, boolean useBounds, float multiplier) {
            AbstractBlockRenderingHandler.BlockContext ctx = AbstractBlockRenderingHandler.blockContext();
            net.minecraft.block.state.IBlockState blockState = ctx.blockState(offset);
            float[] quadBounds = new float[12];
            BitSet flags = new BitSet(3);
            flags.set(0);

            ao.updateVertexBrightness(ctx.world, blockState, Geometry.plus(ctx.pos, offset), face, quadBounds, flags);
            for (int idx = 0; idx < ordered.size(); idx++) {
                ordered.get(idx).set(ao.vertexBrightness[idx], ao.vertexColorMultiplier[idx] * multiplier);
            }
        }

        public AoData get(EnumFacing dir1, EnumFacing dir2) {
            boolean isTop = top == dir1 || top == dir2;
            boolean isLeft = left == dir1 || left == dir2;
            if (isTop) return isLeft ? topLeft : topRight;
            return isLeft ? bottomLeft : bottomRight;
        }
    }

    public interface Shader {
        void shade(ModelRenderer.ShadingContext context, ModelRenderer.RenderVertex vertex);
        Shader rotate(Geometry.Rotation rot);
    }

    public static void shade(ModelRenderer.RenderVertex vertex, AoData shading) {
        vertex.brightness = shading.brightness;
        vertex.red = shading.red;
        vertex.green = shading.green;
        vertex.blue = shading.blue;
    }

    public static void shade(ModelRenderer.RenderVertex vertex, AoData shading1, AoData shading2, float weight1, float weight2) {
        vertex.red = Math.min(shading1.red * weight1 + shading2.red * weight2, 1.0f);
        vertex.green = Math.min(shading1.green * weight1 + shading2.green * weight2, 1.0f);
        vertex.blue = Math.min(shading1.blue * weight1 + shading2.blue * weight2, 1.0f);
        vertex.brightness = PixelFormat.brWeighted(shading1.brightness, weight1, shading2.brightness, weight2);
    }

    public static void shade(ModelRenderer.RenderVertex vertex, int brightness, int color) {
        vertex.brightness = brightness;
        vertex.setColor(color);
    }

    public static ShaderFactory faceOrientedAuto(final EnumFacing overrideFace, final CornerShaderFactory corner, final EdgeShaderFactory edge) {
        return new ShaderFactory() {
            @Override
            public Shader apply(Model.Quad quad, final Model.Vertex vertex) {
                EnumFacing quadFace = overrideFace != null ? overrideFace : quad.normal().nearestCardinal();
                Utils.Pair<Utils.Pair<EnumFacing, EnumFacing>, Double> nearestCorner = Geometry.nearestPosition(
                    vertex.xyz,
                    Geometry.faceCorners.get(quadFace.ordinal()).asList,
                    new Function<Utils.Pair<EnumFacing, EnumFacing>, Geometry.Double3>() {
                        @Override
                        public Geometry.Double3 apply(Utils.Pair<EnumFacing, EnumFacing> pair) {
                            return Geometry.vec(quadFace).plus(Geometry.vec(pair.first)).plus(Geometry.vec(pair.second)).times(0.5);
                        }
                    }
                );
                Utils.Pair<EnumFacing, Double> nearestEdge = Geometry.nearestPosition(
                    vertex.xyz,
                    Geometry.perpendiculars(quadFace),
                    new Function<EnumFacing, Geometry.Double3>() {
                        @Override
                        public Geometry.Double3 apply(EnumFacing facing) {
                            return Geometry.vec(quadFace).plus(Geometry.vec(facing)).times(0.5);
                        }
                    }
                );
                if (edge != null && (nearestEdge.second < nearestCorner.second || corner == null)) {
                    return edge.apply(quadFace, nearestEdge.first);
                }
                return corner.apply(quadFace, nearestCorner.first.first, nearestCorner.first.second);
            }
        };
    }

    public static ShaderFactory edgeOrientedAuto(final Utils.Pair<EnumFacing, EnumFacing> overrideEdge, final CornerShaderFactory corner) {
        return new ShaderFactory() {
            @Override
            public Shader apply(Model.Quad quad, Model.Vertex vertex) {
                Utils.Pair<EnumFacing, EnumFacing> edgeDir = overrideEdge != null ? overrideEdge :
                    Geometry.nearestAngle(quad.normal(), Geometry.boxEdges, new Function<Utils.Pair<EnumFacing, EnumFacing>, Geometry.Double3>() {
                        @Override
                        public Geometry.Double3 apply(Utils.Pair<EnumFacing, EnumFacing> pair) {
                            return Geometry.vec(pair.first).plus(Geometry.vec(pair.second));
                        }
                    }).first;
                List<EnumFacing> edgeFaces = Arrays.asList(edgeDir.first, edgeDir.second);
                EnumFacing nearestFace = Geometry.nearestPosition(vertex.xyz, edgeFaces, new Function<EnumFacing, Geometry.Double3>() {
                    @Override
                    public Geometry.Double3 apply(EnumFacing facing) {
                        return Geometry.vec(facing);
                    }
                }).first;
                Utils.Pair<EnumFacing, EnumFacing> nearestCorner = Geometry.nearestPosition(
                    vertex.xyz,
                    Geometry.faceCorners.get(nearestFace.ordinal()).asList,
                    new Function<Utils.Pair<EnumFacing, EnumFacing>, Geometry.Double3>() {
                        @Override
                        public Geometry.Double3 apply(Utils.Pair<EnumFacing, EnumFacing> pair) {
                            return Geometry.vec(nearestFace).plus(Geometry.vec(pair.first)).plus(Geometry.vec(pair.second)).times(0.5);
                        }
                    }
                ).first;
                return corner.apply(nearestFace, nearestCorner.first, nearestCorner.second);
            }
        };
    }

    public static ShaderFactory faceOrientedInterpolate(final EnumFacing overrideFace) {
        return new ShaderFactory() {
            @Override
            public Shader apply(final Model.Quad quad, final Model.Vertex vertex) {
                ShaderFactory resolver = faceOrientedAuto(overrideFace, null, new EdgeShaderFactory() {
                    @Override
                    public Shader apply(EnumFacing face, EnumFacing edgeDir) {
                        EnumFacing.Axis axis = null;
                        for (EnumFacing.Axis candidate : Geometry.axes) {
                            if (candidate != face.getAxis() && candidate != edgeDir.getAxis()) {
                                axis = candidate;
                                break;
                            }
                        }
                        Geometry.Double3 vec = Geometry.vec(Geometry.face(axis, EnumFacing.AxisDirection.POSITIVE));
                        double pos = vertex.xyz.dot(vec);
                        return new Shaders.EdgeInterpolateFallback(face, edgeDir, pos);
                    }
                });
                return resolver.apply(quad, vertex);
            }
        };
    }
}
