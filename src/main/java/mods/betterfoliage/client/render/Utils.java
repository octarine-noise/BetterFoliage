package mods.betterfoliage.client.render;

import mods.octarinecore.client.render.Geometry;
import mods.octarinecore.client.render.Model;
import mods.octarinecore.client.render.ModelRenderer;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

import static mods.octarinecore.Utils.PI2;
import static mods.octarinecore.Utils.pair;
import static mods.octarinecore.client.render.Geometry.times;
import static net.minecraftforge.common.util.ForgeDirection.DOWN;
import static net.minecraftforge.common.util.ForgeDirection.EAST;
import static net.minecraftforge.common.util.ForgeDirection.NORTH;
import static net.minecraftforge.common.util.ForgeDirection.SOUTH;
import static net.minecraftforge.common.util.ForgeDirection.UP;
import static net.minecraftforge.common.util.ForgeDirection.WEST;

public final class Utils {
    private Utils() {}

    public static final Geometry.Int3 up1 = new Geometry.Int3(pair(1, UP));
    public static final Geometry.Int3 up2 = new Geometry.Int3(pair(2, UP));
    public static final Geometry.Int3 down1 = new Geometry.Int3(pair(1, DOWN));
    public static final Geometry.Double3 snowOffset = times(UP, 0.0625);

    public static final Geometry.Rotation[] normalLeavesRot = new Geometry.Rotation[] { Geometry.Rotation.identity };
    public static final Geometry.Rotation[] denseLeavesRot = new Geometry.Rotation[] {
        Geometry.Rotation.identity,
        Geometry.Rotation.rot90[EAST.ordinal()],
        Geometry.Rotation.rot90[SOUTH.ordinal()]
    };

    public static final ModelRenderer.PostProcessLambda whitewash = (vertex, ctx, qi, q, vi, v) -> vertex.setGrey(1.4f);
    public static final ModelRenderer.PostProcessLambda greywash = (vertex, ctx, qi, q, vi, v) -> vertex.setGrey(1.0f);

    public static boolean isSnow(Block block) {
        Material material = block.getMaterial();
        return material == Material.snow || material == Material.craftedSnow;
    }

    public static List<Model.Quad> toCross(Model.Quad quad, ForgeDirection rotAxis, Function<Model.Quad, Model.Quad> trans) {
        List<Model.Quad> result = new ArrayList<Model.Quad>();
        for (int rotIdx = 0; rotIdx <= 3; rotIdx++) {
            result.add(trans.apply(
                quad.rotate(Geometry.Rotation.rot90[rotAxis.ordinal()].times(rotIdx)).mirrorUV(rotIdx > 1, false)
            ));
        }
        return result;
    }

    public static List<Model.Quad> toCross(Model.Quad quad, ForgeDirection rotAxis) {
        return toCross(quad, rotAxis, it -> it);
    }

    public static Geometry.Double3 xzDisk(int modelIdx) {
        double angle = PI2 * modelIdx / 64.0;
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

    public static void mix(Model model, Model first, Model second, Predicate<Integer> predicate) {
        for (int qi = 0; qi < first.quads.size(); qi++) {
            Model.Quad quad = first.quads.get(qi);
            Model.Quad otherQuad = second.quads.get(qi);
            new Model.Quad(
                predicate.test(0) ? otherQuad.v1.copy() : quad.v1.copy(),
                predicate.test(1) ? otherQuad.v2.copy() : quad.v2.copy(),
                predicate.test(2) ? otherQuad.v3.copy() : quad.v3.copy(),
                predicate.test(3) ? otherQuad.v4.copy() : quad.v4.copy()
            ).addTo(model);
        }
    }
}
