package mods.betterfoliage.client.texture;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.integration.OptifineCTM;
import mods.octarinecore.client.render.PixelFormat.HSB;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;
import org.apache.logging.log4j.Level;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import static mods.octarinecore.client.resource.Utils.averageColor;

/** Collects and manages rendering-related information for grass blocks. */
@SideOnly(Side.CLIENT)
public class GrassRegistry {

    public static final GrassRegistry INSTANCE = new GrassRegistry();

    public static final int defaultGrassColor = 0;

    public static final Map<IIcon, GrassInfo> grass = new HashMap<IIcon, GrassInfo>();

    static {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    /** Rendering-related information for a grass block. */
    public static class GrassInfo {
        /** Top texture of the grass block. */
        public final TextureAtlasSprite grassTopTexture;

        /**
         * Color to use for Short Grass rendering instead of the biome color.
         *
         * Value is null if the texture is mostly grey (the saturation of its average color is under a configurable limit),
         * the average color of the texture (significantly brightened) otherwise.
         */
        public final Integer overrideColor;

        public GrassInfo(TextureAtlasSprite grassTopTexture, Integer overrideColor) {
            this.grassTopTexture = grassTopTexture;
            this.overrideColor = overrideColor;
        }
    }

    @SubscribeEvent
    public void handleTextureReload(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 0) return;
        grass.clear();
        Client.log(Level.INFO, "Inspecting grass textures");

        for (Object obj : Block.blockRegistry) {
            Block block = (Block) obj;
            if (Config.blocks.grass.matchesClass(block)) {
                block.registerBlockIcons(location -> {
                    TextureAtlasSprite original = event.map.getTextureExtry(location);
                    Client.log(Level.DEBUG, "Found grass texture: " + location);
                    registerGrass(event.map, original);

                    if (OptifineCTM.isAvailable()) {
                        Collection<IIcon> ctmIcons = OptifineCTM.getAllCTM(original);
                        if (!ctmIcons.isEmpty()) {
                            Client.log(Level.INFO, "Found " + ctmIcons.size() + " CTM variants for texture " + original.getIconName());
                            for (IIcon ctmIcon : ctmIcons) {
                                registerGrass(event.map, (TextureAtlasSprite) ctmIcon);
                            }
                        }
                    }

                    return original;
                });

                if (OptifineCTM.isAvailable()) {
                    Collection<IIcon> ctmIcons = OptifineCTM.getAllCTM(block);
                    if (!ctmIcons.isEmpty()) {
                        Client.log(Level.INFO, "Found " + ctmIcons.size() + " CTM variants for block " + Block.getIdFromBlock(block));
                        for (IIcon ctmIcon : ctmIcons) {
                            registerGrass(event.map, (TextureAtlasSprite) ctmIcon);
                        }
                    }
                }
            }
        }
    }

    public static void registerGrass(TextureMap atlas, TextureAtlasSprite icon) {
        INSTANCE.registerGrassInstance(atlas, icon);
    }

    public void registerGrassInstance(TextureMap atlas, TextureAtlasSprite icon) {
        Integer avg = averageColor(icon);
        HSB hsb = HSB.fromColor(avg != null ? avg : defaultGrassColor);
        Integer overrideColor = hsb.saturation > Config.shortGrass.saturationThreshold.get()
            ? hsb.copy(0.8f).asColor()
            : null;
        grass.put(icon, new GrassInfo(icon, overrideColor));
    }
}
