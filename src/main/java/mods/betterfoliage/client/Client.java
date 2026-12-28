package mods.betterfoliage.client;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.chunk.Overlay;
import mods.betterfoliage.client.gui.ConfigGuiFactory;
import mods.betterfoliage.client.integration.ForestryIntegration;
import mods.betterfoliage.client.integration.EmbeddiumIntegration;
import mods.betterfoliage.client.integration.OculusLegacyIntegration;
import mods.betterfoliage.client.integration.OptifineCustomColors;
import mods.betterfoliage.client.integration.RubberIntegration;
import mods.betterfoliage.client.integration.ShadersModIntegration;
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
import mods.betterfoliage.client.texture.LeafParticleRegistry;
import mods.betterfoliage.client.texture.LeafRegistry;
import mods.octarinecore.client.KeyHandler;
import mods.octarinecore.client.gui.Utils;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.resource.CenteringTextureGenerator;
import mods.octarinecore.client.resource.ResourceGeneration;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.client.FMLClientHandler;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Level;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

@SideOnly(Side.CLIENT)
public final class Client {

    private Client() {}

    public static List<AbstractBlockRenderingHandler> renderers;
    public static final Set<IBlockState> suppressRenderErrors = new HashSet<IBlockState>();

    public static final GrassGenerator genGrass = new GrassGenerator("bf_gen_grass");
    public static final LeafGenerator genLeaves = new LeafGenerator("bf_gen_leaves");
    public static final CenteringTextureGenerator genReeds = new CenteringTextureGenerator("bf_gen_reeds", 1, 2);

    public static final ResourceGeneration.GeneratorPack generatorPack = new ResourceGeneration.GeneratorPack(
        "Better Foliage generated",
        genGrass,
        genLeaves,
        genReeds
    );

    public static void init() {
        renderers = Arrays.<AbstractBlockRenderingHandler>asList(
            new RenderGrass(),
            new RenderMycelium(),
            new RenderLeaves(),
            new RenderCactus(),
            new RenderLilypad(),
            new RenderReeds(),
            new RenderAlgae(),
            new RenderCoral(),
            new RenderLog(),
            new RenderNetherrack(),
            new RenderConnectedGrass(),
            new RenderConnectedGrassLog()
        );

        Object[] singletons = new Object[] {
            RenderCactus.StandardCactusRegistry.INSTANCE,
            LeafParticleRegistry.INSTANCE,
            Overlay.ChunkOverlayManager.INSTANCE,
            EntityFallingLeavesFX.LeafWindTracker.INSTANCE,
            EntityRisingSoulFX.RisingSoulTextures.INSTANCE
        };

        Object[] integrations = new Object[] {
            ShadersModIntegration.INSTANCE,
            OptifineCustomColors.INSTANCE,
            ForestryIntegration.INSTANCE,
            RubberIntegration.IC2RubberIntegration.INSTANCE,
            RubberIntegration.TechRebornRubberIntegration.INSTANCE
        };

        GrassRegistry.INSTANCE.addRegistry(GrassRegistry.StandardGrassRegistry.INSTANCE);
        LeafRegistry.INSTANCE.addRegistry(LeafRegistry.StandardLeafRegistry.INSTANCE);
        RenderLog.LogRegistry.INSTANCE.addRegistry(RenderLog.StandardLogRegistry.INSTANCE);

        log(Level.INFO, "ShadersMod integration is " + (ShadersModIntegration.isAvailable() ? "enabled" : "disabled"));
        log(Level.INFO, "Optifine custom color support is " + (OptifineCustomColors.isColorAvailable() ? "enabled" : "disabled"));
        log(Level.INFO, "Embeddium Legacy render bridge is " + (EmbeddiumIntegration.isAvailable() ? "enabled" : "disabled"));
        log(Level.INFO, "Nothirium chunk cache support is " + (mods.betterfoliage.client.integration.NothiriumIntegration.isAvailable() ? "enabled" : "disabled"));
        log(Level.INFO, "Oculus Legacy shader wind integration is " + (OculusLegacyIntegration.isAvailable() ? "enabled" : "disabled"));

        new KeyHandler(BetterFoliageMod.MOD_NAME, 66, "key.betterfoliage.gui", new Consumer<InputEvent.KeyInputEvent>() {
            @Override
            public void accept(InputEvent.KeyInputEvent event) {
                FMLClientHandler.instance().showGuiScreen(
                    ConfigGuiFactory.createBFConfigGui(Minecraft.getMinecraft().currentScreen)
                );
            }
        });
    }

    public static void log(Level level, String msg) {
        BetterFoliageMod.log.log(level, "[BetterFoliage] " + msg);
        BetterFoliageMod.logDetail.log(level, msg);
    }

    public static void logDetail(String msg) {
        BetterFoliageMod.logDetail.log(Level.DEBUG, msg);
    }

    public static void logRenderError(IBlockState state, BlockPos location) {
        if (suppressRenderErrors.contains(state)) return;
        suppressRenderErrors.add(state);

        String blockName = Block.REGISTRY.getNameForObject(state.getBlock()).toString();
        String blockLoc = location.getX() + "," + location.getY() + "," + location.getZ();
        Minecraft.getMinecraft().ingameGUI.getChatGUI().printChatMessage(new TextComponentTranslation(
            "betterfoliage.rendererror",
            Utils.textComponent(blockName, TextFormatting.GOLD),
            Utils.textComponent(blockLoc, TextFormatting.GOLD)
        ));
        logDetail("Error rendering block " + state + " at " + blockLoc);
    }
}
