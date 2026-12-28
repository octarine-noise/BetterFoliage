package mods.betterfoliage.client;

import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.render.ColumnFluid;
import mods.betterfoliage.client.render.EntityFallingLeavesFX;
import mods.betterfoliage.client.render.EntityRisingSoulFX;
import mods.betterfoliage.client.render.Utils;
import mods.betterfoliage.loader.Refs;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.resource.ModelProcessor;
import mods.octarinecore.common.Geometry;
import mods.octarinecore.metaprog.Reflection;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraft.tileentity.TileEntity;

@SideOnly(Side.CLIENT)
public final class Hooks {

    private Hooks() {}

    public static boolean isAfterPostInit = false;
    public static final boolean isOptifinePresent = Reflection.allAvailable(Refs.OptifineClassTransformer);

    public static boolean doesSideBlockRenderingOverride(boolean original, IBlockAccess blockAccess, BlockPos pos, EnumFacing side) {
        if (!(Config.INSTANCE.enabled.get() && Config.INSTANCE.roundLogs.enabled.get()
            && Config.INSTANCE.blocks.logClasses.matchesClass(blockAccess.getBlockState(pos).getBlock()))) {
            return original;
        }
        // Liquids already hide the face against a log. Forcing that face on draws the flowing side texture in the gap around the round log.
        if (ColumnFluid.isLiquid(blockAccess.getBlockState(pos.offset(side)))) return true;
        return false;
    }

    public static boolean isOpaqueCubeOverride(boolean original, IBlockState state) {
        if (!isAfterPostInit) return original;
        return original && !(Config.INSTANCE.enabled.get() && Config.INSTANCE.roundLogs.enabled.get()
            && Config.INSTANCE.blocks.logClasses.matchesClass(state.getBlock()));
    }

    public static float getAmbientOcclusionLightValueOverride(float original, IBlockState state) {
        if (Config.INSTANCE.enabled.get() && Config.INSTANCE.roundLogs.enabled.get()
            && Config.INSTANCE.blocks.logClasses.matchesClass(state.getBlock())) {
            return Config.INSTANCE.roundLogs.dimming.get();
        }
        return original;
    }

    public static boolean getUseNeighborBrightnessOverride(boolean original, IBlockState state) {
        return original || (Config.INSTANCE.enabled.get() && Config.INSTANCE.roundLogs.enabled.get()
            && Config.INSTANCE.blocks.logClasses.matchesClass(state.getBlock()));
    }

    public static void onRandomDisplayTick(World world, IBlockState state, BlockPos pos) {
        if (Config.INSTANCE.enabled.get()
            && Config.INSTANCE.risingSoul.enabled.get()
            && state.getBlock() == Blocks.SOUL_SAND
            && world.isAirBlock(Geometry.plus(pos, Utils.up1))
            && Math.random() < Config.INSTANCE.risingSoul.chance.get()) {
            new EntityRisingSoulFX(world, pos).addIfValid();
        }

        if (Config.INSTANCE.enabled.get()
            && Config.INSTANCE.fallingLeaves.enabled.get()
            && Config.INSTANCE.blocks.leavesClasses.matchesClass(state.getBlock())
            && world.isAirBlock(Geometry.plus(pos, Utils.down1))
            && Math.random() < Config.INSTANCE.fallingLeaves.chance.get()
            && isNearPlayer(pos, 48.0)) {
            new EntityFallingLeavesFX(world, pos).addIfValid();
        }
    }

    private static boolean isNearPlayer(BlockPos pos, double range) {
        net.minecraft.entity.Entity view = Minecraft.getMinecraft().getRenderViewEntity();
        if (view == null) return true;
        return view.getDistanceSq(pos) <= range * range;
    }

    public static void onAfterLoadModelDefinitions(ModelLoader loader) {
        MinecraftForge.EVENT_BUS.post(new ModelProcessor.LoadModelDataEvent(loader));
    }

    public static void onAfterModelManagerReload() {
        if (!mods.octarinecore.client.resource.VintageFixModels.isAvailable()) return;
        MinecraftForge.EVENT_BUS.post(new ModelProcessor.LoadModelDataEvent(null));
    }

    @SuppressWarnings("unchecked")
    public static BlockRenderLayer currentRenderLayer() {
        try {
            java.lang.reflect.Field field = net.minecraftforge.client.ForgeHooksClient.class.getDeclaredField("renderLayer");
            field.setAccessible(true);
            ThreadLocal<BlockRenderLayer> layer = (ThreadLocal<BlockRenderLayer>) field.get(null);
            BlockRenderLayer value = layer == null ? null : layer.get();
            return value != null ? value : BlockRenderLayer.SOLID;
        } catch (Throwable t) {
            return BlockRenderLayer.SOLID;
        }
    }

    public static boolean renderWorldBlock(
        BlockRendererDispatcher dispatcher,
        IBlockState state,
        BlockPos pos,
        IBlockAccess blockAccess,
        BufferBuilder worldRenderer,
        BlockRenderLayer layer
    ) {
        boolean doBaseRender = Utils.canRenderInLayer(state, layer)
            || (layer == targetCutoutLayer() && Utils.canRenderInLayer(state, otherCutoutLayer()));
        AbstractBlockRenderingHandler.BlockContext ctx = AbstractBlockRenderingHandler.blockContext();
        ctx.set(blockAccess, pos);
        try {
            for (AbstractBlockRenderingHandler renderer : Client.renderers) {
                if (renderer.isEligible(ctx)) {
                    if (doBaseRender
                        || (renderer.addToCutout() && layer == targetCutoutLayer())
                        || (renderer.addToTranslucent() && layer == BlockRenderLayer.TRANSLUCENT)) {
                        return renderer.render(ctx, dispatcher, worldRenderer, layer);
                    }
                }
            }
        } catch (Throwable t) {
            Client.logRenderError(state, pos);
            return doBaseRender ? dispatcher.renderBlock(state, pos, blockAccess, worldRenderer) : false;
        }
        return doBaseRender ? dispatcher.renderBlock(state, pos, blockAccess, worldRenderer) : false;
    }

    private static boolean needsForcedCutoutLayer(Block block) {
        if (Config.INSTANCE.shortGrass.grassEnabled.get() && Config.INSTANCE.blocks.grassClasses.matchesClass(block)) return true;
        if (Config.INSTANCE.shortGrass.myceliumEnabled.get() && Config.INSTANCE.blocks.mycelium.matchesClass(block)) return true;
        if (Config.INSTANCE.leaves.enabled.get() && Config.INSTANCE.blocks.leavesClasses.matchesClass(block)) return true;
        if (Config.INSTANCE.cactus.enabled.get() && Config.INSTANCE.blocks.cactus.matchesClass(block)) return true;
        if (Config.INSTANCE.lilypad.enabled.get() && Config.INSTANCE.blocks.lilypad.matchesClass(block)) return true;
        if (Config.INSTANCE.netherrack.enabled.get() && Config.INSTANCE.blocks.netherrack.matchesClass(block)) return true;
        if (Config.INSTANCE.reed.enabled.get() && Utils.isDirt(block)) return true;
        if (Config.INSTANCE.algae.enabled.get() && Utils.isDirt(block)) return true;
        if (Config.INSTANCE.connectedGrass.enabled.get() && mods.betterfoliage.client.render.Utils.isDirt(block)) return true;
        if (Config.INSTANCE.roundLogs.enabled.get() && Config.INSTANCE.roundLogs.connectGrass.get()
            && mods.betterfoliage.client.render.Utils.isDirt(block)) return true;
        if (Config.INSTANCE.coral.enabled.get() && Config.INSTANCE.blocks.sand.matchesClass(block)) return true;
        return false;
    }

    public static boolean canRenderBlockInLayer(Block block, IBlockState state, BlockRenderLayer layer) {
        if (block.canRenderInLayer(state, layer)) return true;
        if (!Config.INSTANCE.enabled.get()) return false;
        if (layer == BlockRenderLayer.TRANSLUCENT
            && Config.INSTANCE.roundLogs.enabled.get()
            && Config.INSTANCE.blocks.logClasses.matchesClass(block)) {
            return true;
        }
        if (layer != targetCutoutLayer()) return false;
        return needsForcedCutoutLayer(block);
    }

    /** How far along the trunk to look for light when a round log is enclosed by opaque blocks */
    private static final int ENCLOSED_LOG_SEARCH_DISTANCE = 8;
    private static final ThreadLocal<Boolean> samplingRoundLogLight = new ThreadLocal<Boolean>() {
        @Override
        protected Boolean initialValue() {
            return Boolean.FALSE;
        }
    };
    private static final EnumFacing[] LIGHT_SIDES = EnumFacing.values();

    public static boolean isRoundLog(IBlockAccess world, BlockPos pos) {
        return Config.INSTANCE.enabled.get()
            && Config.INSTANCE.roundLogs.enabled.get()
            && Config.INSTANCE.blocks.logClasses.matchesClass(world.getBlockState(pos).getBlock());
    }

    /**
     * Light at a round log position, derived from its neighbours. Opaque blocks store no light, but
     * the faces of blocks next to a round log are visible through its rounded corners and are lit
     * from the log's position. Returns -1 if the position is not a round log.
     */
    public static int getRoundLogLightColor(IBlockAccess world, BlockPos pos) {
        if (!isRoundLog(world, pos)) return -1;

        int[] light = new int[2];
        addNeighborLight(world, pos, 0, light);

        if (light[0] == 0 && light[1] == 0) {
            for (EnumFacing dir : LIGHT_SIDES) {
                for (int distance = 1; distance <= ENCLOSED_LOG_SEARCH_DISTANCE; distance++) {
                    BlockPos logPos = pos.offset(dir, distance);
                    if (!isRoundLog(world, logPos)) break;
                    addNeighborLight(world, logPos, distance, light);
                }
            }
        }

        IBlockState state = world.getBlockState(pos);
        int blockLight = Math.max(light[1], state.getLightValue(world, pos));
        return light[0] << 20 | blockLight << 4;
    }

    private static void addNeighborLight(IBlockAccess world, BlockPos pos, int distance, int[] light) {
        samplingRoundLogLight.set(Boolean.TRUE);
        try {
            for (EnumFacing dir : LIGHT_SIDES) {
                int packed = world.getCombinedLight(pos.offset(dir), 0);
                int neighborSky = (packed >> 20) & 15;
                int neighborBlock = (packed >> 4) & 15;
                int sky = dir == EnumFacing.UP && neighborSky == 15 ? 15 : neighborSky - 1;
                light[0] = Math.max(light[0], sky - distance);
                light[1] = Math.max(light[1], neighborBlock - 1 - distance);
            }
        } finally {
            samplingRoundLogLight.set(Boolean.FALSE);
        }
    }

    public static int overrideRoundLogLightBrightness(IBlockAccess world, BlockPos pos, int minBlockLight) {
        if (samplingRoundLogLight.get()) return -1;
        int light = getRoundLogLightColor(world, pos);
        if (light < 0) return -1;
        int sky = (light >> 20) & 15;
        int block = Math.max((light >> 4) & 15, minBlockLight);
        return sky << 20 | block << 4;
    }

    public static int chooseRoundLogLightBrightness(int original, IBlockAccess world, BlockPos pos, int minBlockLight) {
        if (!Config.INSTANCE.enabled.get() || !Config.INSTANCE.roundLogs.enabled.get()) return original;
        int override = overrideRoundLogLightBrightness(world, pos, minBlockLight);
        return override >= 0 ? override : original;
    }

    public static boolean coversRoundLogFace(IBlockAccess world, BlockPos pos) {
        IBlockState neighbor = world.getBlockState(pos);
        if (neighbor.getBlock() == Blocks.AIR) return false;
        if (isRoundLog(world, pos)) return false;
        return neighbor.isOpaqueCube() || neighbor.isNormalCube();
    }

    public static IBlockAccess openRoundLogCapture(IBlockAccess world, BlockPos pos) {
        if (!isRoundLog(world, pos)) return world;
        return new OpenRoundLogCapture(world, pos);
    }

    public static int uncoveredLogLight(IBlockAccess world, BlockPos pos) {
        if (!isRoundLog(world, pos)) return -1;
        return world.getBlockState(pos).getPackedLightmapCoords(world, pos);
    }

    public static int brightenRoundLogVertex(IBlockAccess world, BlockPos pos, int brightness) {
        if (brightness != 0) return brightness;
        int logLight = uncoveredLogLight(world, pos);
        return logLight < 0 ? brightness : logLight;
    }

    private static final class OpenRoundLogCapture implements IBlockAccess {
        private final IBlockAccess world;
        private final BlockPos pos;
        private final int light;

        OpenRoundLogCapture(IBlockAccess world, BlockPos pos) {
            this.world = world;
            this.pos = pos;
            this.light = world.getBlockState(pos).getPackedLightmapCoords(world, pos);
        }

        private boolean opened(BlockPos check) {
            if (check.equals(pos)) return false;
            if (Math.abs(check.getX() - pos.getX()) > 1 || Math.abs(check.getY() - pos.getY()) > 1 || Math.abs(check.getZ() - pos.getZ()) > 1) {
                return false;
            }
            return coversRoundLogFace(world, check);
        }

        @Override
        public TileEntity getTileEntity(BlockPos check) {
            return world.getTileEntity(check);
        }

        @Override
        public int getCombinedLight(BlockPos check, int lightValue) {
            if (opened(check)) return light;
            return world.getCombinedLight(check, lightValue);
        }

        @Override
        public IBlockState getBlockState(BlockPos check) {
            return opened(check) ? Blocks.AIR.getDefaultState() : world.getBlockState(check);
        }

        @Override
        public boolean isAirBlock(BlockPos check) {
            return opened(check) || world.isAirBlock(check);
        }

        @Override
        public Biome getBiome(BlockPos check) {
            return world.getBiome(check);
        }

        @Override
        public int getStrongPower(BlockPos check, EnumFacing direction) {
            return world.getStrongPower(check, direction);
        }

        @Override
        public WorldType getWorldType() {
            return world.getWorldType();
        }

        @Override
        public boolean isSideSolid(BlockPos check, EnumFacing side, boolean _default) {
            return opened(check) ? false : world.isSideSolid(check, side, _default);
        }
    }

    public static BlockRenderLayer targetCutoutLayer() {
        return Minecraft.getMinecraft().gameSettings.mipmapLevels > 0 ? BlockRenderLayer.CUTOUT_MIPPED : BlockRenderLayer.CUTOUT;
    }

    public static BlockRenderLayer otherCutoutLayer() {
        return Minecraft.getMinecraft().gameSettings.mipmapLevels > 0 ? BlockRenderLayer.CUTOUT : BlockRenderLayer.CUTOUT_MIPPED;
    }
}
