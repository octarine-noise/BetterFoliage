package mods.betterfoliage;

import net.minecraft.world.World;
import mods.betterfoliage.chunk.Overlay.ChunkOverlayManager;
import mods.betterfoliage.config.MainConfig;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.model.SpecialRenderModels.WeightedModelWrapper;
import mods.betterfoliage.render.block.vanilla.RoundLog;
import mods.betterfoliage.render.particle.FallingLeaves;
import mods.betterfoliage.render.particle.LeafParticleRegistry.LeafBlockModel;
import mods.betterfoliage.render.particle.RisingSouls;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.LightType;

import java.util.Random;

public final class Hooks {

    private Hooks() {
    }

    public static float getAmbientOcclusionLightValueOverride(float original, BlockState state) {
        if (MainConfig.Config.enabled.get()
                && MainConfig.Config.roundLogs.enabled.get()
                && BetterFoliage.blockTypes.hasTyped(state, RoundLog.RoundLogKey.class)) {
            return (float) MainConfig.Config.roundLogs.dimming.get();
        }
        return original;
    }

    public static void onClientBlockChanged(
            ClientWorld worldClient,
            BlockPos pos,
            BlockState oldState,
            BlockState newState,
            int flags
    ) {
        ChunkOverlayManager.INSTANCE.onBlockChange(worldClient, pos);
    }

    public static void onRandomDisplayTick(ClientWorld world, BlockPos pos, Random random) {
        BlockState state = world.getBlockState(pos);
        if (MainConfig.Config.enabled.get()
                && MainConfig.Config.risingSoul.enabled.get()
                && state.getBlock() == Blocks.SOUL_SAND
                && world.getBlockState(pos.relative(Direction.UP)).isAir()
                && Math.random() < MainConfig.Config.risingSoul.chance.get()) {
            new RisingSouls.RisingSoulParticle(world, pos).addIfValid();
        }

        if (MainConfig.Config.enabled.get()
                && MainConfig.Config.fallingLeaves.enabled.get()
                && random.nextDouble() < MainConfig.Config.fallingLeaves.chance.get()
                && world.getBlockState(pos.relative(Direction.DOWN)).isAir()) {
            SpecialRenderModel renderModel = getActualRenderModel(world, pos, state, random);
            if (renderModel instanceof LeafBlockModel) {
                LeafBlockModel leafModel = (LeafBlockModel) renderModel;
                int blockColor = Minecraft.getInstance().getBlockColors().getColor(state, world, pos, 0);
                new FallingLeaves.FallingLeafParticle(world, pos, leafModel.getKey(), blockColor, random).addIfValid();
            }
        }
    }

    public static VoxelShape getVoxelShapeOverride(BlockState state, IBlockReader reader, BlockPos pos, Direction dir) {
        if (MainConfig.Config.enabled.get()
                && MainConfig.Config.roundLogs.enabled.get()
                && BetterFoliage.blockTypes.hasTyped(state, RoundLog.RoundLogKey.class)) {
            return VoxelShapes.empty();
        }
        return state.getFaceOcclusionShape(reader, pos, dir);
    }

    public static boolean isRoundLogNeighbor(IBlockReader world, BlockPos pos, Direction face) {
        return MainConfig.Config.enabled.get()
                && MainConfig.Config.roundLogs.enabled.get()
                && BetterFoliage.blockTypes.hasTyped(world.getBlockState(pos.relative(face)), RoundLog.RoundLogKey.class);
    }

    public static boolean isRoundLog(IBlockReader world, BlockPos pos) {
        return MainConfig.Config.enabled.get()
                && MainConfig.Config.roundLogs.enabled.get()
                && BetterFoliage.blockTypes.hasTyped(world.getBlockState(pos), RoundLog.RoundLogKey.class);
    }

    /** How far along the trunk to look for light when a round log is enclosed by opaque blocks */
    private static final int ENCLOSED_LOG_SEARCH_DISTANCE = 8;

    /**
     * Light at a round log position, derived from its neighbours. Opaque blocks store no light, but
     * the faces of blocks next to a round log are visible through its rounded corners and are lit
     * from the log's position. Returns -1 if the position is not a round log.
     */
    public static int getRoundLogLightColor(IBlockDisplayReader world, BlockState renderedState, BlockPos pos) {
        if (!isRoundLog(world, pos)) {
            return -1;
        }
        int[] light = new int[2];
        BlockPos.Mutable neighbor = new BlockPos.Mutable();
        addNeighborLight(world, pos, 0, light, neighbor);

        // A log enclosed by opaque blocks is still visible through the rounded corners of the round logs next to it
        if (light[0] == 0 && light[1] == 0) {
            // the chunk builder's copy of the world only reaches two blocks past the chunk, so look the logs up
            // in the level itself
            IBlockReader level = world instanceof World ? world : Minecraft.getInstance().level;
            BlockPos.Mutable logPos = new BlockPos.Mutable();
            for (Direction dir : Direction.values()) {
                logPos.set(pos);
                for (int distance = 1; distance <= ENCLOSED_LOG_SEARCH_DISTANCE; distance++) {
                    logPos.move(dir);
                    if (level == null || !isRoundLog(level, logPos)) {
                        break;
                    }
                    addNeighborLight(world, logPos, distance, light, neighbor);
                }
            }
        }
        int block = Math.max(light[1], renderedState.getLightValue(world, pos));
        return light[0] << 20 | block << 4;
    }

    /** Merges the light coming from the neighbours of a position into {sky, block}, reduced by the distance. */
    private static void addNeighborLight(IBlockDisplayReader world, BlockPos pos, int distance, int[] light, BlockPos.Mutable neighbor) {
        for (Direction dir : Direction.values()) {
            neighbor.setWithOffset(pos, dir);
            int neighborSky = world.getBrightness(LightType.SKY, neighbor);
            int neighborBlock = world.getBrightness(LightType.BLOCK, neighbor);
            int sky = dir == Direction.UP && neighborSky == 15 ? 15 : neighborSky - 1;
            light[0] = Math.max(light[0], sky - distance);
            light[1] = Math.max(light[1], neighborBlock - 1 - distance);
        }
    }

    public static boolean isSolidRenderForLighting(BlockState state, IBlockReader world, BlockPos pos) {
        if (MainConfig.Config.enabled.get()
                && MainConfig.Config.roundLogs.enabled.get()
                && BetterFoliage.blockTypes.hasTyped(state, RoundLog.RoundLogKey.class)) {
            return false;
        }
        return state.isSolidRender(world, pos);
    }

    public static boolean shouldForceSideRenderOF(BlockState state, IBlockReader world, BlockPos pos, Direction face) {
        BlockState neighbor = world.getBlockState(pos.relative(face));
        return BetterFoliage.blockTypes.hasTyped(neighbor, RoundLog.RoundLogKey.class);
    }

    public static SpecialRenderModel getActualRenderModel(
            IBlockDisplayReader world,
            BlockPos pos,
            BlockState state,
            Random random
    ) {
        net.minecraft.client.renderer.model.IBakedModel bakedModel =
                Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getBlockModel(state);
        if (!(bakedModel instanceof SpecialRenderModel)) {
            return null;
        }
        SpecialRenderModel model = (SpecialRenderModel) bakedModel;
        if (model instanceof WeightedModelWrapper) {
            WeightedModelWrapper wrapper = (WeightedModelWrapper) model;
            random.setSeed(state.getSeed(pos));
            return wrapper.getModel(random).model;
        }
        return model;
    }
}