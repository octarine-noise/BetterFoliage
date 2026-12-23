package mods.betterfoliage.model;

import mods.betterfoliage.util.Geometry;
import mods.betterfoliage.util.Geometry.BoxFace;
import mods.betterfoliage.util.Geometry.Double3;
import mods.betterfoliage.util.Geometry.Rotation;
import mods.betterfoliage.util.Misc;
import net.minecraft.client.renderer.texture.NativeImage;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Direction;

import java.lang.Math;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.function.BiFunction;
import java.util.function.Function;

public final class Quads {

    private Quads() {
    }

    public static final class UV {
        public final double u;
        public final double v;

        public static final UV TOP_LEFT = new UV(-0.5, -0.5);
        public static final UV TOP_RIGHT = new UV(0.5, -0.5);
        public static final UV BOTTOM_LEFT = new UV(-0.5, 0.5);
        public static final UV BOTTOM_RIGHT = new UV(0.5, 0.5);

        public UV(double u, double v) {
            this.u = u;
            this.v = v;
        }

        public UV getRotate() {
            return new UV(v, -u);
        }

        public UV rotate(int n) {
            switch (n % 4) {
                case 0:
                    return copy();
                case 1:
                    return new UV(v, -u);
                case 2:
                    return new UV(-u, -v);
                default:
                    return new UV(-v, u);
            }
        }

        public UV copy() {
            return new UV(u, v);
        }

        public UV clamp(double minU, double maxU, double minV, double maxV) {
            return new UV(Misc.minmax(u, minU, maxU), Misc.minmax(v, minV, maxV));
        }

        public UV clamp() {
            return clamp(-0.5, 0.5, -0.5, 0.5);
        }

        public UV mirror(boolean mirrorU, boolean mirrorV) {
            return new UV(mirrorU ? -u : u, mirrorV ? -v : v);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof UV)) return false;
            UV uv = (UV) o;
            return Double.compare(uv.u, u) == 0 && Double.compare(uv.v, v) == 0;
        }

        @Override
        public int hashCode() {
            return Objects.hash(u, v);
        }

        @Override
        public String toString() {
            return "UV(u=" + u + ", v=" + v + ")";
        }
    }

    public static final class Vertex {
        public final Double3 xyz;
        public final UV uv;
        public final Color color;
        public final Double3 normal;

        public Vertex(Double3 xyz, UV uv, Color color, Double3 normal) {
            this.xyz = xyz;
            this.uv = uv;
            this.color = color;
            this.normal = normal;
        }

        public Vertex() {
            this(new Double3(0.0, 0.0, 0.0), new UV(0.0, 0.0), Color.white(), null);
        }

        public Vertex(Double3 xyz, UV uv) {
            this(xyz, uv, Color.white(), null);
        }

        public Vertex(Double3 xyz, UV uv, Color color) {
            this(xyz, uv, color, null);
        }

        public Vertex copy(Double3 xyz, UV uv, Color color, Double3 normal) {
            return new Vertex(xyz, uv, color, normal);
        }

        public Vertex copy() {
            return copy(xyz, uv, color, normal);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Vertex)) return false;
            Vertex vertex = (Vertex) o;
            return Objects.equals(xyz, vertex.xyz)
                    && Objects.equals(uv, vertex.uv)
                    && Objects.equals(color, vertex.color)
                    && Objects.equals(normal, vertex.normal);
        }

        @Override
        public int hashCode() {
            return Objects.hash(xyz, uv, color, normal);
        }

        @Override
        public String toString() {
            return "Vertex(xyz=" + xyz + ", uv=" + uv + ", color=" + color + ", normal=" + normal + ")";
        }
    }

    public static final class Color {
        public final int alpha;
        public final int red;
        public final int green;
        public final int blue;

        public Color(int alpha, int red, int green, int blue) {
            this.alpha = alpha;
            this.red = red;
            this.green = green;
            this.blue = blue;
        }

        public Color(int combined) {
            this((combined >> 24) & 255, (combined >> 16) & 255, (combined >> 8) & 255, combined & 255);
        }

        public int asInt() {
            return (alpha << 24) | (red << 16) | (green << 8) | blue;
        }

        public HSB asHSB() {
            return HSB.fromColor(this);
        }

        public Color times(float f) {
            return new Color(
                    alpha,
                    Math.max(0, Math.min(255, (int) (f * red))),
                    Math.max(0, Math.min(255, (int) (f * green))),
                    Math.max(0, Math.min(255, (int) (f * blue)))
            );
        }

        public static Color white() {
            return new Color(255, 255, 255, 255);
        }

        public static final Color WHITE = white();

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Color)) return false;
            Color color = (Color) o;
            return alpha == color.alpha && red == color.red && green == color.green && blue == color.blue;
        }

        @Override
        public int hashCode() {
            return Objects.hash(alpha, red, green, blue);
        }

        @Override
        public String toString() {
            return "Color(alpha=" + alpha + ", red=" + red + ", green=" + green + ", blue=" + blue + ")";
        }
    }

    public static final class HSB {
        public float hue;
        public float saturation;
        public float brightness;

        public HSB(float hue, float saturation, float brightness) {
            this.hue = hue;
            this.saturation = saturation;
            this.brightness = brightness;
        }

        public static HSB fromColorRGBA(int color) {
            float[] hsbVals = java.awt.Color.RGBtoHSB(color & 255, (color >> 8) & 255, (color >> 16) & 255, null);
            return new HSB(hsbVals[0], hsbVals[1], hsbVals[2]);
        }

        public static HSB fromColorBGRA(int color) {
            float[] hsbVals = java.awt.Color.RGBtoHSB((color >> 16) & 255, (color >> 8) & 255, color & 255, null);
            return new HSB(hsbVals[0], hsbVals[1], hsbVals[2]);
        }

        public static HSB fromColor(Color color) {
            float[] hsbVals = java.awt.Color.RGBtoHSB(color.red, color.green, color.blue, null);
            return new HSB(hsbVals[0], hsbVals[1], hsbVals[2]);
        }

        public int asInt() {
            return java.awt.Color.HSBtoRGB(hue, saturation, brightness);
        }

        public Color asColor() {
            return new Color(asInt());
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof HSB)) return false;
            HSB hsb = (HSB) o;
            return Float.compare(hsb.hue, hue) == 0
                    && Float.compare(hsb.saturation, saturation) == 0
                    && Float.compare(hsb.brightness, brightness) == 0;
        }

        @Override
        public int hashCode() {
            return Objects.hash(hue, saturation, brightness);
        }

        @Override
        public String toString() {
            return "HSB(hue=" + hue + ", saturation=" + saturation + ", brightness=" + brightness + ")";
        }
    }

    public static final class Quad {
        public final Vertex v1;
        public final Vertex v2;
        public final Vertex v3;
        public final Vertex v4;
        public final TextureAtlasSprite sprite;
        public final int colorIndex;
        public final Direction face;

        public final Vertex[] verts;

        public Quad(Vertex v1, Vertex v2, Vertex v3, Vertex v4, TextureAtlasSprite sprite, int colorIndex, Direction face) {
            this.v1 = v1;
            this.v2 = v2;
            this.v3 = v3;
            this.v4 = v4;
            this.sprite = sprite;
            this.colorIndex = colorIndex;
            this.face = face;
            this.verts = new Vertex[]{v1, v2, v3, v4};
        }

        public Quad(Vertex v1, Vertex v2, Vertex v3, Vertex v4) {
            this(v1, v2, v3, v4, null, -1, null);
        }

        public Quad copy(Vertex v1, Vertex v2, Vertex v3, Vertex v4, TextureAtlasSprite sprite, int colorIndex, Direction face) {
            return new Quad(v1, v2, v3, v4, sprite, colorIndex, face);
        }

        public Quad copy() {
            return copy(v1, v2, v3, v4, sprite, colorIndex, face);
        }

        public Quad transformV(Function<Vertex, Vertex> trans) {
            return transformVI((vertex, idx) -> trans.apply(vertex));
        }

        public Quad transformVI(BiFunction<Vertex, Integer, Vertex> trans) {
            return copy(
                    trans.apply(v1, 0),
                    trans.apply(v2, 1),
                    trans.apply(v3, 2),
                    trans.apply(v4, 3),
                    sprite,
                    colorIndex,
                    face
            );
        }

        public Double3 getNormal() {
            return v2.xyz.minus(v1.xyz).cross(v4.xyz.minus(v1.xyz)).normalize();
        }

        public Quad move(Double3 trans) {
            return transformV(vertex -> vertex.copy(vertex.xyz.plus(trans), vertex.uv, vertex.color, vertex.normal));
        }

        public Quad move(mods.betterfoliage.util.Collections.Pair<Double, Direction> trans) {
            return move(Geometry.times(trans.second, trans.first));
        }

        public Quad scale(double scale) {
            return transformV(vertex -> vertex.copy(vertex.xyz.times(scale), vertex.uv, vertex.color, vertex.normal));
        }

        public Quad scale(Double3 scale) {
            return transformV(vertex -> vertex.copy(
                    new Double3(vertex.xyz.x * scale.x, vertex.xyz.y * scale.y, vertex.xyz.z * scale.z),
                    vertex.uv,
                    vertex.color,
                    vertex.normal
            ));
        }

        public Quad rotate(Rotation rot) {
            Quad rotated = transformV(vertex -> vertex.copy(
                    vertex.xyz.rotate(rot),
                    vertex.uv,
                    vertex.color,
                    vertex.normal != null ? vertex.normal.rotate(rot) : null
            ));
            return rotated.copy(
                    rotated.v1, rotated.v2, rotated.v3, rotated.v4,
                    rotated.sprite, rotated.colorIndex, face != null ? Geometry.rotate(face, rot) : null
            );
        }

        public Quad rotateZ(double angle) {
            return transformV(vertex -> {
                Double3 xyz = new Double3(
                        vertex.xyz.x * Math.cos(angle) + vertex.xyz.z * Math.sin(angle),
                        vertex.xyz.y,
                        vertex.xyz.z * Math.cos(angle) - vertex.xyz.x * Math.sin(angle)
                );
                Double3 normal = null;
                if (vertex.normal != null) {
                    normal = new Double3(
                            vertex.normal.x * Math.cos(angle) + vertex.normal.z * Math.sin(angle),
                            vertex.normal.y,
                            vertex.normal.z * Math.cos(angle) - vertex.normal.x * Math.sin(angle)
                    );
                }
                return vertex.copy(xyz, vertex.uv, vertex.color, normal);
            });
        }

        public Quad scaleUV(double scale) {
            return transformV(vertex -> vertex.copy(vertex.xyz, new UV(vertex.uv.u * scale, vertex.uv.v * scale), vertex.color, vertex.normal));
        }

        public Quad rotateUV(int n) {
            return transformV(vertex -> vertex.copy(vertex.xyz, vertex.uv.rotate(n), vertex.color, vertex.normal));
        }

        public Quad clampUV(double minU, double maxU, double minV, double maxV) {
            return transformV(vertex -> vertex.copy(vertex.xyz, vertex.uv.clamp(minU, maxU, minV, maxV), vertex.color, vertex.normal));
        }

        public Quad clampUV() {
            return clampUV(-0.5, 0.5, -0.5, 0.5);
        }

        public Quad mirrorUV(boolean mirrorU, boolean mirrorV) {
            return transformV(vertex -> vertex.copy(vertex.xyz, vertex.uv.mirror(mirrorU, mirrorV), vertex.color, vertex.normal));
        }

        public Quad scrambleUV(Random random, boolean canFlipU, boolean canFlipV, boolean canRotate) {
            Quad result = mirrorUV(canFlipU && random.nextBoolean(), canFlipV && random.nextBoolean());
            if (canRotate) {
                result = result.rotateUV(random.nextInt(4));
            }
            return result;
        }

        public Quad sprite(TextureAtlasSprite sprite) {
            return copy(v1, v2, v3, v4, sprite, colorIndex, face);
        }

        public Quad color(Color color) {
            return transformV(vertex -> vertex.copy(vertex.xyz, vertex.uv, color, vertex.normal));
        }

        public Quad color(int color) {
            return color(new Color(color));
        }

        public Quad colorIndex(int colorIndex) {
            return copy(v1, v2, v3, v4, sprite, colorIndex, face);
        }

        public Quad colorAndIndex(Color color) {
            return color(color != null ? color : Color.white()).colorIndex(color == null ? 0 : -1);
        }

        public Direction face() {
            if (face != null) {
                return face;
            }
            return Geometry.nearestAngle(getNormal(), Arrays.asList(Direction.values()), Geometry::vec).first;
        }

        public Quad getFlipped() {
            return new Quad(v4, v3, v2, v1, sprite, colorIndex, null);
        }

        public Quad cycleVertices(int n) {
            switch (n % 4) {
                case 1:
                    return new Quad(v2, v3, v4, v1);
                case 2:
                    return new Quad(v3, v4, v1, v2);
                case 3:
                    return new Quad(v4, v1, v2, v3);
                default:
                    return copy();
            }
        }

        public static Quad mix(Quad first, Quad second, BiFunction<Vertex, Vertex, Vertex> vertexFactory) {
            return new Quad(
                    vertexFactory.apply(first.v1, second.v1),
                    vertexFactory.apply(first.v2, second.v2),
                    vertexFactory.apply(first.v3, second.v3),
                    vertexFactory.apply(first.v4, second.v4)
            );
        }

        public static Quad verticalRectangle(double x1, double z1, double x2, double z2, double yBottom, double yTop) {
            return new Quad(
                    new Vertex(new Double3(x1, yBottom, z1), UV.BOTTOM_LEFT),
                    new Vertex(new Double3(x2, yBottom, z2), UV.BOTTOM_RIGHT),
                    new Vertex(new Double3(x2, yTop, z2), UV.TOP_RIGHT),
                    new Vertex(new Double3(x1, yTop, z1), UV.TOP_LEFT)
            );
        }

        public static Quad horizontalRectangle(double x1, double z1, double x2, double z2, double y) {
            double xMin = Math.min(x1, x2);
            double xMax = Math.max(x1, x2);
            double zMin = Math.min(z1, z2);
            double zMax = Math.max(z1, z2);
            return new Quad(
                    new Vertex(new Double3(xMin, y, zMin), UV.TOP_LEFT),
                    new Vertex(new Double3(xMin, y, zMax), UV.BOTTOM_LEFT),
                    new Vertex(new Double3(xMax, y, zMax), UV.BOTTOM_RIGHT),
                    new Vertex(new Double3(xMax, y, zMin), UV.TOP_RIGHT)
            );
        }

        public static Quad faceQuad(Direction face) {
            Double3 base = Geometry.times(face, 0.5);
            BoxFace boxFace = Geometry.get(Geometry.boxFaces, face);
            Double3 top = Geometry.times(boxFace.top, 0.5);
            Double3 left = Geometry.times(boxFace.left, 0.5);
            return new Quad(
                    new Vertex(base.plus(top).plus(left), UV.TOP_LEFT),
                    new Vertex(base.minus(top).plus(left), UV.BOTTOM_LEFT),
                    new Vertex(base.minus(top).minus(left), UV.BOTTOM_RIGHT),
                    new Vertex(base.plus(top).minus(left), UV.TOP_RIGHT)
            );
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Quad)) return false;
            Quad quad = (Quad) o;
            return colorIndex == quad.colorIndex
                    && Objects.equals(v1, quad.v1)
                    && Objects.equals(v2, quad.v2)
                    && Objects.equals(v3, quad.v3)
                    && Objects.equals(v4, quad.v4)
                    && Objects.equals(sprite, quad.sprite)
                    && face == quad.face;
        }

        @Override
        public int hashCode() {
            return Objects.hash(v1, v2, v3, v4, sprite, colorIndex, face);
        }

        @Override
        public String toString() {
            return "Quad(v1=" + v1 + ", v2=" + v2 + ", v3=" + v3 + ", v4=" + v4
                    + ", sprite=" + sprite + ", colorIndex=" + colorIndex + ", face=" + face + ")";
        }
    }
}