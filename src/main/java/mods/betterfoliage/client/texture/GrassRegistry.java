package mods.betterfoliage.client.texture;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.config.Config;
import mods.octarinecore.client.render.PixelFormat;
import mods.octarinecore.client.resource.ModelProcessor;
import mods.octarinecore.client.resource.Utils;
import mods.octarinecore.common.config.Matchers;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Logger;

import java.util.List;

public final class GrassRegistry {

    private GrassRegistry() {}

    public static final int defaultGrassColor = 0;

    public static class GrassInfo {
        public final TextureAtlasSprite grassTopTexture;
        public final TextureAtlasSprite grassSideTexture;
        public final TextureAtlasSprite grassOverlayTexture;
        public final Integer overrideColor;

        public GrassInfo(TextureAtlasSprite grassTopTexture, Integer overrideColor) {
            this(grassTopTexture, grassTopTexture, null, overrideColor);
        }

        public GrassInfo(TextureAtlasSprite grassTopTexture, TextureAtlasSprite grassSideTexture, TextureAtlasSprite grassOverlayTexture, Integer overrideColor) {
            this.grassTopTexture = grassTopTexture;
            this.grassSideTexture = grassSideTexture != null ? grassSideTexture : grassTopTexture;
            this.grassOverlayTexture = grassOverlayTexture;
            this.overrideColor = overrideColor;
        }
    }

    public static class Registry extends ModelProcessor.ModelRenderRegistryRoot<GrassInfo> {
        public static final Registry INSTANCE = new Registry();
    }

    public static final Registry INSTANCE = Registry.INSTANCE;

    public static class StandardGrassRegistry extends ModelProcessor.ModelRenderRegistryConfigurable<GrassInfo> {
        public static final StandardGrassRegistry INSTANCE = new StandardGrassRegistry();

        @Override
        public Logger getLogger() {
            return BetterFoliageMod.logDetail;
        }

        @Override
        public Matchers.IBlockMatcher getMatchClasses() {
            return Config.INSTANCE.blocks.grassClasses;
        }

        @Override
        public List<Matchers.ModelTextureList> getModelTextures() {
            return Config.INSTANCE.blocks.grassModels.list;
        }

        @Override
        public ModelProcessor.ModelRenderKey<GrassInfo> processModel(IBlockState state, List<String> textures) {
            String top = textures.get(0);
            String side = textures.size() > 1 ? textures.get(1) : top;
            String overlay = textures.size() > 2 ? textures.get(2) : null;
            return new StandardGrassKey(getLogger(), top, side, overlay);
        }
    }

    public static class StandardGrassKey implements ModelProcessor.ModelRenderKey<GrassInfo> {
        public final Logger logger;
        public final String textureName;
        public final String sideTextureName;
        public final String overlayTextureName;

        public StandardGrassKey(Logger logger, String textureName) {
            this(logger, textureName, textureName, null);
        }

        public StandardGrassKey(Logger logger, String textureName, String sideTextureName, String overlayTextureName) {
            this.logger = logger;
            this.textureName = textureName;
            this.sideTextureName = sideTextureName;
            this.overlayTextureName = overlayTextureName;
        }

        @Override
        public Logger getLogger() {
            return logger;
        }

        @Override
        public GrassInfo resolveSprites(TextureMap atlas) {
            String logName = "StandardGrassKey";
            TextureAtlasSprite texture = Utils.get(atlas, textureName);
            if (texture == null) texture = atlas.getMissingSprite();
            TextureAtlasSprite side = sideTextureName == null ? texture : Utils.get(atlas, sideTextureName);
            if (side == null) side = texture;
            TextureAtlasSprite overlay = overlayTextureName == null ? null : Utils.get(atlas, overlayTextureName);
            boolean looksLikeVanillaGrass = (textureName != null && textureName.contains("grass"))
                || (sideTextureName != null && sideTextureName.contains("grass"));
            if ((overlay == null || overlay == atlas.getMissingSprite()) && looksLikeVanillaGrass) {
                TextureAtlasSprite fallbackOverlay = Utils.get(atlas, "minecraft:blocks/grass_side_overlay");
                overlay = (fallbackOverlay != null && fallbackOverlay != atlas.getMissingSprite()) ? fallbackOverlay : null;
            }
            logger.log(Level.DEBUG, logName + ": texture " + textureName);
            Integer avg = Utils.averageColor(texture);
            PixelFormat.HSB hsb = PixelFormat.HSB.fromColor(avg != null ? avg : defaultGrassColor);
            Integer overrideColor;
            if (hsb.saturation >= Config.INSTANCE.shortGrass.saturationThreshold.get()) {
                logger.log(Level.DEBUG, logName + ":         brightness " + hsb.brightness);
                logger.log(Level.DEBUG, logName + ":         saturation " + hsb.saturation + " >= " + Config.INSTANCE.shortGrass.saturationThreshold.get() + ", using texture color");
                overrideColor = hsb.copy(hsb.hue, hsb.saturation, Math.min(0.9f, hsb.brightness * 2.0f)).asColor();
            } else {
                logger.log(Level.DEBUG, logName + ":         saturation " + hsb.saturation + " < " + Config.INSTANCE.shortGrass.saturationThreshold.get() + ", using block color");
                overrideColor = null;
            }
            return new GrassInfo(texture, side, overlay, overrideColor);
        }
    }
}
