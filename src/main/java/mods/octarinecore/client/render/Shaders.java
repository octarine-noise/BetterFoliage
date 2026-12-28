package mods.octarinecore.client.render;

import mods.octarinecore.common.Geometry;
import net.minecraft.util.EnumFacing;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiFunction;

public final class Shaders {

    private Shaders() {}

    public static final float defaultCornerDimming = 0.5f;
    public static final float defaultEdgeDimming = 0.8f;

    public static float diffuseMultiplier(EnumFacing face) {
        if (mods.betterfoliage.client.Hooks.isOptifinePresent) {
            try {
                Class<?> shaders = Class.forName("net.optifine.shaders.Shaders");
                Boolean oldLighting = (Boolean) shaders.getMethod("isOldLighting").invoke(null);
                if (oldLighting != null && !oldLighting) return 1.0f;
                Boolean packLoaded = (Boolean) shaders.getField("shaderPackLoaded").get(null);
                if (packLoaded != null && packLoaded) {
                    switch (face) {
                        case DOWN: return shaders.getField("blockLightLevel05").getFloat(null);
                        case UP: return 1.0f;
                        case NORTH:
                        case SOUTH: return shaders.getField("blockLightLevel08").getFloat(null);
                        default: return shaders.getField("blockLightLevel06").getFloat(null);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return ModelRenderer.ShadingContext.aoMultiplier(face);
    }

    public static Shading.CornerShaderFactory cornerAo(final EnumFacing.Axis fallbackAxis) {
        return new Shading.CornerShaderFactory() {
            @Override
            public Shading.Shader apply(EnumFacing face, EnumFacing dir1, EnumFacing dir2) {
                EnumFacing fallbackDir = null;
                for (EnumFacing facing : Arrays.asList(face, dir1, dir2)) {
                    if (facing.getAxis() == fallbackAxis) {
                        fallbackDir = facing;
                        break;
                    }
                }
                return new CornerSingleFallback(face, dir1, dir2, fallbackDir);
            }
        };
    }

    public static final Shading.CornerShaderFactory cornerFlat = new Shading.CornerShaderFactory() {
        @Override
        public Shading.Shader apply(EnumFacing face, EnumFacing dir1, EnumFacing dir2) {
            return new FaceFlat(face);
        }
    };

    public static final Shading.CornerShaderFactory cornerFlatDiffuse = new Shading.CornerShaderFactory() {
        @Override
        public Shading.Shader apply(EnumFacing face, EnumFacing dir1, EnumFacing dir2) {
            return new FaceFlatDiffuse(face);
        }
    };

    public static Shading.CornerShaderFactory cornerAoTri(final BiFunction<Shading.AoData, Shading.AoData, Shading.AoData> func) {
        return new Shading.CornerShaderFactory() {
            @Override
            public Shading.Shader apply(EnumFacing face, EnumFacing dir1, EnumFacing dir2) {
                return new CornerTri(face, dir1, dir2, func);
            }
        };
    }

    public static final Shading.CornerShaderFactory cornerAoMaxGreen = cornerAoTri(
        new BiFunction<Shading.AoData, Shading.AoData, Shading.AoData>() {
            @Override
            public Shading.AoData apply(Shading.AoData s1, Shading.AoData s2) {
                return s1.green > s2.green ? s1 : s2;
            }
        }
    );

    public static Shading.CornerShaderFactory cornerInterpolate(final EnumFacing.Axis edgeAxis, final float weight, final float dimming) {
        return new Shading.CornerShaderFactory() {
            @Override
            public Shading.Shader apply(EnumFacing dir1, EnumFacing dir2, EnumFacing dir3) {
                EnumFacing edgeDir = null;
                for (EnumFacing facing : Arrays.asList(dir1, dir2, dir3)) {
                    if (facing.getAxis() == edgeAxis) {
                        edgeDir = facing;
                        break;
                    }
                }
                List<EnumFacing> faceDirs = new java.util.ArrayList<EnumFacing>();
                for (EnumFacing facing : Arrays.asList(dir1, dir2, dir3)) {
                    if (facing.getAxis() != edgeAxis) faceDirs.add(facing);
                }
                return new CornerInterpolateDimming(faceDirs.get(0), faceDirs.get(1), edgeDir, weight, dimming);
            }
        };
    }

    public static class NoShader implements Shading.Shader {
        public static final NoShader INSTANCE = new NoShader();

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
        public final EnumFacing face;
        public final EnumFacing dir1;
        public final EnumFacing dir2;
        public final EnumFacing fallbackDir;
        public final float fallbackDimming;
        public final Geometry.Int3 offset;

        public CornerSingleFallback(EnumFacing face, EnumFacing dir1, EnumFacing dir2, EnumFacing fallbackDir) {
            this(face, dir1, dir2, fallbackDir, defaultCornerDimming);
        }

        public CornerSingleFallback(EnumFacing face, EnumFacing dir1, EnumFacing dir2, EnumFacing fallbackDir, float fallbackDimming) {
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
                AbstractBlockRenderingHandler.BlockData data = context.blockData(offset);
                Shading.shade(vertex, PixelFormat.brMul(data.brightness, fallbackDimming), PixelFormat.colorMul(data.color, fallbackDimming));
            }
        }

        @Override
        public Shading.Shader rotate(Geometry.Rotation rot) {
            return new CornerSingleFallback(
                Geometry.rotate(face, rot), Geometry.rotate(dir1, rot), Geometry.rotate(dir2, rot),
                Geometry.rotate(fallbackDir, rot), fallbackDimming
            );
        }
    }

    public static Shading.AoData accumulate(Shading.AoData v1, Shading.AoData v2, BiFunction<Shading.AoData, Shading.AoData, Shading.AoData> func) {
        boolean v1ok = v1 != null && v1.valid;
        boolean v2ok = v2 != null && v2.valid;
        if (v1ok && v2ok) return func.apply(v1, v2);
        if (v1ok) return v1;
        if (v2ok) return v2;
        return null;
    }

    public static class CornerTri implements Shading.Shader {
        public final EnumFacing face;
        public final EnumFacing dir1;
        public final EnumFacing dir2;
        public final BiFunction<Shading.AoData, Shading.AoData, Shading.AoData> func;

        public CornerTri(EnumFacing face, EnumFacing dir1, EnumFacing dir2, BiFunction<Shading.AoData, Shading.AoData, Shading.AoData> func) {
            this.face = face;
            this.dir1 = dir1;
            this.dir2 = dir2;
            this.func = func;
        }

        @Override
        public void shade(ModelRenderer.ShadingContext context, ModelRenderer.RenderVertex vertex) {
            Shading.AoData acc = accumulate(context.aoShading(face, dir1, dir2), context.aoShading(dir1, face, dir2), func);
            acc = accumulate(acc, context.aoShading(dir2, face, dir1), func);
            Shading.shade(vertex, acc != null ? acc : Shading.AoData.black);
        }

        @Override
        public Shading.Shader rotate(Geometry.Rotation rot) {
            return new CornerTri(Geometry.rotate(face, rot), Geometry.rotate(dir1, rot), Geometry.rotate(dir2, rot), func);
        }
    }

    public static class EdgeInterpolateFallback implements Shading.Shader {
        public final EnumFacing face;
        public final EnumFacing edgeDir;
        public final double pos;
        public final float fallbackDimming;
        public final Geometry.Int3 offset;
        public final EnumFacing.Axis edgeAxis;
        public final float weightN;
        public final float weightP;

        public EdgeInterpolateFallback(EnumFacing face, EnumFacing edgeDir, double pos) {
            this(face, edgeDir, pos, defaultEdgeDimming);
        }

        public EdgeInterpolateFallback(EnumFacing face, EnumFacing edgeDir, double pos, float fallbackDimming) {
            this.face = face;
            this.edgeDir = edgeDir;
            this.pos = pos;
            this.fallbackDimming = fallbackDimming;
            this.offset = new Geometry.Int3(edgeDir);
            EnumFacing.Axis found = null;
            for (EnumFacing.Axis axis : Geometry.axes) {
                if (axis != face.getAxis() && axis != edgeDir.getAxis()) {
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
            Shading.AoData shadingP = context.aoShading(face, edgeDir, Geometry.face(edgeAxis, EnumFacing.AxisDirection.POSITIVE));
            Shading.AoData shadingN = context.aoShading(face, edgeDir, Geometry.face(edgeAxis, EnumFacing.AxisDirection.NEGATIVE));
            if (!shadingP.valid && !shadingN.valid) {
                AbstractBlockRenderingHandler.BlockData data = context.blockData(offset);
                Shading.shade(vertex, PixelFormat.brMul(data.brightness, fallbackDimming), PixelFormat.colorMul(data.color, fallbackDimming));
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
        public final EnumFacing face1;
        public final EnumFacing face2;
        public final EnumFacing edgeDir;
        public final float weight;
        public final float dimming;
        public final float fallbackDimming;
        public final Geometry.Int3 offset;

        public CornerInterpolateDimming(EnumFacing face1, EnumFacing face2, EnumFacing edgeDir, float weight, float dimming) {
            this(face1, face2, edgeDir, weight, dimming, defaultCornerDimming);
        }

        public CornerInterpolateDimming(EnumFacing face1, EnumFacing face2, EnumFacing edgeDir, float weight, float dimming, float fallbackDimming) {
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
                AbstractBlockRenderingHandler.BlockData data = context.blockData(offset);
                Shading.shade(vertex, PixelFormat.brMul(data.brightness, fallbackDimming), PixelFormat.colorMul(data.color, fallbackDimming));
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
            return new CornerInterpolateDimming(
                Geometry.rotate(face1, rot), Geometry.rotate(face2, rot), Geometry.rotate(edgeDir, rot),
                weight, dimming, fallbackDimming
            );
        }
    }

    public static class FaceCenter implements Shading.Shader {
        public final EnumFacing face;

        public FaceCenter(EnumFacing face) {
            this.face = face;
        }

        @Override
        public void shade(ModelRenderer.ShadingContext context, ModelRenderer.RenderVertex vertex) {
            vertex.red = 0.0f;
            vertex.green = 0.0f;
            vertex.blue = 0.0f;
            int[] b = new int[4];
            List<mods.octarinecore.Utils.Pair<EnumFacing, EnumFacing>> corners = Geometry.faceCorners.get(face.ordinal()).asList;
            for (int idx = 0; idx < corners.size(); idx++) {
                mods.octarinecore.Utils.Pair<EnumFacing, EnumFacing> corner = corners.get(idx);
                Shading.AoData shading = context.aoShading(face, corner.first, corner.second);
                vertex.red += shading.red;
                vertex.green += shading.green;
                vertex.blue += shading.blue;
                b[idx] = shading.brightness;
            }
            vertex.red *= 0.25f;
            vertex.green *= 0.25f;
            vertex.blue *= 0.25f;
            vertex.brightness = PixelFormat.brSum(0.25f, b);
        }

        @Override
        public Shading.Shader rotate(Geometry.Rotation rot) {
            return new FaceCenter(Geometry.rotate(face, rot));
        }
    }

    public static class FaceFlat implements Shading.Shader {
        public final EnumFacing face;

        public FaceFlat(EnumFacing face) {
            this.face = face;
        }

        @Override
        public void shade(ModelRenderer.ShadingContext context, ModelRenderer.RenderVertex vertex) {
            int color = context.blockData(Geometry.Int3.zero).color;
            Shading.shade(vertex, context.blockData(Geometry.offset(face)).brightness, color);
        }

        @Override
        public Shading.Shader rotate(Geometry.Rotation rot) {
            return new FaceFlat(Geometry.rotate(face, rot));
        }
    }

    public static class FaceFlatDiffuse implements Shading.Shader {
        public final EnumFacing face;

        public FaceFlatDiffuse(EnumFacing face) {
            this.face = face;
        }

        @Override
        public void shade(ModelRenderer.ShadingContext context, ModelRenderer.RenderVertex vertex) {
            int color = context.blockData(Geometry.Int3.zero).color;
            float diffuse = Shaders.diffuseMultiplier(face);
            Shading.shade(vertex, context.blockData(Geometry.offset(face)).brightness, multiplyColor(color, diffuse));
        }

        @Override
        public Shading.Shader rotate(Geometry.Rotation rot) {
            return new FaceFlatDiffuse(Geometry.rotate(face, rot));
        }

        private static int multiplyColor(int color, float multiplier) {
            int r = Math.min(255, Math.round(((color >> 16) & 255) * multiplier));
            int g = Math.min(255, Math.round(((color >> 8) & 255) * multiplier));
            int b = Math.min(255, Math.round((color & 255) * multiplier));
            return (color & 0xFF000000) | (r << 16) | (g << 8) | b;
        }

    }

    public static class FlatOffset implements Shading.Shader {
        public final Geometry.Int3 offset;

        public FlatOffset(Geometry.Int3 offset) {
            this.offset = offset;
        }

        @Override
        public void shade(ModelRenderer.ShadingContext context, ModelRenderer.RenderVertex vertex) {
            AbstractBlockRenderingHandler.BlockData data = context.blockData(offset);
            vertex.brightness = data.brightness;
            vertex.setColor(data.color);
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
            vertex.brightness = context.blockData(offset).brightness;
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
