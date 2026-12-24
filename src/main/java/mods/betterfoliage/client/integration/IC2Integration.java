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

@SideOnly(Side.CLIENT)
public class IC2Integration {
    public static final IC2Integration INSTANCE = new IC2Integration();

    public static final java.util.function.BiFunction<Block, Integer, Geometry.Axis> vanillaLogAxis = Client.logRenderer.axisFunc;
    public static final boolean isAvailable = Loader.isModLoaded("IC2");

    public static final BlockMatcher.SimpleBlockMatcher ic2Logs = new BlockMatcher.SimpleBlockMatcher() {
        @Override
        public boolean matchesClass(Block block) {
            return Config.blocks.logs.matchesClass(block) && block.getClass().getName().equals("ic2.core.block.BlockRubWood");
        }
    };

    static {
        if (isAvailable) {
            Client.log(Level.INFO, "IndustrialCraft 2 found - setting up compatibility");
            Client.logRenderer.axisFunc = (block, meta) -> {
                if (ic2Logs.matchesID(block)) return Geometry.Axis.Y;
                return TFCIntegration.vanillaLogAxis.apply(block, meta);
            };
        }
    }
}
