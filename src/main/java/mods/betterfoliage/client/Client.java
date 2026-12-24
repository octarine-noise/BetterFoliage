package mods.betterfoliage.client;

import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.gui.ConfigGuiFactory;
import mods.betterfoliage.client.integration.AngelicaIntegration;
import mods.betterfoliage.client.integration.CLCIntegration;
import mods.betterfoliage.client.integration.IC2Integration;
import mods.betterfoliage.client.integration.ShadersModIntegration;
import mods.betterfoliage.client.integration.TFCIntegration;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.betterfoliage.client.render.EntityFallingLeavesFX;
import mods.betterfoliage.client.render.EntityRisingSoulFX;
import mods.betterfoliage.client.render.RenderAlgae;
import mods.betterfoliage.client.render.RenderCactus;
import mods.betterfoliage.client.render.RenderConnectedGrass;
import mods.betterfoliage.client.render.RenderConnectedGrassLog;
import mods.betterfoliage.client.render.RenderCoral;
import mods.betterfoliage.client.render.RenderGrass;
import mods.betterfoliage.client.render.RenderLeaves;
import mods.betterfoliage.client.render.RenderLilypad;
import mods.betterfoliage.client.render.RenderLog;
import mods.betterfoliage.client.render.RenderMycelium;
import mods.betterfoliage.client.render.RenderNetherrack;
import mods.betterfoliage.client.render.RenderReeds;
import mods.betterfoliage.client.texture.GrassGenerator;
import mods.betterfoliage.client.texture.GrassRegistry;
import mods.betterfoliage.client.texture.LeafGenerator;
import mods.betterfoliage.client.texture.LeafRegistry;
import mods.octarinecore.client.KeyHandler;
import mods.octarinecore.client.resource.CenteringTextureGenerator;
import mods.octarinecore.client.resource.ResourceGeneration;
import net.minecraft.client.Minecraft;
import org.apache.logging.log4j.Level;

import java.util.Arrays;
import java.util.List;

@SideOnly(Side.CLIENT)
public class Client {
    public static final Client INSTANCE = new Client();

    public static final KeyHandler configKey = new KeyHandler(BetterFoliageMod.MOD_NAME, 66, "key.betterfoliage.gui", event ->
        FMLClientHandler.instance().showGuiScreen(
            new ConfigGuiFactory.ConfigGuiBetterFoliage(Minecraft.getMinecraft().currentScreen)
        )
    );

    public static final GrassGenerator genGrass = new GrassGenerator("bf_gen_grass");
    public static final LeafGenerator genLeaves = new LeafGenerator("bf_gen_leaves");
    public static final CenteringTextureGenerator genReeds = new CenteringTextureGenerator("bf_gen_reeds", 1, 2);

    public static final ResourceGeneration.GeneratorPack generatorPack = new ResourceGeneration.GeneratorPack(
        "Better Foliage generated",
        genGrass,
        genLeaves,
        genReeds
    );

    public static final RenderLog logRenderer = new RenderLog();

    public static final List<AbstractBlockRenderingHandler> renderers = Arrays.asList(
        new RenderGrass(),
        new RenderMycelium(),
        new RenderLeaves(),
        new RenderCactus(),
        new RenderLilypad(),
        new RenderReeds(),
        new RenderAlgae(),
        new RenderCoral(),
        logRenderer,
        new RenderNetherrack(),
        new RenderConnectedGrass(),
        new RenderConnectedGrassLog()
    );

    public static final List<Object> singletons = Arrays.asList(
        LeafRegistry.INSTANCE,
        GrassRegistry.INSTANCE,
        EntityFallingLeavesFX.LeafWindTracker.INSTANCE,
        EntityRisingSoulFX.RisingSoulTextures.INSTANCE,
        TFCIntegration.INSTANCE,
        ShadersModIntegration.INSTANCE,
        CLCIntegration.INSTANCE,
        IC2Integration.INSTANCE,
        AngelicaIntegration.INSTANCE
    );

    public static void log(Level level, String msg) {
        BetterFoliageMod.log.log(level, msg);
    }
}
