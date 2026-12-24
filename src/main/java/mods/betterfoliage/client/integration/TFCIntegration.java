package mods.betterfoliage.client.integration;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.BlockMatcher;
import mods.betterfoliage.client.config.Config;
import mods.octarinecore.client.render.Geometry;
import net.minecraft.block.Block;
import org.apache.logging.log4j.Level;

import java.util.function.BiFunction;

@SideOnly(Side.CLIENT)
public class TFCIntegration {
    public static final TFCIntegration INSTANCE = new TFCIntegration();

    public static final BiFunction<Block, Integer, Geometry.Axis> vanillaLogAxis = Client.logRenderer.axisFunc;
    public static final boolean isAvailable = Loader.isModLoaded("terrafirmacraft");

    public static final BlockMatcher.SimpleBlockMatcher horizontalLogs = new BlockMatcher.SimpleBlockMatcher() {
        @Override
        public boolean matchesClass(Block block) {
            String name = block.getClass().getName();
            return Config.blocks.logs.matchesClass(block) && name.startsWith("com.bioxx.tfc") && name.contains("Horiz");
        }
    };

    public static final BlockMatcher.SimpleBlockMatcher verticalLogs = new BlockMatcher.SimpleBlockMatcher() {
        @Override
        public boolean matchesClass(Block block) {
            String name = block.getClass().getName();
            return Config.blocks.logs.matchesClass(block) && name.startsWith("com.bioxx.tfc") && !name.contains("Horiz");
        }
    };

    public static final BlockMatcher.SimpleBlockMatcher grass = new BlockMatcher.SimpleBlockMatcher() {
        @Override
        public boolean matchesClass(Block block) {
            return Config.blocks.grass.matchesClass(block) && block.getClass().getName().startsWith("com.bioxx.tfc");
        }
    };

    static {
        if (isAvailable) {
            Client.log(Level.INFO, "TerraFirmaCraft found - setting up compatibility");
            Client.logRenderer.axisFunc = (block, meta) -> {
                if (horizontalLogs.matchesID(block)) return (meta >> 3) == 0 ? Geometry.Axis.Z : Geometry.Axis.X;
                if (verticalLogs.matchesID(block)) return Geometry.Axis.Y;
                return vanillaLogAxis.apply(block, meta);
            };
        }
    }
}
