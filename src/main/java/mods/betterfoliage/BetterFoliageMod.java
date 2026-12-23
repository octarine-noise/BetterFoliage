package mods.betterfoliage;

import mods.betterfoliage.chunk.Overlay.ChunkOverlayManager;
import mods.betterfoliage.config.ClothGui;
import mods.betterfoliage.config.Delegate;
import mods.betterfoliage.config.MainConfig;
import mods.betterfoliage.event.EventBus;
import mods.betterfoliage.integration.SodiumIntegration;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.simple.SimpleLogger;
import org.apache.logging.log4j.util.PropertiesUtil;

import java.io.File;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

public class BetterFoliageMod implements ClientModInitializer {

    public static final String MOD_ID = "betterfoliage";

    public static final EventBus bus = new EventBus();
    public static final MainConfig config;
    public static final Path configFile = FabricLoader.getInstance().getConfigDir().resolve("betterfoliage-client.toml");
    public static final PrintStream detailLogStream;

    static {
        File logFile = new File("logs/betterfoliage.log");
        File parent = logFile.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        if (!logFile.exists()) {
            try {
                logFile.createNewFile();
            } catch (java.io.IOException ignored) {
            }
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

    @Override
    public void onInitializeClient() {
        BetterFoliage.init();
        ClientChunkEvents.CHUNK_UNLOAD.register(ChunkOverlayManager.INSTANCE::handleUnloadChunk);
        if (FabricLoader.getInstance().isModLoaded("sodium")) {
            SodiumIntegration.init();
        }

        KeyMapping configKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.betterfoliage.gui", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F8, "key.categories.betterfoliage"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (configKey.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(createConfigScreen(null));
                }
            }
        });
    }

    /** Uses Cloth Config if it is installed, the built-in screen otherwise. */
    public static Screen createConfigScreen(Screen parent) {
        List<String> prefix = Collections.singletonList(MOD_ID);
        ResourceLocation background = new ResourceLocation("minecraft:textures/block/spruce_log.png");
        Runnable saveAction = () -> {
            Delegate.saveConfig(config, configFile);
            ChunkOverlayManager.INSTANCE.clear();
            Minecraft client = Minecraft.getInstance();
            if (client.level != null) {
                client.levelRenderer.allChanged();
            }
        };
        if (FabricLoader.getInstance().isModLoaded("cloth-config2")) {
            return ClothGui.clothGuiRoot(config, parent, prefix, background, saveAction);
        }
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
