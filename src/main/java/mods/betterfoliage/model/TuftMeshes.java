package mods.betterfoliage.model;

import mods.betterfoliage.model.HalfBaked.HalfBakedQuad;
import mods.betterfoliage.model.Quads.Color;
import mods.betterfoliage.model.Quads.Quad;
import mods.betterfoliage.util.Geometry;
import mods.betterfoliage.util.Geometry.Double3;
import mods.betterfoliage.util.Misc;
import mods.betterfoliage.util.Random;
import mods.betterfoliage.util.Sprites.Atlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

import java.lang.Math;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.IntFunction;

public final class TuftMeshes {

    private TuftMeshes() {
    }

    public static final class TuftShapeKey {
        public final double size;
        public final double height;
        public final Double3 offset;
        public final boolean flipU1;
        public final boolean flipU2;

        public TuftShapeKey(double size, double height, Double3 offset, boolean flipU1, boolean flipU2) {
            this.size = size;
            this.height = height;
            this.offset = offset;
            this.flipU1 = flipU1;
            this.flipU2 = flipU2;
        }

        public TuftShapeKey copy(double size, double height, Double3 offset, boolean flipU1, boolean flipU2) {
            return new TuftShapeKey(size, height, offset, flipU1, flipU2);
        }

        public TuftShapeKey copy() {
            return copy(size, height, offset, flipU1, flipU2);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof TuftShapeKey)) return false;
            TuftShapeKey that = (TuftShapeKey) o;
            return Double.compare(that.size, size) == 0
                    && Double.compare(that.height, height) == 0
                    && flipU1 == that.flipU1
                    && flipU2 == that.flipU2
                    && Objects.equals(offset, that.offset);
        }

        @Override
        public int hashCode() {
            return Objects.hash(size, height, offset, flipU1, flipU2);
        }

        @Override
        public String toString() {
            return "TuftShapeKey(size=" + size + ", height=" + height + ", offset=" + offset
                    + ", flipU1=" + flipU1 + ", flipU2=" + flipU2 + ")";
        }
    }

    public static Double3 xzDisk(int modelIdx) {
        double angle = Misc.PI2 * modelIdx / 64.0;
        return new Double3(Math.cos(angle), 0.0, Math.sin(angle));
    }

    public static TuftShapeKey[] tuftShapeSet(double size, double heightMin, double heightMax, double hOffset) {
        TuftShapeKey[] result = new TuftShapeKey[64];
        for (int idx = 0; idx < 64; idx++) {
            result[idx] = new TuftShapeKey(
                    size,
                    Random.randomD(heightMin, heightMax),
                    xzDisk(idx).times(Random.randomD(hOffset / 2.0, hOffset)),
                    Random.randomB(),
                    Random.randomB()
            );
        }
        return result;
    }

    public static Quad tuftQuadSingle(double size, double height, boolean flipU) {
        return Quad.verticalRectangle(-0.5 * size, 0.5 * size, 0.5 * size, -0.5 * size, 0.5, 0.5 + height)
                .mirrorUV(flipU, false);
    }

    public static List<List<Quad>> tuftModelSet(
            TuftShapeKey[] shapes,
            Color color,
            int tint,
            IntFunction<TextureAtlasSprite> spriteGetter
    ) {
        List<List<Quad>> result = new ArrayList<>(shapes.length);
        for (int idx = 0; idx < shapes.length; idx++) {
            TuftShapeKey shape = shapes[idx];
            List<Quad> quads = new ArrayList<>();
            quads.add(tuftQuadSingle(shape.size, shape.height, shape.flipU1));
            quads.add(tuftQuadSingle(shape.size, shape.height, shape.flipU2).rotate(Geometry.rot(Direction.UP)));
            List<Quad> moved = new ArrayList<>();
            for (Quad quad : quads) {
                moved.add(quad.move(shape.offset));
            }
            List<Quad> colored = new ArrayList<>();
            for (Quad quad : moved) {
                colored.add(quad.color(color).colorIndex(tint));
            }
            List<Quad> textured = new ArrayList<>();
            for (Quad quad : colored) {
                textured.add(quad.sprite(spriteGetter.apply(idx)));
            }
            result.add(textured);
        }
        return result;
    }

    public static List<HalfBakedQuad> fullCubeTextured(ResourceLocation spriteLocation, int tintIndex, boolean scrambleUV) {
        TextureAtlasSprite sprite = Atlas.BLOCKS.get(spriteLocation);
        List<HalfBakedQuad> result = new ArrayList<>();
        for (Direction direction : Geometry.allDirections) {
            Quad quad = Quad.faceQuad(direction);
            if (scrambleUV) {
                quad = quad.rotateUV(Random.randomI(0, 4));
            }
            quad = quad.sprite(sprite).colorIndex(tintIndex);
            result.addAll(HalfBaked.bake(java.util.Collections.singletonList(quad), true));
        }
        return result;
    }

    public static List<HalfBakedQuad> fullCubeTextured(ResourceLocation spriteLocation, int tintIndex) {
        return fullCubeTextured(spriteLocation, tintIndex, true);
    }

    public static List<List<Quad>> crossModelsRaw(int num, double size, double hOffset, double vOffset) {
        List<List<Quad>> result = new ArrayList<>();
        for (int idx = 0; idx < num; idx++) {
            List<Quad> quads = new ArrayList<>();
            quads.add(Quad.verticalRectangle(-0.5, 0.5, 0.5, -0.5, -0.5 * 1.41, 0.5 * 1.41));
            quads.add(Quad.verticalRectangle(-0.5, 0.5, 0.5, -0.5, -0.5 * 1.41, 0.5 * 1.41)
                    .rotate(Geometry.rot(Direction.UP)));
            List<Quad> scaled = new ArrayList<>();
            for (Quad quad : quads) {
                scaled.add(quad.scale(size));
            }
            List<Quad> shifted = new ArrayList<>();
            for (Quad quad : scaled) {
                shifted.add(quad.move(xzDisk(idx).times(hOffset)));
            }
            List<Quad> offset = new ArrayList<>();
            for (Quad quad : shifted) {
                offset.add(quad.move(Geometry.vec(Direction.UP).times(Random.randomD(-1.0, 1.0) * vOffset)));
            }
            result.add(offset);
        }
        return result;
    }

    public static List<HalfBakedQuad> crossModelSingle(
            List<Quad> base,
            TextureAtlasSprite sprite,
            Color color,
            int tint,
            boolean scrambleUV
    ) {
        List<Quad> processed = new ArrayList<>();
        for (Quad quad : base) {
            if (scrambleUV) {
                processed.add(quad.scrambleUV(Random.random, true, true, true));
            } else {
                processed.add(quad);
            }
        }
        List<Quad> colored = new ArrayList<>();
        for (Quad quad : processed) {
            colored.add(quad.color(color).colorIndex(tint));
        }
        List<Quad> textured = new ArrayList<>();
        for (int idx = 0; idx < colored.size(); idx++) {
            textured.add(colored.get(idx).sprite(sprite));
        }
        return HalfBaked.bake(withOpposites(textured), false);
    }

    public static List<HalfBakedQuad>[] crossModelsTextured(
            Iterable<List<Quad>> leafBase,
            Color color,
            int tint,
            boolean scrambleUV,
            IntFunction<ResourceLocation> spriteGetter
    ) {
        List<List<HalfBakedQuad>> baked = new ArrayList<>();
        int idx = 0;
        for (List<Quad> leaf : leafBase) {
            baked.add(crossModelSingle(leaf, Atlas.BLOCKS.get(spriteGetter.apply(idx)), color, tint, scrambleUV));
            idx++;
        }
        @SuppressWarnings("unchecked")
        List<HalfBakedQuad>[] result = baked.toArray(new List[0]);
        return result;
    }

    public static List<Quad> withOpposites(Iterable<Quad> quads) {
        List<Quad> result = new ArrayList<>();
        for (Quad quad : quads) {
            result.add(quad);
            result.add(quad.getFlipped());
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    public static List<HalfBakedQuad>[] buildTufts(Iterable<List<Quad>> quadLists, boolean applyDiffuseLighting) {
        List<List<HalfBakedQuad>> baked = new ArrayList<>();
        for (List<Quad> quads : quadLists) {
            baked.add(HalfBaked.bake(withOpposites(quads), applyDiffuseLighting));
        }
        return baked.toArray(new List[0]);
    }

    public static List<HalfBakedQuad>[] buildTufts(Iterable<List<Quad>> quadLists) {
        return buildTufts(quadLists, false);
    }

    public static List<List<Quad>> transform(Iterable<List<Quad>> quadLists, QuadTransform transform) {
        List<List<Quad>> result = new ArrayList<>();
        int idx = 0;
        for (List<Quad> quadList : quadLists) {
            List<Quad> transformed = new ArrayList<>();
            for (Quad quad : quadList) {
                transformed.add(transform.apply(quad, idx));
            }
            result.add(transformed);
            idx++;
        }
        return result;
    }

    @FunctionalInterface
    public interface QuadTransform {
        Quad apply(Quad quad, int index);
    }
}