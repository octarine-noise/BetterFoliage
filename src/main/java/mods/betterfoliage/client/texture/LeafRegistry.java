package mods.betterfoliage.client.texture;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.integration.OptifineCTM;
import mods.octarinecore.Utils;
import mods.octarinecore.client.resource.ResourceHandler.IconSet;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;
import org.apache.logging.log4j.Level;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import static mods.octarinecore.client.resource.Utils.averageColor;

/** Collects and manages rendering-related information for leaf blocks. */
@SideOnly(Side.CLIENT)
public class LeafRegistry {

    public static final LeafRegistry INSTANCE = new LeafRegistry();

    public static final int defaultLeafColor = 0;

    public static final Map<IIcon, LeafInfo> leaves = new HashMap<IIcon, LeafInfo>();
    public static final Map<String, IconSet> particles = new HashMap<String, IconSet>();
    public static final TextureMatcher typeMappings = new TextureMatcher();

    static {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    /** Rendering-related information for a leaf block. */
    public static class LeafInfo {
        /** The generated round leaf texture. */
        public final TextureAtlasSprite roundLeafTexture;

        /** Type of the leaf block (configurable by user). */
        public final String leafType;

        /** Average color of the round leaf texture. */
        public final int averageColor;

        public LeafInfo(TextureAtlasSprite roundLeafTexture, String leafType) {
            this.roundLeafTexture = roundLeafTexture;
            this.leafType = leafType;
            Integer avg = averageColor(roundLeafTexture);
            this.averageColor = avg != null ? avg : defaultLeafColor;
        }

        public LeafInfo(TextureAtlasSprite roundLeafTexture, String leafType, int averageColor) {
            this.roundLeafTexture = roundLeafTexture;
            this.leafType = leafType;
            this.averageColor = averageColor;
        }

        /** [IconSet] of the textures to use for leaf particles emitted from this block. */
        public IconSet particleTextures() {
            return particles.get(leafType);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void handleTextureReload(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 0) return;
        leaves.clear();
        particles.clear();
        typeMappings.loadMappings(new ResourceLocation("betterfoliage", "leafTextureMappings.cfg"));
        Client.log(Level.INFO, "Generating leaf textures");

        IconSet defaultParticles = new IconSet("betterfoliage", "falling_leaf_default_%d");
        defaultParticles.onStitch(event.map);
        particles.put("default", defaultParticles);

        for (Object obj : Block.blockRegistry) {
            Block block = (Block) obj;
            if (Config.blocks.leaves.matchesClass(block)) {
                block.registerBlockIcons(location -> {
                    TextureAtlasSprite original = event.map.getTextureExtry(location);
                    Client.log(Level.INFO, "Found leaf texture: " + location);
                    registerLeaf(event.map, original);

                    if (OptifineCTM.isAvailable()) {
                        Collection<IIcon> ctmIcons = OptifineCTM.getAllCTM(original);
                        if (!ctmIcons.isEmpty()) {
                            Client.log(Level.INFO, "Found " + ctmIcons.size() + " CTM variants for texture " + original.getIconName());
                            for (IIcon ctmIcon : ctmIcons) {
                                registerLeaf(event.map, (TextureAtlasSprite) ctmIcon);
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
                            registerLeaf(event.map, (TextureAtlasSprite) ctmIcon);
                        }
                    }
                }
            }
        }

        String[] leafTypes = new String[] { "deciduous", "conifers", "jungle", "willow", "maple", "palm" };
        String[] renderTypes = new String[] { "plain", "fancy", "changed" };
        for (String leafType : leafTypes) {
            for (String renderType : renderTypes) {
                String location = "forestry:leaves/" + leafType + "." + renderType;
                TextureAtlasSprite original = event.map.getTextureExtry(location);
                if (original != null) {
                    Client.log(Level.INFO, "Found Forestry leaf texture: " + location);
                    registerLeaf(event.map, original);
                }
            }
        }
    }

    public static void registerLeaf(TextureMap atlas, TextureAtlasSprite icon) {
        INSTANCE.registerLeafInstance(atlas, icon);
    }

    public void registerLeafInstance(TextureMap atlas, TextureAtlasSprite icon) {
        String leafType = typeMappings.getType(icon);
        if (leafType == null) leafType = "default";
        IIcon generated = atlas.registerIcon(
            Client.genLeaves.generatedResource(icon.getIconName(), Utils.pair("type", leafType)).toString()
        );
        leafType = registerParticle(atlas, leafType);
        leaves.put(icon, new LeafInfo((TextureAtlasSprite) generated, leafType));
    }

    public static String registerParticle(TextureMap atlas, String leafType) {
        return INSTANCE.registerParticleInstance(atlas, leafType);
    }

    public String registerParticleInstance(TextureMap atlas, String leafType) {
        if (!particles.containsKey(leafType)) {
            IconSet particleSet = new IconSet("betterfoliage", "falling_leaf_" + leafType + "_%d");
            particleSet.onStitch(atlas);
            if (particleSet.num == 0) {
                Client.log(Level.WARN, "Leaf particle textures not found for leaf type: " + leafType);
                return "default";
            } else {
                particles.put(leafType, particleSet);
            }
        }
        return leafType;
    }
}
