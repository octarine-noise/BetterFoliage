package mods.betterfoliage.render.column;

import mods.betterfoliage.model.HalfBaked.HalfBakedQuad;
import mods.betterfoliage.model.Quads.Quad;
import mods.betterfoliage.model.HalfBaked;
import mods.betterfoliage.model.Quads.UV;
import mods.betterfoliage.model.Quads.Vertex;
import mods.betterfoliage.render.column.ColumnOverlayLayer.ColumnLayerData;
import mods.betterfoliage.util.Geometry;
import mods.betterfoliage.util.Geometry.Double3;
import mods.betterfoliage.util.Geometry.Rotation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.List;

import static net.minecraft.core.Direction.EAST;
import static net.minecraft.core.Direction.SOUTH;
import static net.minecraft.core.Direction.UP;

public class ColumnMeshSet {

    public final Direction.Axis axis;
    public final TextureAtlasSprite spriteLeft;
    public final TextureAtlasSprite spriteRight;
    public final TextureAtlasSprite spriteTop;
    public final TextureAtlasSprite spriteBottom;

    protected final Double3 zProtectionScale;

    @SuppressWarnings("unchecked")
    public final List<HalfBakedQuad>[] sideSquare;
    @SuppressWarnings("unchecked")
    public final List<HalfBakedQuad>[] sideRoundSmall;
    @SuppressWarnings("unchecked")
    public final List<HalfBakedQuad>[] sideRoundLarge;
    @SuppressWarnings("unchecked")
    public final List<HalfBakedQuad>[] sideExtendTopSquare;
    @SuppressWarnings("unchecked")
    public final List<HalfBakedQuad>[] sideExtendTopRoundSmall;
    @SuppressWarnings("unchecked")
    public final List<HalfBakedQuad>[] sideExtendTopRoundLarge;
    @SuppressWarnings("unchecked")
    public final List<HalfBakedQuad>[] sideExtendBottomSquare;
    @SuppressWarnings("unchecked")
    public final List<HalfBakedQuad>[] sideExtendBottomRoundSmall;
    @SuppressWarnings("unchecked")
    public final List<HalfBakedQuad>[] sideExtendBottomRoundLarge;
    @SuppressWarnings("unchecked")
    public final List<HalfBakedQuad>[] lidTopSquare;
    @SuppressWarnings("unchecked")
    public final List<HalfBakedQuad>[] lidTopRoundSmall;
    @SuppressWarnings("unchecked")
    public final List<HalfBakedQuad>[] lidTopRoundLarge;
    @SuppressWarnings("unchecked")
    public final List<HalfBakedQuad>[] lidBottomSquare;
    @SuppressWarnings("unchecked")
    public final List<HalfBakedQuad>[] lidBottomRoundSmall;
    @SuppressWarnings("unchecked")
    public final List<HalfBakedQuad>[] lidBottomRoundLarge;
    @SuppressWarnings("unchecked")
    public final List<HalfBakedQuad>[] transitionTop;
    @SuppressWarnings("unchecked")
    public final List<HalfBakedQuad>[] transitionBottom;

    public static final Rotation[] quadrantRotations = new Rotation[4];

    static {
        Rotation rot90Up = Geometry.get(Rotation.rot90, UP);
        for (int i = 0; i < 4; i++) {
            quadrantRotations[i] = rot90Up.times(i);
        }
    }

    public static Rotation baseRotation(Direction.Axis axis) {
        switch (axis) {
            case X:
                return Geometry.get(Rotation.fromUp, EAST);
            case Y:
                return Geometry.get(Rotation.fromUp, UP);
            case Z:
                return Geometry.get(Rotation.fromUp, SOUTH);
            default:
                return Geometry.get(Rotation.fromUp, UP);
        }
    }

    public ColumnMeshSet(
            double radiusSmall,
            double radiusLarge,
            double zProtection,
            Direction.Axis axis,
            TextureAtlasSprite spriteLeft,
            TextureAtlasSprite spriteRight,
            TextureAtlasSprite spriteTop,
            TextureAtlasSprite spriteBottom) {
        this.axis = axis;
        this.spriteLeft = spriteLeft;
        this.spriteRight = spriteRight;
        this.spriteTop = spriteTop;
        this.spriteBottom = spriteBottom;
        this.zProtectionScale = new Double3(zProtection, 1.0, zProtection);

        sideSquare = buildSides(sideSquare(-0.5, 0.5), 1);
        sideRoundSmall = buildSides(sideRounded(radiusSmall, -0.5, 0.5), 2);
        sideRoundLarge = buildSides(sideRounded(radiusLarge, -0.5, 0.5), 2);

        sideExtendTopSquare = buildSides(extendTop(sideSquare(0.5, 0.5 + radiusLarge), radiusLarge), 1);
        sideExtendTopRoundSmall = buildSides(
                extendTop(sideRounded(radiusSmall, 0.5, 0.5 + radiusLarge), radiusLarge), 2);
        sideExtendTopRoundLarge = buildSides(
                extendTop(sideRounded(radiusLarge, 0.5, 0.5 + radiusLarge), radiusLarge), 2);

        sideExtendBottomSquare = buildSides(extendBottom(sideSquare(-0.5 - radiusLarge, -0.5), radiusLarge), 1);
        sideExtendBottomRoundSmall = buildSides(
                extendBottom(sideRounded(radiusSmall, -0.5 - radiusLarge, -0.5), radiusLarge), 2);
        sideExtendBottomRoundLarge = buildSides(
                extendBottom(sideRounded(radiusLarge, -0.5 - radiusLarge, -0.5), radiusLarge), 2);

        lidTopSquare = bakeLids(lidSquare(0.5, false));
        lidTopRoundSmall = bakeLids(lidRounded(radiusSmall, 0.5, false));
        lidTopRoundLarge = bakeLids(lidRounded(radiusLarge, 0.5, false));

        lidBottomSquare = bakeLids(lidSquare(-0.5, true));
        lidBottomRoundSmall = bakeLids(lidRounded(radiusSmall, -0.5, true));
        lidBottomRoundLarge = bakeLids(lidRounded(radiusLarge, -0.5, true));

        transitionTop = buildSides(sideRoundedTransition(radiusLarge, radiusSmall, -0.5, 0.5), 2);
        transitionBottom = buildSides(sideRoundedTransition(radiusSmall, radiusLarge, -0.5, 0.5), 2);
    }

    protected List<Quad> sideRounded(double radius, double yBottom, double yTop) {
        double halfRadius = radius * 0.5;
        List<Quad> result = new ArrayList<Quad>();
        result.add(Quad.verticalRectangle(0.0, 0.5, 0.5 - radius, 0.5, yBottom, yTop)
                .clampUV(0.0, 0.5 - radius, -0.5, 0.5));
        result.add(Quad.verticalRectangle(0.5 - radius, 0.5, 0.5 - halfRadius, 0.5 - halfRadius, yBottom, yTop)
                .clampUV(0.5 - radius, 0.5, -0.5, 0.5));
        result.add(Quad.verticalRectangle(0.5 - halfRadius, 0.5 - halfRadius, 0.5, 0.5 - radius, yBottom, yTop)
                .clampUV(-0.5, radius - 0.5, -0.5, 0.5));
        result.add(Quad.verticalRectangle(0.5, 0.5 - radius, 0.5, 0.0, yBottom, yTop)
                .clampUV(radius - 0.5, 0.0, -0.5, 0.5));
        return result;
    }

    protected List<Quad> sideRoundedTransition(
            double radiusBottom, double radiusTop, double yBottom, double yTop) {
        double ySplit = 0.5 * (yBottom + yTop);
        List<Quad> modelTop = sideRounded(radiusTop, yBottom, yTop);
        List<Quad> modelBottom = sideRounded(radiusBottom, yBottom, yTop);
        List<Quad> result = new ArrayList<Quad>();
        for (int i = 0; i < modelBottom.size(); i++) {
            final Quad quadBottom = modelBottom.get(i);
            final Quad quadTop = modelTop.get(i);
            result.add(Quad.mix(quadBottom, quadTop, (vBottom, vTop) -> vBottom.xyz.y < ySplit ? vBottom.copy() : vTop.copy()));
        }
        return result;
    }

    protected List<Quad> sideSquare(double yBottom, double yTop) {
        List<Quad> result = new ArrayList<Quad>();
        result.add(Quad.verticalRectangle(0.0, 0.5, 0.5, 0.5, yBottom, yTop).clampUV(0.0, 0.5, -0.5, 0.5));
        result.add(Quad.verticalRectangle(0.5, 0.5, 0.5, 0.0, yBottom, yTop).clampUV(-0.5, 0.0, -0.5, 0.5));
        return result;
    }

    @SuppressWarnings("unchecked")
    protected List<List<Quad>> lidRounded(double radius, double y, boolean isBottom) {
        List<List<Quad>> result = new ArrayList<List<Quad>>();
        for (int quadrant = 0; quadrant < 4; quadrant++) {
            Rotation rotation = baseRotation(axis).plus(quadrantRotations[quadrant]);
            Vertex v1 = new Vertex(new Double3(0.0, y, 0.0), new UV(0.0, 0.0));
            Vertex v2 = new Vertex(new Double3(0.0, y, 0.5), new UV(0.0, 0.5));
            Vertex v3 = new Vertex(new Double3(0.5 - radius, y, 0.5), new UV(0.5 - radius, 0.5));
            Vertex v4 = new Vertex(new Double3(0.5 - radius * 0.5, y, 0.5 - radius * 0.5), new UV(0.5, 0.5));
            Vertex v5 = new Vertex(new Double3(0.5, y, 0.5 - radius), new UV(0.5, 0.5 - radius));
            Vertex v6 = new Vertex(new Double3(0.5, y, 0.0), new UV(0.5, 0.0));
            // Fan of triangles around the center: any triangle with all corners on the rim would
            // sample only the outermost texel row and bleed neighbouring atlas sprites into it.
            List<Quad> quads = new ArrayList<Quad>();
            quads.add(lidTriangle(v1, v2, v3, isBottom));
            quads.add(lidTriangle(v1, v3, v4, isBottom));
            quads.add(lidTriangle(v1, v4, v5, isBottom));
            quads.add(lidTriangle(v1, v5, v6, isBottom));
            List<Quad> transformed = new ArrayList<Quad>();
            for (Quad q : quads) {
                transformed.add(q.rotate(rotation).rotateUV(quadrant).sprite(isBottom ? spriteBottom : spriteTop));
            }
            result.add(transformed);
        }
        return result;
    }

    private static Quad lidTriangle(Vertex center, Vertex a, Vertex b, boolean isBottom) {
        return isBottom ? new Quad(center, b, a, a) : new Quad(center, a, b, b);
    }

    @SuppressWarnings("unchecked")
    protected List<List<Quad>> lidSquare(double y, boolean isBottom) {
        List<List<Quad>> result = new ArrayList<List<Quad>>();
        for (int quadrant = 0; quadrant < 4; quadrant++) {
            Rotation rotation = baseRotation(axis).plus(quadrantRotations[quadrant]);
            Quad quad = Quad.horizontalRectangle(0.0, 0.0, 0.5, 0.5, y)
                    .clampUV(0.0, 0.5, 0.0, 0.5)
                    .rotate(rotation)
                    .rotateUV(quadrant)
                    .sprite(isBottom ? spriteBottom : spriteTop);
            if (isBottom) {
                quad = quad.getFlipped();
            }
            List<Quad> list = new ArrayList<Quad>();
            list.add(quad);
            result.add(list);
        }
        return result;
    }

    protected List<Quad> extendTop(List<Quad> quads, double size) {
        List<Quad> result = new ArrayList<Quad>();
        for (final Quad q : quads) {
            result.add(q.clampUV(-0.5, 0.5, 0.5 - size, 0.5).transformV(v -> {
                if (v.xyz.y > 0.501) {
                    return v.copy(v.xyz.times(zProtectionScale), v.uv, v.color, v.normal);
                }
                return v;
            }));
        }
        return result;
    }

    protected List<Quad> extendBottom(List<Quad> quads, double size) {
        List<Quad> result = new ArrayList<Quad>();
        for (final Quad q : quads) {
            result.add(q.clampUV(-0.5, 0.5, -0.5, -0.5 + size).transformV(v -> {
                if (v.xyz.y < -0.501) {
                    return v.copy(v.xyz.times(zProtectionScale), v.uv, v.color, v.normal);
                }
                return v;
            }));
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    protected List<HalfBakedQuad>[] buildSides(List<Quad> quads, int quadsPerSprite) {
        List<HalfBakedQuad>[] result = new List[4];
        for (int quadrant = 0; quadrant < 4; quadrant++) {
            Rotation rotation = baseRotation(axis).plus(quadrantRotations[quadrant]);
            List<Quad> rotated = new ArrayList<Quad>();
            for (Quad q : quads) {
                rotated.add(q.rotate(rotation));
            }
            for (int idx = 0; idx < rotated.size(); idx++) {
                if (idx % (2 * quadsPerSprite) >= quadsPerSprite) {
                    rotated.set(idx, rotated.get(idx).sprite(spriteRight));
                } else {
                    rotated.set(idx, rotated.get(idx).sprite(spriteLeft));
                }
            }
            result[quadrant] = HalfBaked.bake(rotated, false);
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    protected List<HalfBakedQuad>[] bakeLids(List<List<Quad>> lids) {
        List<HalfBakedQuad>[] result = new List[4];
        for (int i = 0; i < 4; i++) {
            result[i] = HalfBaked.bake(lids.get(i), false);
        }
        return result;
    }

    public List<HalfBakedQuad> flatTop(ColumnLayerData.SpecialRender.QuadrantType[] quadrantTypes, int quadrant) {
        switch (quadrantTypes[quadrant]) {
            case SMALL_RADIUS:
                return lidTopRoundSmall[quadrant];
            case LARGE_RADIUS:
                return lidTopRoundLarge[quadrant];
            case SQUARE:
            case INVISIBLE:
            default:
                return lidTopSquare[quadrant];
        }
    }

    public List<HalfBakedQuad> flatBottom(ColumnLayerData.SpecialRender.QuadrantType[] quadrantTypes, int quadrant) {
        switch (quadrantTypes[quadrant]) {
            case SMALL_RADIUS:
                return lidBottomRoundSmall[quadrant];
            case LARGE_RADIUS:
                return lidBottomRoundLarge[quadrant];
            case SQUARE:
            case INVISIBLE:
            default:
                return lidBottomSquare[quadrant];
        }
    }

    public List<HalfBakedQuad> extendTop(ColumnLayerData.SpecialRender.QuadrantType[] quadrantTypes, int quadrant) {
        switch (quadrantTypes[quadrant]) {
            case SMALL_RADIUS:
                return sideExtendTopRoundSmall[quadrant];
            case LARGE_RADIUS:
                return sideExtendTopRoundLarge[quadrant];
            case SQUARE:
            case INVISIBLE:
            default:
                return sideExtendTopSquare[quadrant];
        }
    }

    public List<HalfBakedQuad> extendBottom(ColumnLayerData.SpecialRender.QuadrantType[] quadrantTypes, int quadrant) {
        switch (quadrantTypes[quadrant]) {
            case SMALL_RADIUS:
                return sideExtendBottomRoundSmall[quadrant];
            case LARGE_RADIUS:
                return sideExtendBottomRoundLarge[quadrant];
            case SQUARE:
            case INVISIBLE:
            default:
                return sideExtendBottomSquare[quadrant];
        }
    }
}