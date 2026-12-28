package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.chunk.Overlay;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.render.column.AbstractRenderer;
import mods.betterfoliage.client.render.column.OverlayLayer;
import mods.betterfoliage.client.render.column.RenderData;
import mods.octarinecore.Utils;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.resource.ModelProcessor;
import mods.octarinecore.common.config.Matchers;
import net.minecraft.block.BlockLog;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Predicate;

public class RenderLog extends AbstractRenderer {

    public RenderLog() {
        super(BetterFoliageMod.MOD_ID);
        Overlay.ChunkOverlayManager.INSTANCE.layers.add(overlayLayer);
    }

    public final OverlayLayer.ColumnRenderLayer overlayLayer = new RoundLogOverlayLayer();

    @Override
    public boolean addToCutout() {
        return false;
    }

    @Override
    public boolean addToTranslucent() {
        return true;
    }

    @Override
    public boolean isEligible(AbstractBlockRenderingHandler.BlockContext ctx) {
        return Config.INSTANCE.enabled.get() && Config.INSTANCE.roundLogs.enabled.get()
            && Config.INSTANCE.blocks.logClasses.matchesClass(ctx.block());
    }

    @Override
    public OverlayLayer.ColumnRenderLayer getOverlayLayer() {
        return overlayLayer;
    }

    @Override
    public boolean getConnectPerpendicular() {
        return Config.INSTANCE.roundLogs.connectPerpendicular.get();
    }

    @Override
    public double getRadiusSmall() {
        return Config.INSTANCE.roundLogs.radiusSmall.get();
    }

    @Override
    public double getRadiusLarge() {
        return Config.INSTANCE.roundLogs.radiusLarge.get();
    }

    public static class RoundLogOverlayLayer extends OverlayLayer.ColumnRenderLayer {
        @Override
        public ModelProcessor.ModelRenderRegistry<RenderData.ColumnTextureInfo> getRegistry() {
            return LogRegistry.INSTANCE;
        }

        @Override
        public Predicate<IBlockState> getBlockPredicate() {
            return new Predicate<IBlockState>() {
                @Override
                public boolean test(IBlockState state) {
                    return Config.INSTANCE.blocks.logClasses.matchesClass(state.getBlock());
                }
            };
        }

        @Override
        public Predicate<IBlockState> getSurroundPredicate() {
            return new Predicate<IBlockState>() {
                @Override
                public boolean test(IBlockState state) {
                    return state.isOpaqueCube() && !Config.INSTANCE.blocks.logClasses.matchesClass(state.getBlock());
                }
            };
        }

        @Override public boolean getConnectSolids() { return Config.INSTANCE.roundLogs.connectSolids.get(); }
        @Override public boolean getLenientConnect() { return Config.INSTANCE.roundLogs.lenientConnect.get(); }
        @Override public boolean getDefaultToY() { return Config.INSTANCE.roundLogs.defaultY.get(); }
    }

    @SideOnly(Side.CLIENT)
    public static class LogRegistry extends ModelProcessor.ModelRenderRegistryRoot<RenderData.ColumnTextureInfo> {
        public static final LogRegistry INSTANCE = new LogRegistry();
    }

    public static class StandardLogRegistry extends ModelProcessor.ModelRenderRegistryConfigurable<RenderData.ColumnTextureInfo> {
        public static final StandardLogRegistry INSTANCE = new StandardLogRegistry();

        @Override public Logger getLogger() { return BetterFoliageMod.logDetail; }
        @Override public Matchers.IBlockMatcher getMatchClasses() { return Config.INSTANCE.blocks.logClasses; }
        @Override public List<Matchers.ModelTextureList> getModelTextures() { return Config.INSTANCE.blocks.logModels.list; }

        @Override
        public ModelProcessor.ModelRenderKey<RenderData.ColumnTextureInfo> processModel(IBlockState state, List<String> textures) {
            List<String> padded = new java.util.ArrayList<String>(textures);
            while (padded.size() < 3) padded.add(padded.get(padded.size() - 1));
            return new RenderData.SimpleColumnInfo.Key(getLogger(), getAxis(state), padded);
        }
    }

    public static EnumFacing.Axis getAxis(final IBlockState state) {
        String axis = Utils.tryDefault(null, new Callable<String>() {
            @Override
            public String call() {
                return state.getValue(BlockLog.LOG_AXIS).toString();
            }
        });
        if (axis == null) {
            for (Map.Entry<IProperty<?>, Comparable<?>> entry : state.getProperties().entrySet()) {
                if ("axis".equals(entry.getKey().getName().toLowerCase())) {
                    axis = entry.getValue().toString();
                    break;
                }
            }
        }
        if (axis == null) {
            for (Map.Entry<IProperty<?>, Comparable<?>> entry : state.getProperties().entrySet()) {
                String name = entry.getKey().getName().toLowerCase();
                if ("facing".equals(name) || "rotation".equals(name) || "orientation".equals(name)) {
                    String value = entry.getValue().toString().toLowerCase();
                    if (value.contains("east") || value.contains("west") || "x".equals(value)) return EnumFacing.Axis.X;
                    if (value.contains("south") || value.contains("north") || "z".equals(value)) return EnumFacing.Axis.Z;
                    if (value.contains("up") || value.contains("down") || "y".equals(value)) return EnumFacing.Axis.Y;
                }
            }
        }
        if (axis == null) return null;
        axis = axis.toLowerCase();
        if (axis.contains("x") || axis.contains("east") || axis.contains("west")) return EnumFacing.Axis.X;
        if (axis.contains("y") || axis.contains("up") || axis.contains("down")) return EnumFacing.Axis.Y;
        if (axis.contains("z") || axis.contains("north") || axis.contains("south")) return EnumFacing.Axis.Z;
        return null;
    }
}
