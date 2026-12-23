package mods.betterfoliage.render.lighting;

import mods.betterfoliage.chunk.BlockContext;
import mods.betterfoliage.mixin.ModelBlockRendererAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;

import java.util.Objects;

public final class VanillaAoCalculation {

    public static final boolean OCCLUSION_OFFSET_FIX = true;

    private VanillaAoCalculation() {}

    public static final class LightingData {
        public int packedLight = 0;
        public float colorMultiplier = 1.0f;

        public LightingData() {}

        public LightingData(int packedLight, float colorMultiplier) {
            this.packedLight = packedLight;
            this.colorMultiplier = colorMultiplier;
        }

        public void mixFrom(LightingData corner, LightingData side1, LightingData side2, LightingData center) {
            colorMultiplier =
                    (center.colorMultiplier + side1.colorMultiplier + side2.colorMultiplier + corner.colorMultiplier) * 0.25f;
            int sum = center.packedLight
                    + (side1.packedLight != 0 ? side1.packedLight : center.packedLight)
                    + (side2.packedLight != 0 ? side2.packedLight : center.packedLight)
                    + (corner.packedLight != 0 ? corner.packedLight : center.packedLight);
            packedLight = (sum >> 2) & 0xFF00FF;
        }

        public LightingData copy() {
            return new LightingData(packedLight, colorMultiplier);
        }

        public LightingData copy(int packedLight, float colorMultiplier) {
            return new LightingData(packedLight, colorMultiplier);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof LightingData)) return false;
            LightingData that = (LightingData) o;
            return packedLight == that.packedLight && Float.compare(that.colorMultiplier, colorMultiplier) == 0;
        }

        @Override
        public int hashCode() {
            return Objects.hash(packedLight, colorMultiplier);
        }

        @Override
        public String toString() {
            return "LightingData(packedLight=" + packedLight + ", colorMultiplier=" + colorMultiplier + ")";
        }
    }

    public static class VanillaAoCalculator {
        public BlockAndTintGetter world;
        public BlockPos blockPos;
        public BlockPos lightPos;

        private final LightProbe probe = new LightProbe(ModelBlockRendererAccessor.betterfoliage$getCache().get());

        public final boolean[] isValid = new boolean[6];
        public final LightingData[] aoData = new LightingData[24];

        private final LightingData centerAo = new LightingData();
        private final LightingData[] sideAo = new LightingData[]{
                new LightingData(), new LightingData(), new LightingData(), new LightingData()
        };
        private final LightingData[] cornerAo = new LightingData[]{
                new LightingData(), new LightingData(), new LightingData(), new LightingData()
        };
        private final boolean[] isOccluded = new boolean[4];

        public VanillaAoCalculator() {
            for (int i = 0; i < aoData.length; i++) {
                aoData[i] = new LightingData();
            }
        }

        public void reset(BlockContext.BlockCtx ctx) {
            world = ctx.getWorld();
            blockPos = ctx.getPos();
            lightPos = ctx.getPos();
            for (int i = 0; i < 6; i++) {
                isValid[i] = false;
            }
        }

        public void fillLightData(Direction lightFace, Boolean isOpaque) {
            if (!isValid[lightFace.ordinal()]) {
                calculate(lightFace, isOpaque);
            }
        }

        public void fillLightData(Direction lightFace) {
            fillLightData(lightFace, null);
        }

        private void calculate(Direction lightFace, Boolean forceFull) {
            if (isValid[lightFace.ordinal()]) {
                return;
            }
            AoSideHelper sideHelper = AoSideHelper.forSide[lightFace.ordinal()];

            boolean isFullBlock = forceFull != null
                    ? forceFull
                    : world.getBlockState(blockPos).isCollisionShapeFullBlock(world, blockPos);

            BlockPos lightOrigin = isFullBlock ? lightPos.relative(lightFace) : lightPos;

            if (isFullBlock && isFacingSolidBlock(lightFace, lightOrigin)) {
                return;
            }

            probe.position(new PosMutator() {
                @Override
                public void mutate(BlockPos.MutableBlockPos pos) {
                    pos.set(lightOrigin);
                }
            }).writeTo(centerAo);
            if (!isFullBlock) {
                LightProbe moved = probe.position(new PosMutator() {
                    @Override
                    public void mutate(BlockPos.MutableBlockPos pos) {
                        pos.move(lightFace);
                    }
                });
                if (!moved.state.isSolidRender(world, moved.pos)) {
                    centerAo.packedLight = moved.getPackedLight();
                }
            }

            for (int sideIdx = 0; sideIdx < sideHelper.sides.length; sideIdx++) {
                final Direction sideDir = sideHelper.sides[sideIdx];
                probe.position(new PosMutator() {
                    @Override
                    public void mutate(BlockPos.MutableBlockPos pos) {
                        pos.set(lightOrigin).move(sideDir);
                    }
                }).writeTo(sideAo[sideIdx]);
                if (!OCCLUSION_OFFSET_FIX) {
                    probe.position(new PosMutator() {
                        @Override
                        public void mutate(BlockPos.MutableBlockPos pos) {
                            pos.move(lightFace);
                        }
                    });
                }
                isOccluded[sideIdx] = probe.isNonTransparent();
            }

            for (int cornerIdx = 0; cornerIdx < AoSideHelper.faceCornersIdx.length; cornerIdx++) {
                final int cIdx = cornerIdx;
                mods.betterfoliage.util.Collections.Pair<Integer, Integer> sideIndices =
                        AoSideHelper.faceCornersIdx[cornerIdx];
                boolean bothOccluded = isOccluded[sideIndices.first] && isOccluded[sideIndices.second];
                if (bothOccluded) {
                    LightingData copyFrom = sideAo[sideIndices.first];
                    cornerAo[cornerIdx].packedLight = copyFrom.packedLight;
                    cornerAo[cornerIdx].colorMultiplier = copyFrom.colorMultiplier;
                } else {
                    probe.position(new PosMutator() {
                        @Override
                        public void mutate(BlockPos.MutableBlockPos pos) {
                            pos.set(lightOrigin)
                                    .move(sideHelper.sides[sideIndices.first])
                                    .move(sideHelper.sides[sideIndices.second]);
                        }
                    }).writeTo(cornerAo[cIdx]);
                }
            }

            for (int cornerIdx = 0; cornerIdx < AoSideHelper.faceCornersIdx.length; cornerIdx++) {
                mods.betterfoliage.util.Collections.Pair<Integer, Integer> sideIndices =
                        AoSideHelper.faceCornersIdx[cornerIdx];
                int aoIdx = sideHelper.aoIndex[cornerIdx];
                aoData[aoIdx].mixFrom(
                        cornerAo[cornerIdx],
                        sideAo[sideIndices.first],
                        sideAo[sideIndices.second],
                        centerAo);
            }
            isValid[lightFace.ordinal()] = true;
        }

        /**
         * Faces pressed against a solid block (e.g. round log sides) are only visible through the rounding.
         * The solid block holds no light, so light the whole face from the block itself instead, if it has any.
         */
        private boolean isFacingSolidBlock(Direction lightFace, BlockPos lightOrigin) {
            probe.position(new PosMutator() {
                @Override
                public void mutate(BlockPos.MutableBlockPos pos) {
                    pos.set(lightOrigin);
                }
            });
            if (!probe.state.isSolidRender(world, probe.pos)) {
                return false;
            }
            // Full cubes like leaves shade themselves at 0.2, which would make the face nearly black
            float facingShade = probe.getColorMultiplier();
            probe.position(new PosMutator() {
                @Override
                public void mutate(BlockPos.MutableBlockPos pos) {
                    pos.set(lightPos);
                }
            }).writeTo(centerAo);
            if (centerAo.packedLight == 0) {
                return false;
            }
            centerAo.colorMultiplier = Math.max(centerAo.colorMultiplier, facingShade);
            for (int aoIdx : AoSideHelper.forSide[lightFace.ordinal()].aoIndex) {
                aoData[aoIdx].packedLight = centerAo.packedLight;
                aoData[aoIdx].colorMultiplier = centerAo.colorMultiplier;
            }
            isValid[lightFace.ordinal()] = true;
            return true;
        }

        private interface PosMutator {
            void mutate(BlockPos.MutableBlockPos pos);
        }

        public class LightProbe {
            public final ModelBlockRenderer.Cache cache;
            public BlockState state;
            public final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

            public LightProbe(ModelBlockRenderer.Cache cache) {
                this.cache = cache;
            }

            public int getPackedLight() {
                return cache.getLightColor(state, world, pos);
            }

            public float getColorMultiplier() {
                return cache.getShadeBrightness(state, world, pos);
            }

            public boolean isNonTransparent() {
                return state.getLightBlock(world, pos) > 0;
            }

            public LightProbe writeTo(LightingData data) {
                data.packedLight = getPackedLight();
                data.colorMultiplier = getColorMultiplier();
                return this;
            }

            public LightProbe position(PosMutator func) {
                func.mutate(pos);
                state = world.getBlockState(pos);
                return this;
            }
        }
    }
}