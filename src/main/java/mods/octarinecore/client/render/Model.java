package mods.octarinecore.client.render;

import mods.octarinecore.Utils;
import mods.octarinecore.common.Geometry;
import net.minecraft.util.EnumFacing;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Function;

public class Model {

    public static class UV {
        public final double u;
        public final double v;

        public static final UV topLeft = new UV(-0.5, -0.5);
        public static final UV topRight = new UV(0.5, -0.5);
        public static final UV bottomLeft = new UV(-0.5, 0.5);
        public static final UV bottomRight = new UV(0.5, 0.5);

        public UV(double u, double v) {
            this.u = u;
            this.v = v;
        }

        public UV rotate() {
            return new UV(v, -u);
        }

        public UV rotate(int n) {
            switch (n % 4) {
                case 0: return copy();
                case 1: return new UV(v, -u);
                case 2: return new UV(-u, -v);
                default: return new UV(-v, u);
            }
        }

        public UV clamp() {
            return clamp(-0.5, 0.5, -0.5, 0.5);
        }

        public UV clamp(double minU, double maxU, double minV, double maxV) {
            return new UV(Utils.minmax(u, minU, maxU), Utils.minmax(v, minV, maxV));
        }

        public UV mirror(boolean mirrorU, boolean mirrorV) {
            return new UV(mirrorU ? -u : u, mirrorV ? -v : v);
        }

        public UV copy() {
            return new UV(u, v);
        }
    }

    public static class Vertex {
        public final Geometry.Double3 xyz;
        public final UV uv;
        public final Shading.Shader aoShader;
        public final Shading.Shader flatShader;

        public Vertex() {
            this(new Geometry.Double3(0.0, 0.0, 0.0), new UV(0.0, 0.0), Shaders.NoShader.INSTANCE, Shaders.NoShader.INSTANCE);
        }

        public Vertex(Geometry.Double3 xyz, UV uv) {
            this(xyz, uv, Shaders.NoShader.INSTANCE, Shaders.NoShader.INSTANCE);
        }

        public Vertex(Geometry.Double3 xyz, UV uv, Shading.Shader aoShader) {
            this(xyz, uv, aoShader, Shaders.NoShader.INSTANCE);
        }

        public Vertex(Geometry.Double3 xyz, UV uv, Shading.Shader aoShader, Shading.Shader flatShader) {
            this.xyz = xyz;
            this.uv = uv;
            this.aoShader = aoShader;
            this.flatShader = flatShader;
        }

        public Vertex copy() {
            return new Vertex(xyz, uv, aoShader, flatShader);
        }

        public Vertex copy(Geometry.Double3 xyz, UV uv, Shading.Shader aoShader, Shading.Shader flatShader) {
            return new Vertex(xyz, uv, aoShader, flatShader);
        }
    }

    public static class Quad {
        public final Vertex v1;
        public final Vertex v2;
        public final Vertex v3;
        public final Vertex v4;
        public final Vertex[] verts;

        public Quad(Vertex v1, Vertex v2, Vertex v3, Vertex v4) {
            this.v1 = v1;
            this.v2 = v2;
            this.v3 = v3;
            this.v4 = v4;
            this.verts = new Vertex[] { v1, v2, v3, v4 };
        }

        public Quad transformV(Function<Vertex, Vertex> trans) {
            return transformVI(new BiFunction<Vertex, Integer, Vertex>() {
                @Override
                public Vertex apply(Vertex vertex, Integer idx) {
                    return trans.apply(vertex);
                }
            });
        }

        public Quad transformVI(BiFunction<Vertex, Integer, Vertex> trans) {
            return new Quad(trans.apply(v1, 0), trans.apply(v2, 1), trans.apply(v3, 2), trans.apply(v4, 3));
        }

        public Geometry.Double3 normal() {
            return v2.xyz.minus(v1.xyz).cross(v4.xyz.minus(v1.xyz)).normalize();
        }

        public Quad move(Geometry.Double3 trans) {
            return transformV(new Function<Vertex, Vertex>() {
                @Override
                public Vertex apply(Vertex vertex) {
                    return vertex.copy(vertex.xyz.plus(trans), vertex.uv, vertex.aoShader, vertex.flatShader);
                }
            });
        }

        public Quad move(Utils.Pair<Double, EnumFacing> trans) {
            return move(Geometry.times(trans.second, trans.first));
        }

        public Quad scale(double scale) {
            return transformV(new Function<Vertex, Vertex>() {
                @Override
                public Vertex apply(Vertex vertex) {
                    return vertex.copy(vertex.xyz.times(scale), vertex.uv, vertex.aoShader, vertex.flatShader);
                }
            });
        }

        public Quad scale(Geometry.Double3 scale) {
            return transformV(new Function<Vertex, Vertex>() {
                @Override
                public Vertex apply(Vertex vertex) {
                    return vertex.copy(
                        new Geometry.Double3(vertex.xyz.x * scale.x, vertex.xyz.y * scale.y, vertex.xyz.z * scale.z),
                        vertex.uv, vertex.aoShader, vertex.flatShader
                    );
                }
            });
        }

        public Quad scaleUV(double scale) {
            return transformV(new Function<Vertex, Vertex>() {
                @Override
                public Vertex apply(Vertex vertex) {
                    return vertex.copy(vertex.xyz, new UV(vertex.uv.u * scale, vertex.uv.v * scale), vertex.aoShader, vertex.flatShader);
                }
            });
        }

        public Quad rotate(Geometry.Rotation rot) {
            return transformV(new Function<Vertex, Vertex>() {
                @Override
                public Vertex apply(Vertex vertex) {
                    return vertex.copy(vertex.xyz.rotate(rot), vertex.uv, vertex.aoShader.rotate(rot), vertex.flatShader.rotate(rot));
                }
            });
        }

        public Quad rotateUV(int n) {
            return transformV(new Function<Vertex, Vertex>() {
                @Override
                public Vertex apply(Vertex vertex) {
                    return vertex.copy(vertex.xyz, vertex.uv.rotate(n), vertex.aoShader, vertex.flatShader);
                }
            });
        }

        public Quad clampUV() {
            return clampUV(-0.5, 0.5, -0.5, 0.5);
        }

        public Quad clampUV(double minU, double maxU, double minV, double maxV) {
            return transformV(new Function<Vertex, Vertex>() {
                @Override
                public Vertex apply(Vertex vertex) {
                    return vertex.copy(vertex.xyz, vertex.uv.clamp(minU, maxU, minV, maxV), vertex.aoShader, vertex.flatShader);
                }
            });
        }

        public Quad clampUVMinU(double minU) {
            return clampUV(minU, 0.5, -0.5, 0.5);
        }

        public Quad clampUVMaxU(double maxU) {
            return clampUV(-0.5, maxU, -0.5, 0.5);
        }

        public Quad clampUVMinV(double minV) {
            return clampUV(-0.5, 0.5, minV, 0.5);
        }

        public Quad clampUVMaxV(double maxV) {
            return clampUV(-0.5, 0.5, -0.5, maxV);
        }

        public Quad mirrorUV(boolean mirrorU, boolean mirrorV) {
            return transformV(new Function<Vertex, Vertex>() {
                @Override
                public Vertex apply(Vertex vertex) {
                    return vertex.copy(vertex.xyz, vertex.uv.mirror(mirrorU, mirrorV), vertex.aoShader, vertex.flatShader);
                }
            });
        }

        public Quad setAoShader(Shading.ShaderFactory factory) {
            return setAoShader(factory, new BiPredicate<Vertex, Integer>() {
                @Override
                public boolean test(Vertex vertex, Integer idx) {
                    return true;
                }
            });
        }

        public Quad setAoShader(final Shading.ShaderFactory factory, final BiPredicate<Vertex, Integer> predicate) {
            final Quad self = this;
            return transformVI(new BiFunction<Vertex, Integer, Vertex>() {
                @Override
                public Vertex apply(Vertex vertex, Integer idx) {
                    if (!predicate.test(vertex, idx)) return vertex;
                    return vertex.copy(vertex.xyz, vertex.uv, factory.apply(self, vertex), vertex.flatShader);
                }
            });
        }

        public Quad setFlatShader(Shading.ShaderFactory factory) {
            return setFlatShader(factory, new BiPredicate<Vertex, Integer>() {
                @Override
                public boolean test(Vertex vertex, Integer idx) {
                    return true;
                }
            });
        }

        public Quad setFlatShader(final Shading.ShaderFactory factory, final BiPredicate<Vertex, Integer> predicate) {
            final Quad self = this;
            return transformVI(new BiFunction<Vertex, Integer, Vertex>() {
                @Override
                public Vertex apply(Vertex vertex, Integer idx) {
                    if (!predicate.test(vertex, idx)) return vertex;
                    return vertex.copy(vertex.xyz, vertex.uv, vertex.aoShader, factory.apply(self, vertex));
                }
            });
        }

        public Quad setFlatShader(final Shading.Shader shader) {
            return transformVI(new BiFunction<Vertex, Integer, Vertex>() {
                @Override
                public Vertex apply(Vertex vertex, Integer idx) {
                    return vertex.copy(vertex.xyz, vertex.uv, vertex.aoShader, shader);
                }
            });
        }

        public Quad flipped() {
            return new Quad(v4, v3, v2, v1);
        }

        public Quad cycleVertices(int n) {
            switch (n % 4) {
                case 1: return new Quad(v2, v3, v4, v1);
                case 2: return new Quad(v3, v4, v1, v2);
                case 3: return new Quad(v4, v1, v2, v3);
                default: return copy();
            }
        }

        public Quad copy() {
            return new Quad(v1, v2, v3, v4);
        }
    }

    public final List<Quad> quads = new ArrayList<Quad>();

    public Model() {}

    public Model(List<Quad> other) {
        quads.addAll(other);
    }

    public boolean add(Quad quad) {
        return quads.add(quad);
    }

    public void addAll(Iterable<Quad> list) {
        for (Quad quad : list) quads.add(quad);
    }

    public void transformQ(Function<Quad, Quad> trans) {
        Utils.replace(quads, trans);
    }

    public void transformV(final Function<Vertex, Vertex> trans) {
        Utils.replace(quads, new Function<Quad, Quad>() {
            @Override
            public Quad apply(Quad quad) {
                return quad.transformV(trans);
            }
        });
    }

    public Quad verticalRectangle(double x1, double z1, double x2, double z2, double yBottom, double yTop) {
        return new Quad(
            new Vertex(new Geometry.Double3(x1, yBottom, z1), UV.bottomLeft),
            new Vertex(new Geometry.Double3(x2, yBottom, z2), UV.bottomRight),
            new Vertex(new Geometry.Double3(x2, yTop, z2), UV.topRight),
            new Vertex(new Geometry.Double3(x1, yTop, z1), UV.topLeft)
        );
    }

    public Quad horizontalRectangle(double x1, double z1, double x2, double z2, double y) {
        double xMin = Math.min(x1, x2);
        double xMax = Math.max(x1, x2);
        double zMin = Math.min(z1, z2);
        double zMax = Math.max(z1, z2);
        return new Quad(
            new Vertex(new Geometry.Double3(xMin, y, zMin), UV.topLeft),
            new Vertex(new Geometry.Double3(xMin, y, zMax), UV.bottomLeft),
            new Vertex(new Geometry.Double3(xMax, y, zMax), UV.bottomRight),
            new Vertex(new Geometry.Double3(xMax, y, zMin), UV.topRight)
        );
    }

    public Quad faceQuad(EnumFacing face) {
        Geometry.Double3 base = Geometry.vec(face).times(0.5);
        Geometry.Double3 top = Geometry.vec(Geometry.faceCorners.get(face.ordinal()).topLeft.first).times(0.5);
        Geometry.Double3 left = Geometry.vec(Geometry.faceCorners.get(face.ordinal()).topLeft.second).times(0.5);
        return new Quad(
            new Vertex(base.plus(top).plus(left), UV.topLeft),
            new Vertex(base.minus(top).plus(left), UV.bottomLeft),
            new Vertex(base.minus(top).minus(left), UV.bottomRight),
            new Vertex(base.plus(top).minus(left), UV.topRight)
        );
    }

    public static final Model fullCube;
    static {
        fullCube = new Model();
        for (EnumFacing facing : Geometry.forgeDirs) {
            fullCube.add(
                fullCube.faceQuad(facing)
                    .setAoShader(Shading.faceOrientedAuto(null, Shaders.cornerAo(facing.getAxis()), null))
                    .setFlatShader(Shading.faceOrientedAuto(null, Shaders.cornerFlatDiffuse, null))
            );
        }
    }
}
