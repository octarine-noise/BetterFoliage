package mods.betterfoliage;

import com.mojang.blaze3d.platform.InputConstants;
import mods.betterfoliage.config.Delegate;
import mods.betterfoliage.config.MainConfig;
import mods.betterfoliage.event.EventBus;
import mods.betterfoliage.integration.SodiumIntegration;
import mods.betterfoliage.platform.Services;
import mods.betterfoliage.render.particle.FallingLeaves;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.simple.SimpleLogger;
import org.apache.logging.log4j.util.PropertiesUtil;
import org.lwjgl.glfw.GLFW;

import java.io.File;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

/**
 * Loader independent part of the mod. The loader entrypoints call {@link #init()} on the client.
 */
public final class BetterFoliageMod {

    public static final String MOD_ID = "betterfoliage";

    public static final EventBus bus = new EventBus();
    public static final MainConfig config;
    public static final Path configFile = Services.PLATFORM.getConfigDir().resolve("betterfoliage-client.toml");
    public static final PrintStream detailLogStream;

    public static final KeyMapping.Category KEY_CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(MOD_ID, "controls"));
    public static final KeyMapping configKey = new KeyMapping(
            "key.betterfoliage.gui", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F8, KEY_CATEGORY);

    static {
        File logFile = new File("logs/betterfoliage.log");
        File parent = logFile.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        try {
            detailLogStream = new PrintStream(logFile);
        } catch (java.io.FileNotFoundException e) {
            throw new RuntimeException(e);
        }
        config = new MainConfig();
        MainConfig.Config = config;
        Delegate.loadConfig(config, configFile);
    }

    private BetterFoliageMod() {
    }

    public static void init() {
        BetterFoliage.init();
        if (Services.PLATFORM.isModLoaded("sodium")) {
            SodiumIntegration.init();
        }
    }

    /** Called at the start of every client tick. */
    public static void onClientTickStart(Minecraft client) {
        if (client.level != null && !client.isPaused()) {
            FallingLeaves.LeafWindTracker.INSTANCE.handleWorldTick(client.level);
        }
    }

    /** Called at the end of every client tick. */
    public static void onClientTick(Minecraft client) {
        while (configKey.consumeClick()) {
            if (client.screen == null) {
                client.setScreen(createConfigScreen(null));
            }
        }
    }

    public static Screen createConfigScreen(Screen parent) {
        List<String> prefix = Collections.singletonList(MOD_ID);
        Identifier background = Identifier.parse("minecraft:textures/block/spruce_log.png");
        Runnable saveAction = () -> {
            Delegate.saveConfig(config, configFile);
            Minecraft client = Minecraft.getInstance();
            if (client.level != null) {
                client.levelRenderer.allChanged();
            }
        };
        return Delegate.configGuiRoot(config, parent, prefix, background, saveAction);
    }

    public static Logger logger(Object obj) {
        return LogManager.getLogger(obj instanceof Class ? (Class<?>) obj : obj.getClass());
    }

    public static SimpleLogger detailLogger(Object obj) {
        String name = obj instanceof Class ? ((Class<?>) obj).getSimpleName() : obj.getClass().getSimpleName();
        return new SimpleLogger(
                name,
                Level.DEBUG,
                false,
                true,
                true,
                false,
                "yyyy-MM-dd HH:mm:ss",
                null,
                new PropertiesUtil(new Properties()),
                detailLogStream
        );
    }
}
