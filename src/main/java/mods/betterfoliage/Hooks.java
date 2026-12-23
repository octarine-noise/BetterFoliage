package mods.betterfoliage;

import net.minecraft.world.level.Level;
import mods.betterfoliage.chunk.Overlay.ChunkOverlayManager;
import mods.betterfoliage.config.MainConfig;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.model.SpecialRenderModels.WeightedModelWrapper;
import mods.betterfoliage.render.block.vanilla.RoundLog;
import mods.betterfoliage.render.particle.FallingLeaves;
import mods.betterfoliage.render.particle.LeafParticleRegistry;
import mods.betterfoliage.render.particle.LeafParticleRegistry.LeafBlockModel;
import mods.betterfoliage.render.particle.RisingSouls;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.server.packs.resources.ResourceManager;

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
            ClientLevel worldClient,
            BlockPos pos,
            BlockState oldState,
            BlockState newState,
            int flags
    ) {
        ChunkOverlayManager.INSTANCE.onBlockChange(worldClient, pos);
    }

    /** Called when a client resource reload starts, after the new resource packs have been added. */
    public static void onResourceReloadStarting(ResourceManager resourceManager) {
        LeafParticleRegistry.INSTANCE.onReloadStarted(resourceManager);
    }

    public static void onLevelUnload(ClientLevel world) {
        ChunkOverlayManager.INSTANCE.handleUnloadWorld(world);
    }

    public static void onRandomDisplayTick(ClientLevel world, BlockPos pos, Random random) {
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

    public static VoxelShape getVoxelShapeOverride(BlockState state, BlockGetter reader, BlockPos pos, Direction dir) {
        if (MainConfig.Config.enabled.get()
                && MainConfig.Config.roundLogs.enabled.get()
                && BetterFoliage.blockTypes.hasTyped(state, RoundLog.RoundLogKey.class)) {
            return Shapes.empty();
        }
        return state.getFaceOcclusionShape(reader, pos, dir);
    }

    public static boolean isRoundLogNeighbor(BlockGetter world, BlockPos pos, Direction face) {
        return MainConfig.Config.enabled.get()
                && MainConfig.Config.roundLogs.enabled.get()
                && BetterFoliage.blockTypes.hasTyped(world.getBlockState(pos.relative(face)), RoundLog.RoundLogKey.class);
    }

    public static boolean isRoundLog(BlockGetter world, BlockPos pos) {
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
    public static int getRoundLogLightColor(BlockAndTintGetter world, BlockState renderedState, BlockPos pos) {
        if (!isRoundLog(world, pos)) {
            return -1;
        }
        int[] light = new int[2];
        BlockPos.MutableBlockPos neighbor = new BlockPos.MutableBlockPos();
        addNeighborLight(world, pos, 0, light, neighbor);

        // A log enclosed by opaque blocks is still visible through the rounded corners of the round logs next to it
        if (light[0] == 0 && light[1] == 0) {
            // the chunk builder's copy of the world only reaches two blocks past the chunk, so look the logs up
            // in the level itself
            BlockGetter level = world instanceof Level ? world : Minecraft.getInstance().level;
            BlockPos.MutableBlockPos logPos = new BlockPos.MutableBlockPos();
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
        int block = Math.max(light[1], renderedState.getLightEmission());
        return light[0] << 20 | block << 4;
    }

    /** Merges the light coming from the neighbours of a position into {sky, block}, reduced by the distance. */
    private static void addNeighborLight(BlockAndTintGetter world, BlockPos pos, int distance, int[] light, BlockPos.MutableBlockPos neighbor) {
        for (Direction dir : Direction.values()) {
            neighbor.setWithOffset(pos, dir);
            int neighborSky = world.getBrightness(LightLayer.SKY, neighbor);
            int neighborBlock = world.getBrightness(LightLayer.BLOCK, neighbor);
            int sky = dir == Direction.UP && neighborSky == 15 ? 15 : neighborSky - 1;
            light[0] = Math.max(light[0], sky - distance);
            light[1] = Math.max(light[1], neighborBlock - 1 - distance);
        }
    }

    public static boolean isSolidRenderForLighting(BlockState state, BlockGetter world, BlockPos pos) {
        if (MainConfig.Config.enabled.get()
                && MainConfig.Config.roundLogs.enabled.get()
                && BetterFoliage.blockTypes.hasTyped(state, RoundLog.RoundLogKey.class)) {
            return false;
        }
        return state.isSolidRender(world, pos);
    }

    public static boolean shouldForceSideRenderOF(BlockState state, BlockGetter world, BlockPos pos, Direction face) {
        BlockState neighbor = world.getBlockState(pos.relative(face));
        return BetterFoliage.blockTypes.hasTyped(neighbor, RoundLog.RoundLogKey.class);
    }

    public static SpecialRenderModel getActualRenderModel(
            BlockAndTintGetter world,
            BlockPos pos,
            BlockState state,
            Random random
    ) {
        net.minecraft.client.resources.model.BakedModel bakedModel =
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