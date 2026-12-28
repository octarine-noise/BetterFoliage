package mods.octarinecore.client.render;

import mods.betterfoliage.loader.Refs;
import mods.octarinecore.common.Geometry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.EnumFacing;

import java.util.function.BiPredicate;
import java.util.function.Predicate;

import static net.minecraft.util.EnumFacing.EAST;
import static net.minecraft.util.EnumFacing.SOUTH;
import static net.minecraft.util.EnumFacing.UP;

public class ModelRenderer {

    public final ShadingContext shadingContext = new ShadingContext();

    public interface QuadIconResolver {
        TextureAtlasSprite apply(ShadingContext ctx, int quadIdx, Model.Quad quad);
    }

    public interface PostProcessLambda {
        void apply(RenderVertex vertex, ShadingContext ctx, int quadIdx, Model.Quad quad, int vertIdx, Model.Vertex vert);
    }

    /** Holds final vertex data before it goes to the Tessellator. */
    public final RenderVertex temp = new RenderVertex();

    public void render(
        BufferBuilder worldRenderer,
        Model model,
        Geometry.Rotation rot,
        Geometry.Double3 trans,
        boolean forceFlat,
        BiPredicate<Integer, Model.Quad> quadFilter,
        QuadIconResolver icon,
        PostProcessLambda postProcess
    ) {
        shadingContext.rotation = rot;
        shadingContext.aoEnabled = Minecraft.isAmbientOcclusionEnabled();

        ensureSpaceForQuads(worldRenderer, model.quads.size() + 1);

        for (int quadIdx = 0; quadIdx < model.quads.size(); quadIdx++) {
            Model.Quad quad = model.quads.get(quadIdx);
            if (quadFilter.test(quadIdx, quad)) {
                TextureAtlasSprite drawIcon = icon.apply(shadingContext, quadIdx, quad);
                if (drawIcon == null) {
                    drawIcon = Minecraft.getMinecraft().getTextureMapBlocks().getMissingSprite();
                }
                if (drawIcon != null) {
                    setQuadSprite(worldRenderer, drawIcon);

                    for (int vertIdx = 0; vertIdx < quad.verts.length; vertIdx++) {
                        Model.Vertex vert = quad.verts[vertIdx];
                        temp.init(vert).rotate(shadingContext.rotation).translate(trans);
                        Shading.Shader shader = (shadingContext.aoEnabled && !forceFlat) ? vert.aoShader : vert.flatShader;
                        shader.shade(shadingContext, temp);
                        postProcess.apply(temp, shadingContext, quadIdx, quad, vertIdx, vert);
                        AbstractBlockRenderingHandler.BlockContext block = AbstractBlockRenderingHandler.blockContext();
                        temp.brightness = mods.betterfoliage.client.Hooks.brightenRoundLogVertex(block.world, block.pos, temp.brightness);
                        temp.setIcon(drawIcon);

                        worldRenderer
                            .pos(temp.x, temp.y, temp.z)
                            .color(temp.red, temp.green, temp.blue, 1.0f)
                            .tex(temp.u, temp.v)
                            .lightmap(temp.brightness >> 16 & 65535, temp.brightness & 65535)
                            .endVertex();
                    }
                }
            }
        }
    }

    public void render(BufferBuilder worldRenderer, Model model, QuadIconResolver icon, PostProcessLambda postProcess) {
        render(worldRenderer, model, Geometry.Rotation.identity, AbstractBlockRenderingHandler.blockContext().blockCenter(),
            false, new BiPredicate<Integer, Model.Quad>() {
                @Override
                public boolean test(Integer idx, Model.Quad quad) {
                    return true;
                }
            }, icon, postProcess);
    }

    public void updateShading(Geometry.Int3 offset, Predicate<EnumFacing> predicate) {
        shadingContext.updateShading(offset, predicate);
    }

    private static Boolean quadSpriteAvailable;

    private static void setQuadSprite(BufferBuilder worldRenderer, TextureAtlasSprite drawIcon) {
        // OptiFine adds quadSprite; vanilla BufferBuilder does not have this field.
        if (Boolean.FALSE.equals(quadSpriteAvailable)) return;
        if (!mods.betterfoliage.client.Hooks.isOptifinePresent) {
            quadSpriteAvailable = Boolean.FALSE;
            return;
        }
        if (Refs.quadSprite.getElement() != null) {
            Refs.quadSprite.set(worldRenderer, drawIcon);
            quadSpriteAvailable = Boolean.TRUE;
            return;
        }
        quadSpriteAvailable = Boolean.FALSE;
    }

    public static void ensureSpaceForQuads(BufferBuilder self, int num) {
        self.getByteBuffer().position(self.getBufferSize());
        growBuffer(self, num * self.getVertexFormat().getSize());
    }

    private static void growBuffer(BufferBuilder self, int amount) {
        try {
            self.growBuffer(amount);
        } catch (Throwable e) {
            try {
                java.lang.reflect.Method method = BufferBuilder.class.getDeclaredMethod("growBuffer", int.class);
                method.setAccessible(true);
                method.invoke(self, amount);
            } catch (Throwable e2) {
                try {
                    java.lang.reflect.Method method = BufferBuilder.class.getDeclaredMethod("func_181670_b", int.class);
                    method.setAccessible(true);
                    method.invoke(self, amount);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public static final Predicate<EnumFacing> allFaces = new Predicate<EnumFacing>() {
        @Override
        public boolean test(EnumFacing facing) {
            return true;
        }
    };

    public static final Predicate<EnumFacing> topOnly = new Predicate<EnumFacing>() {
        @Override
        public boolean test(EnumFacing facing) {
            return facing == UP;
        }
    };

    public static final PostProcessLambda noPost = new PostProcessLambda() {
        @Override
        public void apply(RenderVertex vertex, ShadingContext ctx, int quadIdx, Model.Quad quad, int vertIdx, Model.Vertex vert) {
        }
    };

    public static class ShadingContext {
        public Geometry.Rotation rotation = Geometry.Rotation.identity;
        public boolean aoEnabled = Minecraft.isAmbientOcclusionEnabled();
        public final Shading.AoFaceData[] aoFaces = new Shading.AoFaceData[6];

        public ShadingContext() {
            for (int i = 0; i < 6; i++) aoFaces[i] = new Shading.AoFaceData(Geometry.forgeDirs[i]);
        }

        public static float aoMultiplier(EnumFacing self) {
            switch (self) {
                case UP: return 1.0f;
                case DOWN: return 0.5f;
                case NORTH:
                case SOUTH: return 0.8f;
                default: return 0.6f;
            }
        }

        public void updateShading(Geometry.Int3 offset, Predicate<EnumFacing> predicate) {
            for (EnumFacing facing : Geometry.forgeDirs) {
                if (predicate.test(facing)) aoFaces[facing.ordinal()].update(offset, false, Shaders.diffuseMultiplier(facing));
            }
        }

        public Shading.AoData aoShading(EnumFacing face, EnumFacing corner1, EnumFacing corner2) {
            return aoFaces[Geometry.rotate(face, rotation).ordinal()].get(
                Geometry.rotate(corner1, rotation), Geometry.rotate(corner2, rotation)
            );
        }

        public AbstractBlockRenderingHandler.BlockData blockData(Geometry.Int3 offset) {
            return AbstractBlockRenderingHandler.blockContext().blockData(offset.rotate(rotation));
        }
    }

    public static class RenderVertex {
        public double x = 0.0;
        public double y = 0.0;
        public double z = 0.0;
        public double u = 0.0;
        public double v = 0.0;
        public int brightness = 0;
        public float red = 0.0f;
        public float green = 0.0f;
        public float blue = 0.0f;
        public final int[] rawData = new int[7];

        public RenderVertex init(Model.Vertex vertex, Geometry.Rotation rot, Geometry.Double3 trans) {
            Geometry.Double3 result = vertex.xyz.rotate(rot).plus(trans);
            x = result.x;
            y = result.y;
            z = result.z;
            return this;
        }

        public RenderVertex init(Model.Vertex vertex) {
            x = vertex.xyz.x;
            y = vertex.xyz.y;
            z = vertex.xyz.z;
            u = vertex.uv.u;
            v = vertex.uv.v;
            return this;
        }

        public RenderVertex translate(Geometry.Double3 trans) {
            x += trans.x;
            y += trans.y;
            z += trans.z;
            return this;
        }

        public RenderVertex rotate(Geometry.Rotation rot) {
            if (rot == Geometry.Rotation.identity) return this;
            double rotX = rot.rotatedComponent(EAST, x, y, z);
            double rotY = rot.rotatedComponent(UP, x, y, z);
            double rotZ = rot.rotatedComponent(SOUTH, x, y, z);
            x = rotX;
            y = rotY;
            z = rotZ;
            return this;
        }

        public RenderVertex rotateUV(int n) {
            switch (n % 4) {
                case 1: {
                    double t = v;
                    v = -u;
                    u = t;
                    return this;
                }
                case 2: {
                    u = -u;
                    v = -v;
                    return this;
                }
                case 3: {
                    double t = -v;
                    v = u;
                    u = t;
                    return this;
                }
                default:
                    return this;
            }
        }

        public void mirrorUV(boolean mirrorU, boolean mirrorV) {
            if (mirrorU) u = -u;
            if (mirrorV) v = -v;
        }

        public RenderVertex setIcon(TextureAtlasSprite icon) {
            u = (icon.getMaxU() - icon.getMinU()) * (u + 0.5) + icon.getMinU();
            v = (icon.getMaxV() - icon.getMinV()) * (v + 0.5) + icon.getMinV();
            return this;
        }

        public void setGrey(float level) {
            float grey = Math.min((red + green + blue) * 0.333f * level, 1.0f);
            red = grey;
            green = grey;
            blue = grey;
        }

        public void multiplyColor(int color) {
            red *= ((color >> 16) & 255) / 256.0f;
            green *= ((color >> 8) & 255) / 256.0f;
            blue *= (color & 255) / 256.0f;
        }

        public void setColor(int color) {
            red = ((color >> 16) & 255) / 256.0f;
            green = ((color >> 8) & 255) / 256.0f;
            blue = (color & 255) / 256.0f;
        }
    }
}
