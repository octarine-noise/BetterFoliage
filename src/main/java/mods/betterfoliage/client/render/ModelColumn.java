package mods.betterfoliage.client.render;

import mods.betterfoliage.client.config.Config;
import mods.octarinecore.Utils;
import mods.octarinecore.client.render.Model;
import mods.octarinecore.client.render.Shaders;
import mods.octarinecore.client.render.Shading;
import mods.octarinecore.common.Geometry;
import net.minecraft.util.EnumFacing;

import java.util.Arrays;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Function;

import static net.minecraft.util.EnumFacing.EAST;
import static net.minecraft.util.EnumFacing.SOUTH;
import static net.minecraft.util.EnumFacing.UP;

public final class ModelColumn {

    private ModelColumn() {}

    public static final float chamferAffinity = 0.9f;

    public static Geometry.Double3 zProtectionScale() {
        return new Geometry.Double3(Config.INSTANCE.roundLogs.zProtection.get(), 1.0, Config.INSTANCE.roundLogs.zProtection.get());
    }

    public static void columnSide(final Model model, double radius, double yBottom, double yTop) {
        columnSide(model, radius, yBottom, yTop, new Function<Model.Quad, Model.Quad>() {
            @Override
            public Model.Quad apply(Model.Quad quad) {
                return quad;
            }
        });
    }

    public static void columnSide(Model model, double radius, double yBottom, double yTop, Function<Model.Quad, Model.Quad> transform) {
        double halfRadius = radius * 0.5;
        Model.Quad q1 = model.verticalRectangle(0.0, 0.5, 0.5 - radius, 0.5, yBottom, yTop)
            .clampUV(0.0, 0.5 - radius, -0.5, 0.5)
            .setAoShader(Shading.faceOrientedInterpolate(SOUTH))
            .setAoShader(Shading.faceOrientedAuto(null, Shaders.cornerAo(EnumFacing.Axis.Y), null), new BiPredicate<Model.Vertex, Integer>() {
                @Override
                public boolean test(Model.Vertex v, Integer vi) {
                    return vi == 1 || vi == 2;
                }
            });
        Model.Quad q2 = model.verticalRectangle(0.5 - radius, 0.5, 0.5 - halfRadius, 0.5 - halfRadius, yBottom, yTop)
            .clampUVMinU(0.5 - radius)
            .setAoShader(Shading.faceOrientedAuto(SOUTH, Shaders.cornerInterpolate(EnumFacing.Axis.Y, chamferAffinity, Config.INSTANCE.roundLogs.dimming.get()), null))
            .setAoShader(Shading.faceOrientedAuto(SOUTH, Shaders.cornerInterpolate(EnumFacing.Axis.Y, 0.5f, Config.INSTANCE.roundLogs.dimming.get()), null),
                new BiPredicate<Model.Vertex, Integer>() {
                    @Override
                    public boolean test(Model.Vertex v, Integer vi) {
                        return vi == 1 || vi == 2;
                    }
                });
        for (Model.Quad quad : Arrays.asList(q1, q2)) {
            model.add(transform.apply(quad.setFlatShader(new Shaders.FaceFlat(SOUTH))));
        }

        Model.Quad q3 = model.verticalRectangle(0.5 - halfRadius, 0.5 - halfRadius, 0.5, 0.5 - radius, yBottom, yTop)
            .clampUVMaxU(radius - 0.5)
            .setAoShader(Shading.faceOrientedAuto(EAST, Shaders.cornerInterpolate(EnumFacing.Axis.Y, chamferAffinity, Config.INSTANCE.roundLogs.dimming.get()), null))
            .setAoShader(Shading.faceOrientedAuto(EAST, Shaders.cornerInterpolate(EnumFacing.Axis.Y, 0.5f, Config.INSTANCE.roundLogs.dimming.get()), null),
                new BiPredicate<Model.Vertex, Integer>() {
                    @Override
                    public boolean test(Model.Vertex v, Integer vi) {
                        return vi == 0 || vi == 3;
                    }
                });
        Model.Quad q4 = model.verticalRectangle(0.5, 0.5 - radius, 0.5, 0.0, yBottom, yTop)
            .clampUV(radius - 0.5, 0.0, -0.5, 0.5)
            .setAoShader(Shading.faceOrientedInterpolate(EAST))
            .setAoShader(Shading.faceOrientedAuto(null, Shaders.cornerAo(EnumFacing.Axis.Y), null), new BiPredicate<Model.Vertex, Integer>() {
                @Override
                public boolean test(Model.Vertex v, Integer vi) {
                    return vi == 0 || vi == 3;
                }
            });
        for (Model.Quad quad : Arrays.asList(q3, q4)) {
            model.add(transform.apply(quad.setFlatShader(new Shaders.FaceFlat(EAST))));
        }

        Utils.exchange(model.quads, 1, 2);
    }

    public static void columnSideSquare(Model model, double yBottom, double yTop) {
        columnSideSquare(model, yBottom, yTop, new Function<Model.Quad, Model.Quad>() {
            @Override
            public Model.Quad apply(Model.Quad quad) {
                return quad;
            }
        });
    }

    public static void columnSideSquare(Model model, double yBottom, double yTop, Function<Model.Quad, Model.Quad> transform) {
        Model.Quad q1 = model.verticalRectangle(0.0, 0.5, 0.5, 0.5, yBottom, yTop)
            .clampUVMinU(0.0)
            .setAoShader(Shading.faceOrientedInterpolate(SOUTH))
            .setAoShader(Shading.faceOrientedAuto(null, Shaders.cornerAo(EnumFacing.Axis.Y), null), new BiPredicate<Model.Vertex, Integer>() {
                @Override
                public boolean test(Model.Vertex v, Integer vi) {
                    return vi == 1 || vi == 2;
                }
            });
        Model.Quad q2 = model.verticalRectangle(0.5, 0.5, 0.5, 0.0, yBottom, yTop)
            .clampUVMaxU(0.0)
            .setAoShader(Shading.faceOrientedInterpolate(EAST))
            .setAoShader(Shading.faceOrientedAuto(null, Shaders.cornerAo(EnumFacing.Axis.Y), null), new BiPredicate<Model.Vertex, Integer>() {
                @Override
                public boolean test(Model.Vertex v, Integer vi) {
                    return vi == 0 || vi == 3;
                }
            });
        for (Model.Quad quad : Arrays.asList(q1, q2)) {
            model.add(transform.apply(quad.setFlatShader(Shading.faceOrientedAuto(null, Shaders.cornerFlat, null))));
        }
    }

    public static void columnLid(Model model, double radius) {
        columnLid(model, radius, new Function<Model.Quad, Model.Quad>() {
            @Override
            public Model.Quad apply(Model.Quad quad) {
                return quad;
            }
        });
    }

    public static void columnLid(Model model, double radius, Function<Model.Quad, Model.Quad> transform) {
        Model.Vertex v1 = new Model.Vertex(new Geometry.Double3(0.0, 0.5, 0.0), new Model.UV(0.0, 0.0));
        Model.Vertex v2 = new Model.Vertex(new Geometry.Double3(0.0, 0.5, 0.5), new Model.UV(0.0, 0.5));
        Model.Vertex v3 = new Model.Vertex(new Geometry.Double3(0.5 - radius, 0.5, 0.5), new Model.UV(0.5 - radius, 0.5));
        Model.Vertex v4 = new Model.Vertex(new Geometry.Double3(0.5 - radius * 0.5, 0.5, 0.5 - radius * 0.5), new Model.UV(0.5, 0.5));
        Model.Vertex v5 = new Model.Vertex(new Geometry.Double3(0.5, 0.5, 0.5 - radius), new Model.UV(0.5, 0.5 - radius));
        Model.Vertex v6 = new Model.Vertex(new Geometry.Double3(0.5, 0.5, 0.0), new Model.UV(0.5, 0.0));

        Model.Quad q1 = new Model.Quad(v1, v2, v3, v4)
            .setAoShader(Shading.faceOrientedAuto(UP, Shaders.cornerAo(EnumFacing.Axis.Y), null))
            .transformVI(new BiFunction<Model.Vertex, Integer, Model.Vertex>() {
                @Override
                public Model.Vertex apply(Model.Vertex vertex, Integer idx) {
                    Shading.Shader shader = vertex.aoShader;
                    if (idx == 0) shader = new Shaders.FaceCenter(UP);
                    else if (idx == 1) shader = new Shaders.EdgeInterpolateFallback(UP, SOUTH, 0.0);
                    return vertex.copy(vertex.xyz, vertex.uv, shader, vertex.flatShader);
                }
            })
            .cycleVertices(Config.INSTANCE.nVidia.get() ? 0 : 1);
        Model.Quad q2 = new Model.Quad(v1, v4, v5, v6)
            .setAoShader(Shading.faceOrientedAuto(UP, Shaders.cornerAo(EnumFacing.Axis.Y), null))
            .transformVI(new BiFunction<Model.Vertex, Integer, Model.Vertex>() {
                @Override
                public Model.Vertex apply(Model.Vertex vertex, Integer idx) {
                    Shading.Shader shader = vertex.aoShader;
                    if (idx == 0) shader = new Shaders.FaceCenter(UP);
                    else if (idx == 3) shader = new Shaders.EdgeInterpolateFallback(UP, EAST, 0.0);
                    return vertex.copy(vertex.xyz, vertex.uv, shader, vertex.flatShader);
                }
            })
            .cycleVertices(Config.INSTANCE.nVidia.get() ? 0 : 1);
        for (Model.Quad quad : Arrays.asList(q1, q2)) {
            model.add(transform.apply(quad.setFlatShader(new Shaders.FaceFlat(UP))));
        }
    }

    public static void columnLidSquare(Model model) {
        columnLidSquare(model, new Function<Model.Quad, Model.Quad>() {
            @Override
            public Model.Quad apply(Model.Quad quad) {
                return quad;
            }
        });
    }

    public static void columnLidSquare(Model model, Function<Model.Quad, Model.Quad> transform) {
        model.add(transform.apply(
            model.horizontalRectangle(0.0, 0.0, 0.5, 0.5, 0.5)
                .transformVI(new BiFunction<Model.Vertex, Integer, Model.Vertex>() {
                    @Override
                    public Model.Vertex apply(Model.Vertex vertex, Integer idx) {
                        Shading.Shader shader;
                        if (idx == 0) shader = new Shaders.FaceCenter(UP);
                        else if (idx == 1) shader = new Shaders.EdgeInterpolateFallback(UP, SOUTH, 0.0);
                        else if (idx == 2) shader = new Shaders.CornerSingleFallback(UP, SOUTH, EAST, UP);
                        else shader = new Shaders.EdgeInterpolateFallback(UP, EAST, 0.0);
                        return vertex.copy(vertex.xyz, new Model.UV(vertex.xyz.x, vertex.xyz.z), shader, vertex.flatShader);
                    }
                })
                .setFlatShader(new Shaders.FaceFlat(UP))
        ));
    }

    public static Function<Model.Quad, Model.Quad> topExtension(final double size) {
        return new Function<Model.Quad, Model.Quad>() {
            @Override
            public Model.Quad apply(Model.Quad q) {
                return q.clampUVMinV(0.5 - size).transformVI(new BiFunction<Model.Vertex, Integer, Model.Vertex>() {
                    @Override
                    public Model.Vertex apply(Model.Vertex vertex, Integer idx) {
                        if (idx < 2) return vertex;
                        return vertex.copy(vertex.xyz.times(zProtectionScale()), vertex.uv, vertex.aoShader, vertex.flatShader);
                    }
                });
            }
        };
    }

    public static Function<Model.Quad, Model.Quad> bottomExtension(final double size) {
        return new Function<Model.Quad, Model.Quad>() {
            @Override
            public Model.Quad apply(Model.Quad q) {
                return q.clampUVMaxV(-0.5 + size).transformVI(new BiFunction<Model.Vertex, Integer, Model.Vertex>() {
                    @Override
                    public Model.Vertex apply(Model.Vertex vertex, Integer idx) {
                        if (idx > 1) return vertex;
                        return vertex.copy(vertex.xyz.times(zProtectionScale()), vertex.uv, vertex.aoShader, vertex.flatShader);
                    }
                });
            }
        };
    }
}
