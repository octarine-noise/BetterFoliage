package mods.betterfoliage;

import mods.betterfoliage.chunk.Overlay.ChunkOverlayManager;
import mods.betterfoliage.config.Delegate;
import mods.betterfoliage.config.MainConfig;
import mods.betterfoliage.integration.EmbeddiumIntegration;
import mods.betterfoliage.integration.RubidiumIntegration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.simple.SimpleLogger;
import org.apache.logging.log4j.util.PropertiesUtil;

import java.io.File;
import java.io.PrintStream;
import java.util.Properties;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Supplier;

@Mod(BetterFoliageMod.MOD_ID)
public class BetterFoliageMod {

    public static final String MOD_ID = "betterfoliage";

    public static BetterFoliageMod INSTANCE;
    public static net.minecraftforge.eventbus.api.IEventBus bus;
    public static final MainConfig config;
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
    }

    public BetterFoliageMod() {
        INSTANCE = this;
        bus = FMLJavaModLoadingContext.get().getModEventBus();

        ModLoadingContext ctx = ModLoadingContext.get();
        ModConfig.Type clientType = ModConfig.Type.CLIENT;
        ForgeConfigSpec configSpec = Delegate.forgeSpecRoot(config);
        ctx.registerConfig(clientType, configSpec);

        ctx.registerExtensionPoint(ExtensionPoint.CONFIGGUIFACTORY, () ->
                (BiFunction<Minecraft, Screen, Screen>) (client, parent) -> Delegate.configGuiRoot(
                        config,
                        parent,
                        java.util.Collections.singletonList(MOD_ID),
                        new ResourceLocation("minecraft:textures/block/spruce_log.png"),
                        () -> {
                            configSpec.save();
                            ChunkOverlayManager.INSTANCE.clear();
                            if (client.level != null) {
                                client.levelRenderer.allChanged();
                            }
                        }
                )
        );

        ctx.registerExtensionPoint(ExtensionPoint.DISPLAYTEST, () ->
                Pair.of(
                        (Supplier<String>) () -> "Honk if you see this!",
                        (BiPredicate<String, Boolean>) (remote, isDedicated) -> true
                )
        );

        Minecraft.getInstance().getResourcePackRepository().addPackFinder(BetterFoliage.generatedPack.finder);
        BetterFoliage.init();
        if (ModList.get().isLoaded("embeddium")) {
            EmbeddiumIntegration.init();
        } else if (ModList.get().isLoaded("rubidium")) {
            RubidiumIntegration.init();
        }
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