package mods.octarinecore.client.render;

import net.minecraftforge.common.util.ForgeDirection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiFunction;

import static mods.octarinecore.Utils.pair;
import static mods.octarinecore.client.render.Geometry.axis;
import static mods.octarinecore.client.render.Geometry.face;
import static mods.octarinecore.client.render.Geometry.faceCorners;
import static mods.octarinecore.client.render.Geometry.offset;
import static mods.octarinecore.client.render.PixelFormat.brMul;
import static mods.octarinecore.client.render.PixelFormat.brSum;
import static mods.octarinecore.client.render.PixelFormat.colorMul;

public final class Shaders {
    private Shaders() {}

    public static final float defaultCornerDimming = 0.5f;
    public static final float defaultEdgeDimming = 0.8f;

    public static Shading.CornerShaderFactory cornerAo(Geometry.Axis fallbackAxis) {
        return (face, dir1, dir2) -> {
            ForgeDirection fallbackDir = null;
            for (ForgeDirection dir : Arrays.asList(face, dir1, dir2)) {
                if (axis(dir) == fallbackAxis) {
                    fallbackDir = dir;
                    break;
                }
            }
            return new CornerSingleFallback(face, dir1, dir2, fallbackDir);
        };
    }

    public static final Shading.CornerShaderFactory cornerFlat = (face, dir1, dir2) -> new FaceFlat(face);

    public static Shading.CornerShaderFactory cornerAoTri(BiFunction<Shading.AoData, Shading.AoData, Shading.AoData> func) {
        return (face, dir1, dir2) -> new CornerTri(face, dir1, dir2, func);
    }

    public static final Shading.CornerShaderFactory cornerAoMaxGreen = cornerAoTri((s1, s2) -> s1.green > s2.green ? s1 : s2);

    public static Shading.CornerShaderFactory cornerInterpolate(Geometry.Axis edgeAxis, float weight, float dimming) {
        return (dir1, dir2, dir3) -> {
            List<ForgeDirection> dirs = Arrays.asList(dir1, dir2, dir3);
            ForgeDirection edgeDir = null;
            List<ForgeDirection> faceDirs = new ArrayList<ForgeDirection>();
            for (ForgeDirection dir : dirs) {
                if (axis(dir) == edgeAxis) edgeDir = dir;
                else faceDirs.add(dir);
            }
            return new CornerInterpolateDimming(faceDirs.get(0), faceDirs.get(1), edgeDir, weight, dimming);
        };
    }

    public static Shading.AoData accumulate(Shading.AoData v1, Shading.AoData v2, BiFunction<Shading.AoData, Shading.AoData, Shading.AoData> func) {
        boolean v1ok = v1 != null && v1.valid;
        boolean v2ok = v2 != null && v2.valid;
        if (v1ok && v2ok) return func.apply(v1, v2);
        if (v1ok) return v1;
        if (v2ok) return v2;
        return null;
    }

    public static class NoShader implements Shading.Shader {
        public static final NoShader INSTANCE = new NoShader();

        private NoShader() {}

        @Override
        public void shade(ModelRenderer.ShadingContext context, ModelRenderer.RenderVertex vertex) {
            Shading.shade(vertex, Shading.AoData.black);
        }

        @Override
        public Shading.Shader rotate(Geometry.Rotation rot) {
            return this;
        }
    }

    public static class CornerSingleFallback implements Shading.Shader {
        public final ForgeDirection face;
        public final ForgeDirection dir1;
        public final ForgeDirection dir2;
        public final ForgeDirection fallbackDir;
        public final float fallbackDimming;
        public final Geometry.Int3 offset;

        public CornerSingleFallback(ForgeDirection face, ForgeDirection dir1, ForgeDirection dir2, ForgeDirection fallbackDir) {
            this(face, dir1, dir2, fallbackDir, defaultCornerDimming);
        }

        public CornerSingleFallback(ForgeDirection face, ForgeDirection dir1, ForgeDirection dir2, ForgeDirection fallbackDir, float fallbackDimming) {
            this.face = face;
            this.dir1 = dir1;
            this.dir2 = dir2;
            this.fallbackDir = fallbackDir;
            this.fallbackDimming = fallbackDimming;
            this.offset = new Geometry.Int3(fallbackDir);
        }

        @Override
        public void shade(ModelRenderer.ShadingContext context, ModelRenderer.RenderVertex vertex) {
            Shading.AoData shading = context.aoShading(face, dir1, dir2);
            if (shading.valid) {
                Shading.shade(vertex, shading);
            } else {
                Shading.shade(vertex, brMul(context.blockBrightness(offset), fallbackDimming), colorMul(context.blockColor(offset), fallbackDimming));
            }
        }

        @Override
        public Shading.Shader rotate(Geometry.Rotation rot) {
            return new CornerSingleFallback(Geometry.rotate(face, rot), Geometry.rotate(dir1, rot), Geometry.rotate(dir2, rot), Geometry.rotate(fallbackDir, rot), fallbackDimming);
        }
    }

    public static class CornerTri implements Shading.Shader {
        public final ForgeDirection face;
        public final ForgeDirection dir1;
        public final ForgeDirection dir2;
        public final BiFunction<Shading.AoData, Shading.AoData, Shading.AoData> func;

        public CornerTri(ForgeDirection face, ForgeDirection dir1, ForgeDirection dir2, BiFunction<Shading.AoData, Shading.AoData, Shading.AoData> func) {
            this.face = face;
            this.dir1 = dir1;
            this.dir2 = dir2;
            this.func = func;
        }

        @Override
        public void shade(ModelRenderer.ShadingContext context, ModelRenderer.RenderVertex vertex) {
            Shading.AoData acc = accumulate(
                context.aoShading(face, dir1, dir2),
                context.aoShading(dir1, face, dir2),
                func
            );
            acc = accumulate(
                acc,
                context.aoShading(dir2, face, dir1),
                func
            );
            Shading.shade(vertex, acc != null ? acc : Shading.AoData.black);
        }

        @Override
        public Shading.Shader rotate(Geometry.Rotation rot) {
            return new CornerTri(Geometry.rotate(face, rot), Geometry.rotate(dir1, rot), Geometry.rotate(dir2, rot), func);
        }
    }

    public static class EdgeInterpolateFallback implements Shading.Shader {
        public final ForgeDirection face;
        public final ForgeDirection edgeDir;
        public final double pos;
        public final float fallbackDimming;
        public final Geometry.Int3 offset;
        public final Geometry.Axis edgeAxis;
        public final float weightN;
        public final float weightP;

        public EdgeInterpolateFallback(ForgeDirection face, ForgeDirection edgeDir, double pos) {
            this(face, edgeDir, pos, defaultEdgeDimming);
        }

        public EdgeInterpolateFallback(ForgeDirection face, ForgeDirection edgeDir, double pos, float fallbackDimming) {
            this.face = face;
            this.edgeDir = edgeDir;
            this.pos = pos;
            this.fallbackDimming = fallbackDimming;
            this.offset = new Geometry.Int3(edgeDir);
            Geometry.Axis found = null;
            for (Geometry.Axis axis : Geometry.axes) {
                if (axis != axis(face) && axis != axis(edgeDir)) {
                    found = axis;
                    break;
                }
            }
            this.edgeAxis = found;
            this.weightN = (float) (0.5 - pos);
            this.weightP = (float) (0.5 + pos);
        }

        @Override
        public void shade(ModelRenderer.ShadingContext context, ModelRenderer.RenderVertex vertex) {
            Shading.AoData shadingP = context.aoShading(face, edgeDir, face(pair(edgeAxis, Geometry.Dir.P)));
            Shading.AoData shadingN = context.aoShading(face, edgeDir, face(pair(edgeAxis, Geometry.Dir.N)));
            if (!shadingP.valid && !shadingN.valid) {
                Shading.shade(vertex, brMul(context.blockBrightness(offset), fallbackDimming), colorMul(context.blockColor(offset), fallbackDimming));
                return;
            }
            if (!shadingP.valid) {
                Shading.shade(vertex, shadingN);
                return;
            }
            if (!shadingN.valid) {
                Shading.shade(vertex, shadingP);
                return;
            }
            Shading.shade(vertex, shadingP, shadingN, weightP, weightN);
        }

        @Override
        public Shading.Shader rotate(Geometry.Rotation rot) {
            return new EdgeInterpolateFallback(Geometry.rotate(face, rot), Geometry.rotate(edgeDir, rot), pos);
        }
    }

    public static class CornerInterpolateDimming implements Shading.Shader {
        public final ForgeDirection face1;
        public final ForgeDirection face2;
        public final ForgeDirection edgeDir;
        public final float weight;
        public final float dimming;
        public final float fallbackDimming;
        public final Geometry.Int3 offset;

        public CornerInterpolateDimming(ForgeDirection face1, ForgeDirection face2, ForgeDirection edgeDir, float weight, float dimming) {
            this(face1, face2, edgeDir, weight, dimming, defaultCornerDimming);
        }

        public CornerInterpolateDimming(ForgeDirection face1, ForgeDirection face2, ForgeDirection edgeDir, float weight, float dimming, float fallbackDimming) {
            this.face1 = face1;
            this.face2 = face2;
            this.edgeDir = edgeDir;
            this.weight = weight;
            this.dimming = dimming;
            this.fallbackDimming = fallbackDimming;
            this.offset = new Geometry.Int3(edgeDir);
        }

        @Override
        public void shade(ModelRenderer.ShadingContext context, ModelRenderer.RenderVertex vertex) {
            Shading.AoData shading1 = context.aoShading(face1, edgeDir, face2);
            Shading.AoData shading2 = context.aoShading(face2, edgeDir, face1);
            float weight1 = weight;
            float weight2 = 1.0f - weight;
            if (!shading1.valid && !shading2.valid) {
                Shading.shade(vertex, brMul(context.blockBrightness(offset), fallbackDimming), colorMul(context.blockColor(offset), fallbackDimming));
                return;
            }
            if (!shading1.valid) {
                shading1 = shading2;
                weight1 *= dimming;
            }
            if (!shading2.valid) {
                shading2 = shading1;
                weight2 *= dimming;
            }
            Shading.shade(vertex, shading1, shading2, weight1, weight2);
        }

        @Override
        public Shading.Shader rotate(Geometry.Rotation rot) {
            return new CornerInterpolateDimming(Geometry.rotate(face1, rot), Geometry.rotate(face2, rot), Geometry.rotate(edgeDir, rot), weight, dimming, fallbackDimming);
        }
    }

    public static class FaceCenter implements Shading.Shader {
        public final ForgeDirection face;

        public FaceCenter(ForgeDirection face) {
            this.face = face;
        }

        @Override
        public void shade(ModelRenderer.ShadingContext context, ModelRenderer.RenderVertex vertex) {
            vertex.red = 0.0f;
            vertex.green = 0.0f;
            vertex.blue = 0.0f;
            int[] b = new int[4];
            List<mods.octarinecore.Utils.Pair<ForgeDirection, ForgeDirection>> corners = faceCorners.get(face.ordinal()).asList;
            for (int idx = 0; idx < corners.size(); idx++) {
                mods.octarinecore.Utils.Pair<ForgeDirection, ForgeDirection> corner = corners.get(idx);
                Shading.AoData shading = context.aoShading(face, corner.first, corner.second);
                vertex.red += shading.red;
                vertex.green += shading.green;
                vertex.blue += shading.blue;
                b[idx] = shading.brightness;
            }
            vertex.red *= 0.25f;
            vertex.green *= 0.25f;
            vertex.blue *= 0.25f;
            vertex.brightness = brSum(0.25f, b);
        }

        @Override
        public Shading.Shader rotate(Geometry.Rotation rot) {
            return new FaceCenter(Geometry.rotate(face, rot));
        }
    }

    public static class FaceFlat implements Shading.Shader {
        public final ForgeDirection face;

        public FaceFlat(ForgeDirection face) {
            this.face = face;
        }

        @Override
        public void shade(ModelRenderer.ShadingContext context, ModelRenderer.RenderVertex vertex) {
            int color = context.blockColor(Geometry.Int3.zero);
            Shading.shade(vertex, context.blockBrightness(offset(face)), color);
        }

        @Override
        public Shading.Shader rotate(Geometry.Rotation rot) {
            return new FaceFlat(Geometry.rotate(face, rot));
        }
    }

    public static class FlatOffset implements Shading.Shader {
        public final Geometry.Int3 offset;

        public FlatOffset(Geometry.Int3 offset) {
            this.offset = offset;
        }

        @Override
        public void shade(ModelRenderer.ShadingContext context, ModelRenderer.RenderVertex vertex) {
            vertex.brightness = context.blockBrightness(offset);
            vertex.setColor(context.blockColor(offset));
        }

        @Override
        public Shading.Shader rotate(Geometry.Rotation rot) {
            return this;
        }
    }

    public static class FlatOffsetNoColor implements Shading.Shader {
        public final Geometry.Int3 offset;

        public FlatOffsetNoColor(Geometry.Int3 offset) {
            this.offset = offset;
        }

        @Override
        public void shade(ModelRenderer.ShadingContext context, ModelRenderer.RenderVertex vertex) {
            vertex.brightness = context.blockBrightness(offset);
            vertex.red = 1.0f;
            vertex.green = 1.0f;
            vertex.blue = 1.0f;
        }

        @Override
        public Shading.Shader rotate(Geometry.Rotation rot) {
            return this;
        }
    }
}
