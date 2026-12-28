package mods.betterfoliage;

import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.Hooks;
import mods.betterfoliage.client.config.Config;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.network.NetworkCheckHandler;
import net.minecraftforge.fml.relauncher.Side;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.simple.SimpleLogger;
import org.apache.logging.log4j.util.PropertiesUtil;

import java.io.File;
import java.io.PrintStream;
import java.util.Map;
import java.util.Properties;

@Mod(
    modid = BetterFoliageMod.MOD_ID,
    name = BetterFoliageMod.MOD_NAME,
    acceptedMinecraftVersions = BetterFoliageMod.MC_VERSIONS,
    guiFactory = BetterFoliageMod.GUI_FACTORY,
    clientSideOnly = true
)
public class BetterFoliageMod {

    public static final String MOD_ID = "betterfoliage";
    public static final String MOD_NAME = "Better Foliage";
    public static final String DOMAIN = "betterfoliage";
    public static final String LEGACY_DOMAIN = "bettergrassandleaves";
    public static final String MC_VERSIONS = "[1.12]";
    public static final String GUI_FACTORY = "mods.betterfoliage.client.gui.ConfigGuiFactory";

    public static Logger log;
    public static Logger logDetail;

    public static Configuration config;

    public BetterFoliageMod() {
        // inject pack into default list at construction time to get domains enumerated
        // there's no 2nd resource reload pass anymore
        Client.generatorPack.inject();
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        log = event.getModLog();
        File logDetailFile = new File(event.getModConfigurationDirectory().getParentFile(), "logs/betterfoliage.log");
        logDetailFile.getParentFile().mkdirs();
        try {
            if (!logDetailFile.exists()) logDetailFile.createNewFile();
        } catch (Exception ignored) {
        }
        PrintStream logDetailStream;
        try {
            logDetailStream = new PrintStream(logDetailFile);
        } catch (Exception e) {
            logDetailStream = System.out;
        }
        logDetail = new SimpleLogger(
            "BetterFoliage",
            Level.DEBUG,
            false, false, true, false,
            "yyyy-MM-dd HH:mm:ss",
            null,
            new PropertiesUtil(new Properties()),
            logDetailStream
        );
        config = new Configuration(event.getSuggestedConfigurationFile(), null, true);

        Config.INSTANCE.attach(config);
        Client.init();
        Client.log(Level.INFO, "BetterFoliage initialized");
        Hooks.isAfterPostInit = true;
    }

    /** Mod is cosmetic only, always allow connection. */
    @NetworkCheckHandler
    public boolean checkVersion(Map<String, String> mods, Side side) {
        return true;
    }
}
