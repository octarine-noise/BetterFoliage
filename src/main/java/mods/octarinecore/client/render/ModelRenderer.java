package mods.octarinecore.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.function.BiPredicate;
import java.util.function.Function;

import static mods.octarinecore.client.render.AbstractBlockRenderingHandler.blockContext;
import static mods.octarinecore.client.render.AbstractBlockRenderingHandler.renderBlocks;
import static net.minecraftforge.common.util.ForgeDirection.EAST;
import static net.minecraftforge.common.util.ForgeDirection.SOUTH;
import static net.minecraftforge.common.util.ForgeDirection.UP;

public class ModelRenderer {

    public interface QuadIconResolver {
        IIcon apply(ShadingContext ctx, int quadIdx, Model.Quad quad);
    }

    public interface PostProcessLambda {
        void apply(RenderVertex vertex, ShadingContext ctx, int qi, Model.Quad q, int vi, Model.Vertex v);
    }

    public interface QuadFilter {
        boolean test(int quadIdx, Model.Quad quad);
    }

    public interface RotateUV {
        int apply(Model.Quad quad);
    }

    public static final PostProcessLambda noPost = (vertex, ctx, qi, q, vi, v) -> {};

    public final ShadingContext context = new ShadingContext();
    public final RenderVertex temp = new RenderVertex();

    public Geometry.Rotation rotation() {
        return context.rotation;
    }

    public boolean aoEnabled() {
        return context.aoEnabled;
    }

    public void render(
        Model model,
        Geometry.Rotation rot,
        Geometry.Double3 trans,
        boolean forceFlat,
        BiPredicate<Integer, Model.Quad> quadFilter,
        QuadIconResolver icon,
        Function<Model.Quad, Integer> rotateUV,
        PostProcessLambda postProcess
    ) {
        context.rotation = rot;
        context.aoEnabled = Minecraft.isAmbientOcclusionEnabled();

        for (int quadIdx = 0; quadIdx < model.quads.size(); quadIdx++) {
            Model.Quad quad = model.quads.get(quadIdx);
            if (quadFilter.test(quadIdx, quad)) {
                IIcon drawIcon = icon.apply(context, quadIdx, quad);
                int uvRot = rotateUV.apply(quad);
                for (int vertIdx = 0; vertIdx < quad.verts.length; vertIdx++) {
                    Model.Vertex vert = quad.verts[vertIdx];
                    temp.init(vert);
                    temp.rotate(context.rotation).translate(trans).rotateUV(uvRot).setIcon(drawIcon);
                    Shading.Shader shader = context.aoEnabled && !forceFlat ? vert.aoShader : vert.flatShader;
                    shader.shade(context, temp);
                    postProcess.apply(temp, context, quadIdx, quad, vertIdx, vert);
                    mods.octarinecore.client.render.AbstractBlockRenderingHandler.BlockContext block = blockContext();
                    temp.brightness = mods.betterfoliage.client.Hooks.brightenRoundLogVertex(block.world, block.x, block.y, block.z, temp.brightness);
                    Tessellator tessellator = Tessellator.instance;
                    tessellator.setBrightness(temp.brightness);
                    tessellator.setColorOpaque_F(temp.red, temp.green, temp.blue);
                    tessellator.addVertexWithUV(temp.x, temp.y, temp.z, temp.u, temp.v);
                }
            }
        }
    }

    public void render(Model model, QuadIconResolver icon, Function<Model.Quad, Integer> rotateUV, PostProcessLambda postProcess) {
        render(model, Geometry.Rotation.identity, blockContext().blockCenter(), false, (qi, q) -> true, icon, rotateUV, postProcess);
    }

    public void render(Model model, Geometry.Rotation rot, QuadIconResolver icon, Function<Model.Quad, Integer> rotateUV, PostProcessLambda postProcess) {
        render(model, rot, blockContext().blockCenter(), false, (qi, q) -> true, icon, rotateUV, postProcess);
    }

    public void render(Model model, Geometry.Rotation rot, Geometry.Double3 trans, QuadIconResolver icon, Function<Model.Quad, Integer> rotateUV, PostProcessLambda postProcess) {
        render(model, rot, trans, false, (qi, q) -> true, icon, rotateUV, postProcess);
    }

    public void render(Model model, Geometry.Rotation rot, boolean forceFlat, QuadIconResolver icon, Function<Model.Quad, Integer> rotateUV, PostProcessLambda postProcess) {
        render(model, rot, blockContext().blockCenter(), forceFlat, (qi, q) -> true, icon, rotateUV, postProcess);
    }

    public void render(Model model, Geometry.Rotation rot, Geometry.Double3 trans, boolean forceFlat, QuadIconResolver icon, Function<Model.Quad, Integer> rotateUV, PostProcessLambda postProcess) {
        render(model, rot, trans, forceFlat, (qi, q) -> true, icon, rotateUV, postProcess);
    }

    public void render(Model model, BiPredicate<Integer, Model.Quad> quadFilter, QuadIconResolver icon, Function<Model.Quad, Integer> rotateUV, PostProcessLambda postProcess) {
        render(model, Geometry.Rotation.identity, blockContext().blockCenter(), false, quadFilter, icon, rotateUV, postProcess);
    }

    public static class ShadingContext {
        public Geometry.Rotation rotation = Geometry.Rotation.identity;
        public boolean aoEnabled = Minecraft.isAmbientOcclusionEnabled();

        public Shading.AoData aoShading(ForgeDirection face, ForgeDirection corner1, ForgeDirection corner2) {
            return renderBlocks().capture.aoShading(Geometry.rotate(face, rotation), Geometry.rotate(corner1, rotation), Geometry.rotate(corner2, rotation));
        }

        public int blockColor(Geometry.Int3 offset) {
            return blockContext().blockColor(offset.rotate(rotation));
        }

        public int blockBrightness(Geometry.Int3 offset) {
            return blockContext().blockBrightness(offset.rotate(rotation));
        }

        public IIcon icon(ForgeDirection face) {
            return blockContext().icon(Geometry.rotate(face, rotation));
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

        public RenderVertex setIcon(IIcon icon) {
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
