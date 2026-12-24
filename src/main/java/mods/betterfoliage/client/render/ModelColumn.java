package mods.betterfoliage.client.render;

import mods.betterfoliage.client.config.Config;
import mods.octarinecore.client.render.Geometry;
import mods.octarinecore.client.render.Model;
import mods.octarinecore.client.render.Shaders;

import java.util.function.Function;

import static mods.octarinecore.Utils.exchange;
import static mods.octarinecore.client.render.Shaders.cornerAo;
import static mods.octarinecore.client.render.Shaders.cornerFlat;
import static mods.octarinecore.client.render.Shaders.cornerInterpolate;
import static mods.octarinecore.client.render.Shading.faceOrientedAuto;
import static mods.octarinecore.client.render.Shading.faceOrientedInterpolate;
import static net.minecraftforge.common.util.ForgeDirection.EAST;
import static net.minecraftforge.common.util.ForgeDirection.SOUTH;
import static net.minecraftforge.common.util.ForgeDirection.UP;

public final class ModelColumn {
    private ModelColumn() {}

    /** Weight of the same-side AO values on the outer edges of the 45deg chamfered column faces. */
    public static final float chamferAffinity = 0.9f;

    /** Amount to shrink column extension bits to stop Z-fighting. */
    public static Geometry.Double3 zProtectionScale() {
        double zProtection = Config.roundLogs.zProtection.get();
        return new Geometry.Double3(zProtection, 1.0, zProtection);
    }

    public static void columnSide(Model model, double radius, double yBottom, double yTop) {
        columnSide(model, radius, yBottom, yTop, it -> it);
    }

    public static void columnSide(Model model, double radius, double yBottom, double yTop, Function<Model.Quad, Model.Quad> transform) {
        double halfRadius = radius * 0.5;
        float dimming = Config.roundLogs.dimming.get();

        transform.apply(
            model.verticalRectangle(0.0, 0.5, 0.5 - radius, 0.5, yBottom, yTop)
                .clampUV(0.0, 0.5 - radius, -0.5, 0.5)
                .setAoShader(faceOrientedInterpolate(SOUTH))
                .setAoShader(faceOrientedAuto(cornerAo(Geometry.Axis.Y), null), (v, vi) -> vi == 1 || vi == 2)
                .setFlatShader(new Shaders.FaceFlat(SOUTH))
        ).addTo(model);

        transform.apply(
            model.verticalRectangle(0.5 - radius, 0.5, 0.5 - halfRadius, 0.5 - halfRadius, yBottom, yTop)
                .clampUV(0.5 - radius, 0.5, -0.5, 0.5)
                .setAoShader(faceOrientedAuto(SOUTH, cornerInterpolate(Geometry.Axis.Y, chamferAffinity, dimming)))
                .setAoShader(
                    faceOrientedAuto(SOUTH, cornerInterpolate(Geometry.Axis.Y, 0.5f, dimming)),
                    (v, vi) -> vi == 1 || vi == 2
                )
                .setFlatShader(new Shaders.FaceFlat(SOUTH))
        ).addTo(model);

        transform.apply(
            model.verticalRectangle(0.5 - halfRadius, 0.5 - halfRadius, 0.5, 0.5 - radius, yBottom, yTop)
                .clampUV(-0.5, radius - 0.5, -0.5, 0.5)
                .setAoShader(faceOrientedAuto(EAST, cornerInterpolate(Geometry.Axis.Y, chamferAffinity, dimming)))
                .setAoShader(
                    faceOrientedAuto(EAST, cornerInterpolate(Geometry.Axis.Y, 0.5f, dimming)),
                    (v, vi) -> vi == 0 || vi == 3
                )
                .setFlatShader(new Shaders.FaceFlat(EAST))
        ).addTo(model);

        transform.apply(
            model.verticalRectangle(0.5, 0.5 - radius, 0.5, 0.0, yBottom, yTop)
                .clampUV(radius - 0.5, 0.0, -0.5, 0.5)
                .setAoShader(faceOrientedInterpolate(EAST))
                .setAoShader(faceOrientedAuto(cornerAo(Geometry.Axis.Y), null), (v, vi) -> vi == 0 || vi == 3)
                .setFlatShader(new Shaders.FaceFlat(EAST))
        ).addTo(model);

        exchange(model.quads, 1, 2);
    }

    /**
     * Create a model of the side of a square column quadrant.
     */
    public static void columnSideSquare(Model model, double yBottom, double yTop) {
        columnSideSquare(model, yBottom, yTop, it -> it);
    }

    public static void columnSideSquare(Model model, double yBottom, double yTop, Function<Model.Quad, Model.Quad> transform) {
        transform.apply(
            model.verticalRectangle(0.0, 0.5, 0.5, 0.5, yBottom, yTop)
                .clampUV(0.0, 0.5, -0.5, 0.5)
                .setAoShader(faceOrientedInterpolate(SOUTH))
                .setAoShader(faceOrientedAuto(cornerAo(Geometry.Axis.Y), null), (v, vi) -> vi == 1 || vi == 2)
                .setFlatShader(faceOrientedAuto(cornerFlat, null))
        ).addTo(model);

        transform.apply(
            model.verticalRectangle(0.5, 0.5, 0.5, 0.0, yBottom, yTop)
                .clampUV(-0.5, 0.0, -0.5, 0.5)
                .setAoShader(faceOrientedInterpolate(EAST))
                .setAoShader(faceOrientedAuto(cornerAo(Geometry.Axis.Y), null), (v, vi) -> vi == 0 || vi == 3)
                .setFlatShader(faceOrientedAuto(cornerFlat, null))
        ).addTo(model);
    }

    /**
     * Create a model of the top lid of a chamfered column quadrant.
     *
     * @param radius the chamfer radius
     */
    public static void columnLid(Model model, double radius) {
        columnLid(model, radius, it -> it);
    }

    public static void columnLid(Model model, double radius, Function<Model.Quad, Model.Quad> transform) {
        Model.Vertex v1 = new Model.Vertex(new Geometry.Double3(0.0, 0.5, 0.0), new Model.UV(0.0, 0.0));
        Model.Vertex v2 = new Model.Vertex(new Geometry.Double3(0.0, 0.5, 0.5), new Model.UV(0.0, 0.5));
        Model.Vertex v3 = new Model.Vertex(new Geometry.Double3(0.5 - radius, 0.5, 0.5), new Model.UV(0.5 - radius, 0.5));
        Model.Vertex v4 = new Model.Vertex(new Geometry.Double3(0.5 - radius * 0.5, 0.5, 0.5 - radius * 0.5), new Model.UV(0.5, 0.5));
        Model.Vertex v5 = new Model.Vertex(new Geometry.Double3(0.5, 0.5, 0.5 - radius), new Model.UV(0.5, 0.5 - radius));
        Model.Vertex v6 = new Model.Vertex(new Geometry.Double3(0.5, 0.5, 0.0), new Model.UV(0.5, 0.0));

        Model.Quad q1 = new Model.Quad(v1, v2, v3, v4)
            .setAoShader(faceOrientedAuto(UP, cornerAo(Geometry.Axis.Y)))
            .transformVI((vertex, idx) -> vertex.copyAo(
                idx == 0 ? new Shaders.FaceCenter(UP) :
                idx == 1 ? new Shaders.EdgeInterpolateFallback(UP, SOUTH, 0.0) :
                vertex.aoShader
            ));
        Model.Quad q2 = new Model.Quad(v1, v4, v5, v6)
            .setAoShader(faceOrientedAuto(UP, cornerAo(Geometry.Axis.Y)))
            .transformVI((vertex, idx) -> vertex.copyAo(
                idx == 0 ? new Shaders.FaceCenter(UP) :
                idx == 3 ? new Shaders.EdgeInterpolateFallback(UP, EAST, 0.0) :
                vertex.aoShader
            ));
        transform.apply(q1.setFlatShader(new Shaders.FaceFlat(UP))).addTo(model);
        transform.apply(q2.setFlatShader(new Shaders.FaceFlat(UP))).addTo(model);
    }

    /**
     * Create a model of the top lid of a square column quadrant.
     */
    public static void columnLidSquare(Model model) {
        columnLidSquare(model, it -> it);
    }

    public static void columnLidSquare(Model model, Function<Model.Quad, Model.Quad> transform) {
        transform.apply(
            model.horizontalRectangle(0.0, 0.0, 0.5, 0.5, 0.5)
                .transformVI((vertex, idx) -> vertex.copy(
                    new Model.UV(vertex.xyz.x, vertex.xyz.z),
                    idx == 0 ? new Shaders.FaceCenter(UP) :
                    idx == 1 ? new Shaders.EdgeInterpolateFallback(UP, SOUTH, 0.0) :
                    idx == 2 ? new Shaders.CornerSingleFallback(UP, SOUTH, EAST, UP) :
                    new Shaders.EdgeInterpolateFallback(UP, EAST, 0.0)
                ))
                .setFlatShader(new Shaders.FaceFlat(UP))
        ).addTo(model);
    }

    /**
     * Transform a chamfered side quadrant model of a column that extends from the top of the block.
     * (clamp UV coordinates, apply some scaling to avoid Z-fighting).
     *
     * @param size amount that the model extends from the top
     */
    public static Function<Model.Quad, Model.Quad> topExtension(final double size) {
        return q -> q.clampUV(-0.5, 0.5, 0.5 - size, 0.5).transformVI((vertex, idx) -> {
            if (idx < 2) return vertex;
            return vertex.copy(vertex.xyz.times(zProtectionScale()));
        });
    }

    /**
     * Transform a chamfered side quadrant model of a column that extends from the bottom of the block.
     * (clamp UV coordinates, apply some scaling to avoid Z-fighting).
     *
     * @param size amount that the model extends from the bottom
     */
    public static Function<Model.Quad, Model.Quad> bottomExtension(final double size) {
        return q -> q.clampUV(-0.5, 0.5, -0.5, -0.5 + size).transformVI((vertex, idx) -> {
            if (idx > 1) return vertex;
            return vertex.copy(vertex.xyz.times(zProtectionScale()));
        });
    }
}
