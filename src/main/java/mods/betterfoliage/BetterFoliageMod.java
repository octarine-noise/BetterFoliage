package mods.betterfoliage;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.network.NetworkCheckHandler;
import cpw.mods.fml.relauncher.Side;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import net.minecraftforge.common.config.Configuration;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Logger;

import java.util.Map;

@Mod(
    modid = BetterFoliageMod.MOD_ID,
    name = BetterFoliageMod.MOD_NAME,
    version = BetterFoliageMod.VERSION,
    acceptedMinecraftVersions = BetterFoliageMod.MC_VERSIONS,
    guiFactory = BetterFoliageMod.GUI_FACTORY
)
public class BetterFoliageMod {

    public static final String MOD_ID = "BetterFoliage";
    public static final String MOD_NAME = "Better Foliage";
    public static final String DOMAIN = "betterfoliage";
    public static final String LEGACY_DOMAIN = "bettergrassandleaves";
    public static final String VERSION = "1.7.10-2.1.0";
    public static final String MC_VERSIONS = "[1.7.10]";
    public static final String GUI_FACTORY = "mods.betterfoliage.client.gui.ConfigGuiFactory";

    public static Logger log = null;
    public static Configuration config = null;

    public static final BetterFoliageMod INSTANCE = new BetterFoliageMod();

    @Mod.InstanceFactory
    public static BetterFoliageMod factory() {
        return INSTANCE;
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        log = event.getModLog();
        config = new Configuration(event.getSuggestedConfigurationFile(), null, true);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        if (FMLCommonHandler.instance().getEffectiveSide() == Side.CLIENT) {
            Config.INSTANCE.attach(config);
            Client.log(Level.INFO, "BetterFoliage initialized");
        }
    }

    @NetworkCheckHandler
    public boolean checkVersion(Map<String, String> mods, Side side) {
        return true;
    }
}
