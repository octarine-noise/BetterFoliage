package mods.betterfoliage.client.render;

import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Model;
import mods.octarinecore.client.render.ModelRenderer;
import mods.octarinecore.common.Geometry;
import mods.betterfoliage.client.config.Config;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

import static net.minecraft.util.EnumFacing.DOWN;
import static net.minecraft.util.EnumFacing.EAST;
import static net.minecraft.util.EnumFacing.NORTH;
import static net.minecraft.util.EnumFacing.SOUTH;
import static net.minecraft.util.EnumFacing.UP;
import static net.minecraft.util.EnumFacing.WEST;

public final class Utils {

    private Utils() {}

    public static final Geometry.Int3 up1 = new Geometry.Int3(mods.octarinecore.Utils.Pair.of(1, UP));
    public static final Geometry.Int3 up2 = new Geometry.Int3(mods.octarinecore.Utils.Pair.of(2, UP));
    public static final Geometry.Int3 down1 = new Geometry.Int3(mods.octarinecore.Utils.Pair.of(1, DOWN));
    public static final Geometry.Double3 snowOffset = Geometry.times(UP, 0.0625);

    public static final Geometry.Rotation[] normalLeavesRot = new Geometry.Rotation[] { Geometry.Rotation.identity };
    public static final Geometry.Rotation[] denseLeavesRot = new Geometry.Rotation[] {
        Geometry.Rotation.identity,
        Geometry.Rotation.rot90[EAST.ordinal()],
        Geometry.Rotation.rot90[SOUTH.ordinal()]
    };

    public static final ModelRenderer.PostProcessLambda whitewash = new ModelRenderer.PostProcessLambda() {
        @Override
        public void apply(ModelRenderer.RenderVertex vertex, ModelRenderer.ShadingContext ctx, int quadIdx, Model.Quad quad, int vertIdx, Model.Vertex vert) {
            vertex.setGrey(1.4f);
        }
    };

    public static final ModelRenderer.PostProcessLambda greywash = new ModelRenderer.PostProcessLambda() {
        @Override
        public void apply(ModelRenderer.RenderVertex vertex, ModelRenderer.ShadingContext ctx, int quadIdx, Model.Quad quad, int vertIdx, Model.Vertex vert) {
            vertex.setGrey(1.0f);
        }
    };

    public static boolean isSnow(IBlockState self) {
        Material material = self.getMaterial();
        return material == Material.SNOW || material == Material.CRAFTED_SNOW;
    }

    public static boolean isDirt(Block block) {
        return block == Blocks.DIRT
            || Config.INSTANCE.blocks.dirt.matchesClass(block)
            || mods.betterfoliage.client.integration.TFCIntegration.isDirt(block);
    }

    public static boolean isGrass(Block block) {
        return block == Blocks.GRASS || Config.INSTANCE.blocks.grassClasses.matchesClass(block);
    }

    public static List<Model.Quad> toCross(Model.Quad self, EnumFacing rotAxis, Function<Model.Quad, Model.Quad> trans) {
        List<Model.Quad> result = new ArrayList<Model.Quad>();
        for (int rotIdx = 0; rotIdx <= 3; rotIdx++) {
            result.add(trans.apply(self.rotate(Geometry.Rotation.rot90[rotAxis.ordinal()].times(rotIdx)).mirrorUV(rotIdx > 1, false)));
        }
        return result;
    }

    public static List<Model.Quad> toCross(Model.Quad self, EnumFacing rotAxis) {
        return toCross(self, rotAxis, new Function<Model.Quad, Model.Quad>() {
            @Override
            public Model.Quad apply(Model.Quad quad) {
                return quad;
            }
        });
    }

    public static Geometry.Double3 xzDisk(int modelIdx) {
        double angle = mods.octarinecore.Utils.PI2 * modelIdx / 64.0;
        return new Geometry.Double3(Math.cos(angle), 0.0, Math.sin(angle));
    }

    public static final Geometry.Rotation[] rotationFromUp = new Geometry.Rotation[] {
        Geometry.Rotation.rot90[EAST.ordinal()].times(2),
        Geometry.Rotation.identity,
        Geometry.Rotation.rot90[WEST.ordinal()],
        Geometry.Rotation.rot90[EAST.ordinal()],
        Geometry.Rotation.rot90[SOUTH.ordinal()],
        Geometry.Rotation.rot90[NORTH.ordinal()]
    };

    public static void mix(Model self, Model first, Model second, Predicate<Integer> predicate) {
        for (int qi = 0; qi < first.quads.size(); qi++) {
            Model.Quad quad = first.quads.get(qi);
            Model.Quad otherQuad = second.quads.get(qi);
            self.add(new Model.Quad(
                predicate.test(0) ? otherQuad.v1.copy() : quad.v1.copy(),
                predicate.test(1) ? otherQuad.v2.copy() : quad.v2.copy(),
                predicate.test(2) ? otherQuad.v3.copy() : quad.v3.copy(),
                predicate.test(3) ? otherQuad.v4.copy() : quad.v4.copy()
            ));
        }
    }

    public static boolean isCutout(BlockRenderLayer self) {
        return self == BlockRenderLayer.CUTOUT || self == BlockRenderLayer.CUTOUT_MIPPED;
    }

    public static boolean canRenderInLayer(IBlockState self, BlockRenderLayer layer) {
        return self.getBlock().canRenderInLayer(self, layer);
    }

    public static boolean canRenderInCutout(IBlockState self) {
        return self.getBlock().canRenderInLayer(self, BlockRenderLayer.CUTOUT)
            || self.getBlock().canRenderInLayer(self, BlockRenderLayer.CUTOUT_MIPPED);
    }
}
