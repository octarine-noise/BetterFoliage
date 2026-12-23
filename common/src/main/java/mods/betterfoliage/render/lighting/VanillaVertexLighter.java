package mods.betterfoliage.render.lighting;

import mods.betterfoliage.integration.ShadersModIntegration;
import mods.betterfoliage.model.HalfBaked.HalfBakedQuad;
import mods.betterfoliage.model.Quads.Vertex;
import mods.betterfoliage.util.Collections;
import mods.betterfoliage.util.Geometry;
import mods.betterfoliage.util.Geometry.Double3;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Direction;

import java.util.function.Function;

import static net.minecraft.core.Direction.DOWN;
import static net.minecraft.core.Direction.EAST;
import static net.minecraft.core.Direction.NORTH;
import static net.minecraft.core.Direction.SOUTH;
import static net.minecraft.core.Direction.UP;
import static net.minecraft.core.Direction.WEST;

public abstract class VanillaVertexLighter {

    public abstract void updateLightmapAndColor(HalfBakedQuad quad, VanillaQuadLighting lighting);

    protected void updateWithCornerAo(
            HalfBakedQuad quad,
            VanillaQuadLighting lighting,
            Function<Double3, Integer> func) {
        Vertex[] verts = quad.raw.verts;
        for (int idx = 0; idx < verts.length; idx++) {
            Integer corner = func.apply(verts[idx].xyz);
            if (corner != null) {
                VanillaAoCalculation.LightingData ao = lighting.calc.aoData[corner];
                lighting.packedLight[idx] = ao.packedLight;
                lighting.colorMultiplier[idx] = ao.colorMultiplier;
            }
        }
    }

    public static Integer nearestCornerOnFace(Double3 pos, Direction face) {
        int cornerUndir = AoSideHelper.getCornerUndir(pos.x, pos.y, pos.z);
        return AoSideHelper.boxCornersDirFromUndir[face.ordinal()][cornerUndir];
    }

    public static Collections.Pair<Direction, Direction> getAngles45(HalfBakedQuad quad) {
        Double3 normal = quad.raw.getNormal();
        Direction.Axis zeroAxis;
        if (Math.abs(normal.x) < Geometry.EPSILON_ZERO) {
            zeroAxis = Direction.Axis.X;
        } else if (Math.abs(normal.y) < Geometry.EPSILON_ZERO) {
            zeroAxis = Direction.Axis.Y;
        } else if (Math.abs(normal.z) < Geometry.EPSILON_ZERO) {
            zeroAxis = Direction.Axis.Z;
        } else {
            return null;
        }
        double diff;
        switch (zeroAxis) {
            case X:
                diff = Math.abs(Math.abs(normal.y) - Math.abs(normal.z));
                break;
            case Y:
                diff = Math.abs(Math.abs(normal.x) - Math.abs(normal.z));
                break;
            case Z:
                diff = Math.abs(Math.abs(normal.x) - Math.abs(normal.y));
                break;
            default:
                return null;
        }
        if (diff > Geometry.EPSILON_ZERO) {
            return null;
        }
        switch (zeroAxis) {
            case X:
                return Collections.Pair.of(normal.y > 0.0f ? UP : DOWN, normal.z > 0.0f ? SOUTH : NORTH);
            case Y:
                return Collections.Pair.of(normal.x > 0.0f ? EAST : WEST, normal.z > 0.0f ? SOUTH : NORTH);
            case Z:
                return Collections.Pair.of(normal.x > 0.0f ? EAST : WEST, normal.y > 0.0f ? UP : DOWN);
            default:
                return null;
        }
    }

    public static Direction getNormalFace(HalfBakedQuad quad) {
        Double3 normal = quad.raw.getNormal();
        if (normal.x > Geometry.EPSILON_ONE) {
            return EAST;
        }
        if (normal.x < -Geometry.EPSILON_ONE) {
            return WEST;
        }
        if (normal.y > Geometry.EPSILON_ONE) {
            return UP;
        }
        if (normal.y < -Geometry.EPSILON_ONE) {
            return DOWN;
        }
        if (normal.z > Geometry.EPSILON_ONE) {
            return SOUTH;
        }
        if (normal.z < -Geometry.EPSILON_ONE) {
            return NORTH;
        }
        return null;
    }

    public static double faceDistance(Direction face, Double3 pos) {
        switch (face) {
            case WEST:
                return pos.x;
            case EAST:
                return 1.0 - pos.x;
            case DOWN:
                return pos.y;
            case UP:
                return 1.0 - pos.y;
            case NORTH:
                return pos.z;
            case SOUTH:
                return 1.0 - pos.z;
            default:
                return 0.0;
        }
    }

    public static class VanillaQuadLighting {
        public final int[] packedLight = new int[4];
        public final float[] colorMultiplier = new float[4];
        public final float[] tint = new float[3];

        public final VanillaAoCalculation.VanillaAoCalculator calc = new VanillaAoCalculation.VanillaAoCalculator();
        public BlockColors blockColors;

        public void updateBlockTint(int tintIndex) {
            if (tintIndex == -1) {
                tint[0] = 1.0f;
                tint[1] = 1.0f;
                tint[2] = 1.0f;
            } else {
                BlockState state = calc.world.getBlockState(calc.blockPos);
                BlockTintSource source = blockColors.getTintSource(state, tintIndex);
                int blockTint = source == null ? -1 : source.colorInWorld(state, calc.world, calc.blockPos);
                tint[0] = ((blockTint >> 16) & 255) / 255.0f;
                tint[1] = ((blockTint >> 8) & 255) / 255.0f;
                tint[2] = (blockTint & 255) / 255.0f;
            }
        }

        public void applyDiffuseLighting(Direction face) {
            applyShade(ShadersModIntegration.diffuseShades[face.ordinal()]);
        }

        public void applyShade(float factor) {
            tint[0] *= factor;
            tint[1] *= factor;
            tint[2] *= factor;
        }

        public float worldShade(Direction face) {
            return calc.world.cardinalLighting().byFace(face);
        }

        public VanillaAoCalculation.VanillaAoCalculator getCalc() {
            return calc;
        }

        public void setBlockColors(BlockColors blockColors) {
            this.blockColors = blockColors;
        }
    }

    public static final class VanillaFullBlockLighting extends VanillaVertexLighter {
        public static final VanillaFullBlockLighting INSTANCE = new VanillaFullBlockLighting();

        private VanillaFullBlockLighting() {}

        @Override
        public void updateLightmapAndColor(HalfBakedQuad quad, VanillaQuadLighting lighting) {
            Direction face = quad.raw.face();
            lighting.calc.fillLightData(face, true);
            updateWithCornerAo(quad, lighting, new Function<Double3, Integer>() {
                @Override
                public Integer apply(Double3 v) {
                    return nearestCornerOnFace(v, face);
                }
            });
            lighting.updateBlockTint(quad.baked.materialInfo().tintIndex());
            if (quad.baked.materialInfo().shadeDirectionOverride() == null) {
                lighting.applyDiffuseLighting(face);
            }
        }
    }

    public static final class RoundLeafLightingPreferUp extends VanillaVertexLighter {
        public static final RoundLeafLightingPreferUp INSTANCE = new RoundLeafLightingPreferUp();

        private RoundLeafLightingPreferUp() {}

        @Override
        public void updateLightmapAndColor(HalfBakedQuad quad, VanillaQuadLighting lighting) {
            final Collections.Pair<Direction, Direction> normalFaces = getAngles45(quad);
            if (normalFaces == null) {
                return;
            }
            lighting.calc.fillLightData(normalFaces.first);
            lighting.calc.fillLightData(normalFaces.second);
            if (normalFaces.first != UP && normalFaces.second != UP) {
                lighting.calc.fillLightData(UP);
            }
            updateWithCornerAo(quad, lighting, new Function<Double3, Integer>() {
                @Override
                public Integer apply(final Double3 vertex) {
                    boolean isUp = vertex.y > 0.5f;
                    int cornerUndir = AoSideHelper.getCornerUndir(vertex.x, vertex.y, vertex.z);
                    Direction preferredFace = isUp ? UP : Collections.minBy(normalFaces, new java.util.function.Function<Direction, Double>() {
                        @Override
                        public Double apply(Direction face) {
                            return faceDistance(face, vertex);
                        }
                    });
                    return AoSideHelper.boxCornersDirFromUndir[preferredFace.ordinal()][cornerUndir];
                }
            });
            lighting.updateBlockTint(quad.baked.materialInfo().tintIndex());
        }
    }

    public static final class RoundLeafLighting extends VanillaVertexLighter {
        public static final RoundLeafLighting INSTANCE = new RoundLeafLighting();

        private RoundLeafLighting() {}

        @Override
        public void updateLightmapAndColor(HalfBakedQuad quad, VanillaQuadLighting lighting) {
            final Collections.Pair<Direction, Direction> normalFaces = getAngles45(quad);
            if (normalFaces == null) {
                return;
            }
            lighting.calc.fillLightData(normalFaces.first);
            lighting.calc.fillLightData(normalFaces.second);
            updateWithCornerAo(quad, lighting, new Function<Double3, Integer>() {
                @Override
                public Integer apply(final Double3 vertex) {
                    int cornerUndir = AoSideHelper.getCornerUndir(vertex.x, vertex.y, vertex.z);
                    Direction preferredFace = Collections.minBy(normalFaces, new java.util.function.Function<Direction, Double>() {
                        @Override
                        public Double apply(Direction face) {
                            return faceDistance(face, vertex);
                        }
                    });
                    return AoSideHelper.boxCornersDirFromUndir[preferredFace.ordinal()][cornerUndir];
                }
            });
            lighting.updateBlockTint(quad.baked.materialInfo().tintIndex());
        }
    }

    public static class LightingPreferredFace extends VanillaVertexLighter {
        public final Direction face;

        public LightingPreferredFace(Direction face) {
            this.face = face;
        }

        @Override
        public void updateLightmapAndColor(HalfBakedQuad quad, VanillaQuadLighting lighting) {
            lighting.calc.fillLightData(face);
            updateWithCornerAo(quad, lighting, new Function<Double3, Integer>() {
                @Override
                public Integer apply(Double3 v) {
                    return nearestCornerOnFace(v, face);
                }
            });
            lighting.updateBlockTint(quad.baked.materialInfo().tintIndex());
        }
    }

    public static final class ColumnLighting extends VanillaVertexLighter {
        public static final ColumnLighting INSTANCE = new ColumnLighting();

        private ColumnLighting() {}

        @Override
        public void updateLightmapAndColor(HalfBakedQuad quad, VanillaQuadLighting lighting) {
            Direction cardinalFace = getNormalFace(quad);
            if (cardinalFace != null) {
                lighting.calc.fillLightData(cardinalFace);
                updateWithCornerAo(quad, lighting, new Function<Double3, Integer>() {
                    @Override
                    public Integer apply(Double3 v) {
                        return nearestCornerOnFace(v, cardinalFace);
                    }
                });
                lighting.updateBlockTint(quad.baked.materialInfo().tintIndex());
                lighting.applyShade(lighting.worldShade(cardinalFace));
                return;
            }
            final Collections.Pair<Direction, Direction> angles = getAngles45(quad);
            if (angles != null) {
                lighting.calc.fillLightData(angles.first);
                lighting.calc.fillLightData(angles.second);
                Vertex[] verts = quad.raw.verts;
                boolean angleLightingOk = true;
                for (int idx = 0; idx < verts.length; idx++) {
                    Double3 vertex = verts[idx].xyz;
                    int cornerUndir = AoSideHelper.getCornerUndir(vertex.x, vertex.y, vertex.z);
                    Integer cornerDir1 = AoSideHelper.boxCornersDirFromUndir[angles.first.ordinal()][cornerUndir];
                    Integer cornerDir2 = AoSideHelper.boxCornersDirFromUndir[angles.second.ordinal()][cornerUndir];
                    if (cornerDir1 == null || cornerDir2 == null) {
                        angleLightingOk = false;
                        break;
                    }
                    VanillaAoCalculation.LightingData ao1 = lighting.calc.aoData[cornerDir1];
                    VanillaAoCalculation.LightingData ao2 = lighting.calc.aoData[cornerDir2];
                    lighting.packedLight[idx] = ((ao1.packedLight + ao2.packedLight) >> 1) & 0xFF00FF;
                    lighting.colorMultiplier[idx] = (ao1.colorMultiplier + ao2.colorMultiplier) * 0.5f;
                }
                if (angleLightingOk) {
                    lighting.updateBlockTint(quad.baked.materialInfo().tintIndex());
                    lighting.applyShade((lighting.worldShade(angles.first) + lighting.worldShade(angles.second)) * 0.5f);
                    return;
                }
            }
            final Direction fallbackFace = quad.raw.face();
            updateWithCornerAo(quad, lighting, new Function<Double3, Integer>() {
                @Override
                public Integer apply(Double3 v) {
                    return nearestCornerOnFace(v, fallbackFace);
                }
            });
            lighting.updateBlockTint(quad.baked.materialInfo().tintIndex());
            lighting.applyShade(lighting.worldShade(fallbackFace));
        }
    }
}