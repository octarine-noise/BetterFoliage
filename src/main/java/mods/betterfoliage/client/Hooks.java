package mods.betterfoliage.client;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.render.EntityFallingLeavesFX;
import mods.betterfoliage.client.render.EntityRisingSoulFX;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.client.ForgeHooksClient;

@SideOnly(Side.CLIENT)
public final class Hooks {
    private Hooks() {}

    public static int getRenderTypeOverride(IBlockAccess blockAccess, int x, int y, int z, Block block, int original) {
        if (!Config.enabled.get()) return original;
        if (original == -1) return original;

        AbstractBlockRenderingHandler.BlockContext ctx = AbstractBlockRenderingHandler.blockContext();
        ctx.set(blockAccess, x, y, z);
        for (AbstractBlockRenderingHandler renderer : Client.renderers) {
            if (renderer.isEligible(ctx)) return renderer.getRenderId();
        }
        return original;
    }

    public static boolean shouldRenderBlockSideOverride(boolean original, IBlockAccess blockAccess, int x, int y, int z, int side) {
        if (!(Config.enabled.get() && Config.roundLogs.enabled.get() && Config.blocks.logs.matchesID(blockAccess.getBlock(x, y, z)))) {
            return original;
        }
        // Liquids already hide the face against an opaque log. Forcing that face on draws the flowing side texture in the gap around the round log.
        net.minecraftforge.common.util.ForgeDirection dir = net.minecraftforge.common.util.ForgeDirection.getOrientation(side);
        Block current = blockAccess.getBlock(x - dir.offsetX, y - dir.offsetY, z - dir.offsetZ);
        if (current != null && (current.getMaterial().isLiquid() || current instanceof net.minecraftforge.fluids.IFluidBlock)) {
            return original;
        }
        return true;
    }

    public static float getAmbientOcclusionLightValueOverride(float original, Block block) {
        if (Config.enabled.get() && Config.roundLogs.enabled.get() && Config.blocks.logs.matchesID(block)) return Config.roundLogs.dimming.get();
        return original;
    }

    public static boolean getUseNeighborBrightnessOverride(boolean original, Block block) {
        return original || (Config.enabled.get() && Config.roundLogs.enabled.get() && Config.blocks.logs.matchesID(block));
    }

    /** How far along the trunk to look for light when a round log is enclosed by opaque blocks */
    private static final int ENCLOSED_LOG_SEARCH_DISTANCE = 8;
    private static final ThreadLocal<Boolean> samplingRoundLogLight = new ThreadLocal<Boolean>() {
        @Override
        protected Boolean initialValue() {
            return Boolean.FALSE;
        }
    };
    private static final ThreadLocal<Integer> worldRenderPass = new ThreadLocal<Integer>() {
        @Override
        protected Integer initialValue() {
            return Integer.valueOf(-1);
        }
    };
    private static final int[][] LIGHT_OFFSETS = {
        {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}
    };

    public static boolean isRoundLog(IBlockAccess world, int x, int y, int z) {
        return Config.enabled.get()
            && Config.roundLogs.enabled.get()
            && Config.blocks.logs.matchesID(world.getBlock(x, y, z));
    }

    /**
     * Light at a round log position, derived from its neighbours. Opaque blocks store no light, but
     * the faces of blocks next to a round log are visible through its rounded corners and are lit
     * from the log's position. Returns -1 if the position is not a round log.
     */
    public static int getRoundLogLightColor(IBlockAccess world, int x, int y, int z) {
        if (!isRoundLog(world, x, y, z)) return -1;

        int[] light = new int[2];
        addNeighborLight(world, x, y, z, 0, light);

        // A log enclosed by opaque blocks is still visible through the rounded corners of the round logs next to it
        if (light[0] == 0 && light[1] == 0) {
            for (int[] dir : LIGHT_OFFSETS) {
                for (int distance = 1; distance <= ENCLOSED_LOG_SEARCH_DISTANCE; distance++) {
                    int logX = x + dir[0] * distance;
                    int logY = y + dir[1] * distance;
                    int logZ = z + dir[2] * distance;
                    if (!isRoundLog(world, logX, logY, logZ)) break;
                    addNeighborLight(world, logX, logY, logZ, distance, light);
                }
            }
        }

        Block block = world.getBlock(x, y, z);
        int blockLight = Math.max(light[1], block.getLightValue(world, x, y, z));
        return light[0] << 20 | blockLight << 4;
    }

    /** Merges the light coming from the neighbours of a position into {sky, block}, reduced by the distance. */
    private static void addNeighborLight(IBlockAccess world, int x, int y, int z, int distance, int[] light) {
        samplingRoundLogLight.set(Boolean.TRUE);
        try {
            for (int[] dir : LIGHT_OFFSETS) {
                int packed = world.getLightBrightnessForSkyBlocks(x + dir[0], y + dir[1], z + dir[2], 0);
                int neighborSky = (packed >> 20) & 15;
                int neighborBlock = (packed >> 4) & 15;
                int sky = dir[1] > 0 && neighborSky == 15 ? 15 : neighborSky - 1;
                light[0] = Math.max(light[0], sky - distance);
                light[1] = Math.max(light[1], neighborBlock - 1 - distance);
            }
        } finally {
            samplingRoundLogLight.set(Boolean.FALSE);
        }
    }

    /**
     * Called from World / ChunkCache / WorldSlice light lookups. Returns the round-log brightness,
     * or -1 to keep the original lookup.
     */
    public static int overrideRoundLogLightBrightness(IBlockAccess world, int x, int y, int z, int minBlockLight) {
        if (samplingRoundLogLight.get()) return -1;
        int light = getRoundLogLightColor(world, x, y, z);
        if (light < 0) return -1;
        int sky = (light >> 20) & 15;
        int block = Math.max((light >> 4) & 15, minBlockLight);
        return sky << 20 | block << 4;
    }

    public static int chooseRoundLogLightBrightness(int original, IBlockAccess world, int x, int y, int z, int minBlockLight) {
        int override = overrideRoundLogLightBrightness(world, x, y, z, minBlockLight);
        return override >= 0 ? override : original;
    }

    /**
     * 1.7.10 smooth lighting treats normal cubes, including fancy leaves, as solid shade.
     * Those neighbors hide the face of a square log, but a round log still shows that face.
     */
    public static boolean coversRoundLogFace(IBlockAccess world, int x, int y, int z) {
        Block neighbor = world.getBlock(x, y, z);
        if (neighbor == null || neighbor == Blocks.air) return false;
        if (isRoundLog(world, x, y, z)) return false;
        return neighbor.isOpaqueCube() || neighbor.isBlockNormalCube();
    }

    /**
     * Faces of a round log pressed against a covering block sample that block's stored light.
     * Light those samples from the log itself, matching the 1.16.5 solid-face lighting fix.
     */
    public static int overrideRoundLogSampleBrightness(IBlockAccess world, int x, int y, int z, int offsetX, int offsetY, int offsetZ, int original) {
        if (offsetX == 0 && offsetY == 0 && offsetZ == 0) return original;
        if (!isRoundLog(world, x, y, z)) return original;
        if (!coversRoundLogFace(world, x + offsetX, y + offsetY, z + offsetZ) && original != 0) return original;
        int logLight = uncoveredLogLight(world, x, y, z);
        return logLight < 0 ? original : logLight;
    }

    /**
     * Capture world for a round log. Covering blocks are reported as air, and their light is the
     * light around the log, so the shading capture matches an uncovered log.
     */
    public static IBlockAccess openRoundLogCapture(IBlockAccess world, int x, int y, int z) {
        if (!isRoundLog(world, x, y, z)) return world;
        return new OpenRoundLogCapture(world, x, y, z);
    }

    private static final class OpenRoundLogCapture implements IBlockAccess {
        private final IBlockAccess world;
        private final int x;
        private final int y;
        private final int z;
        private final int light;

        OpenRoundLogCapture(IBlockAccess world, int x, int y, int z) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.light = world.getBlock(x, y, z).getMixedBrightnessForBlock(world, x, y, z);
        }

        private boolean opened(int bx, int by, int bz) {
            if (bx == x && by == y && bz == z) return false;
            if (Math.abs(bx - x) > 1 || Math.abs(by - y) > 1 || Math.abs(bz - z) > 1) return false;
            return coversRoundLogFace(world, bx, by, bz);
        }

        @Override
        public Block getBlock(int bx, int by, int bz) {
            return opened(bx, by, bz) ? Blocks.air : world.getBlock(bx, by, bz);
        }

        @Override
        public net.minecraft.tileentity.TileEntity getTileEntity(int bx, int by, int bz) {
            return world.getTileEntity(bx, by, bz);
        }

        @Override
        public int getLightBrightnessForSkyBlocks(int bx, int by, int bz, int min) {
            if (opened(bx, by, bz)) return light;
            return world.getLightBrightnessForSkyBlocks(bx, by, bz, min);
        }

        @Override
        public int getBlockMetadata(int bx, int by, int bz) {
            return opened(bx, by, bz) ? 0 : world.getBlockMetadata(bx, by, bz);
        }

        @Override
        public int isBlockProvidingPowerTo(int bx, int by, int bz, int direction) {
            return world.isBlockProvidingPowerTo(bx, by, bz, direction);
        }

        @Override
        public boolean isAirBlock(int bx, int by, int bz) {
            return opened(bx, by, bz) || world.isAirBlock(bx, by, bz);
        }

        @Override
        public net.minecraft.world.biome.BiomeGenBase getBiomeGenForCoords(int bx, int bz) {
            return world.getBiomeGenForCoords(bx, bz);
        }

        @Override
        public int getHeight() {
            return world.getHeight();
        }

        @Override
        public boolean extendedLevelsInChunkCache() {
            return world.extendedLevelsInChunkCache();
        }

        @Override
        public boolean isSideSolid(int bx, int by, int bz, net.minecraftforge.common.util.ForgeDirection side, boolean _default) {
            return opened(bx, by, bz) ? false : world.isSideSolid(bx, by, bz, side, _default);
        }
    }

    /** Same neighbor light an uncovered log face uses. */
    public static int uncoveredLogLight(IBlockAccess world, int x, int y, int z) {
        if (!isRoundLog(world, x, y, z)) return -1;
        return world.getBlock(x, y, z).getMixedBrightnessForBlock(world, x, y, z);
    }

    /** A covered face that still samples no light gets the same light as an uncovered log face. */
    public static int brightenRoundLogVertex(IBlockAccess world, int x, int y, int z, int brightness) {
        if (brightness != 0) return brightness;
        int logLight = uncoveredLogLight(world, x, y, z);
        return logLight < 0 ? brightness : logLight;
    }

    /** Angelica skips the light lookup for opaque logs; put the derived round-log light back into the cache word. */
    public static int overrideAngelicaRoundLogLight(int packed, IBlockAccess world, int x, int y, int z) {
        int light = getRoundLogLightColor(world, x, y, z);
        if (light < 0) return packed;
        int block = (light >> 4) & 15;
        int sky = (light >> 20) & 15;
        return (packed & ~0xFF) | block | (sky << 4);
    }

    public static boolean canRenderRoundLogInPass(boolean original, Block block, int pass) {
        worldRenderPass.set(Integer.valueOf(pass));
        if (original) return true;
        return pass == 1
            && Config.enabled.get()
            && Config.roundLogs.enabled.get()
            && Config.blocks.logs.matchesID(block);
    }

    /** Pass recorded from canRenderInPass, which Angelica calls with the pass it is meshing. */
    public static int currentWorldRenderPass() {
        int pass = worldRenderPass.get().intValue();
        if (pass >= 0) return pass;
        return ForgeHooksClient.getWorldRenderPass();
    }

    /** The translucent pass still has to reach the log renderer so liquid corners can be drawn there. */
    public static boolean skipRoundLogTranslucentPass(IBlockAccess world, int x, int y, int z, Block block) {
        return false;
    }

    public static void onRandomDisplayTick(Block block, World world, int x, int y, int z) {
        if (Config.enabled.get() &&
            Config.risingSoul.enabled.get() &&
            block == Blocks.soul_sand &&
            world.isAirBlock(x, y + 1, z) &&
            Math.random() < Config.risingSoul.chance.get()) {
            new EntityRisingSoulFX(world, x, y, z).addIfValid();
        }

        if (Config.enabled.get() &&
            Config.fallingLeaves.enabled.get() &&
            Config.blocks.leaves.matchesID(block) &&
            world.isAirBlock(x, y - 1, z) &&
            Math.random() < Config.fallingLeaves.chance.get()) {
            new EntityFallingLeavesFX(world, x, y, z).addIfValid();
        }
    }
}
