package mods.betterfoliage.util;

import com.mojang.blaze3d.platform.NativeImage;
import mods.betterfoliage.mixin.SpriteContentsAccessor;
import mods.betterfoliage.model.Quads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.data.AtlasIds;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.resources.Identifier;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Logger;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;

public final class Sprites {

    private Sprites() {}

    public enum Atlas {
        BLOCKS(TextureAtlas.LOCATION_BLOCKS, AtlasIds.BLOCKS),
        PARTICLES(TextureAtlas.LOCATION_PARTICLES, AtlasIds.PARTICLES);

        public final Identifier resourceId;

        private final Identifier atlasId;

        Atlas(Identifier resourceId, Identifier atlasId) {
            this.resourceId = resourceId;
            this.atlasId = atlasId;
        }

        public Identifier file(Identifier resource) {
            return Identifier.fromNamespaceAndPath(resource.getNamespace(), "textures/" + resource.getPath() + ".png");
        }

        private TextureAtlas atlas() {
            return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(atlasId);
        }

        public TextureAtlasSprite get(Identifier location) {
            return atlas().getSprite(location);
        }
    }

    public static TextureAtlasSprite get(TextureAtlas atlas, Identifier res) {
        return atlas.getSprite(res);
    }

    public static TextureAtlasSprite get(TextureAtlas atlas, String name) {
        return get(atlas, Identifier.parse(name));
    }

    public static BufferedImage loadSprite(ResourceManager manager, Identifier id) throws IOException {
        Resource resource = Resources.get(manager, id);
        if (resource == null) {
            throw new IOException("Cannot load resource " + id);
        }
        BufferedImage image = loadImage(resource);
        if (image == null) {
            throw new IOException("Cannot load resource " + id);
        }
        return image;
    }

    public static BufferedImage loadImage(Resource resource) throws IOException {
        try (java.io.InputStream stream = resource.open()) {
            return ImageIO.read(stream);
        }
    }

    public static int getPixel(BufferedImage image, int x, int y) {
        return image.getRGB(x, y);
    }

    public static void setPixel(BufferedImage image, int x, int y, int value) {
        image.setRGB(x, y, value);
    }

    public static byte[] bytes(BufferedImage image) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "PNG", out);
        return out.toByteArray();
    }

    public static Quads.HSB averageColor(TextureAtlasSprite sprite) {
        int numOpaque = 0;
        double sumHueX = 0.0;
        double sumHueY = 0.0;
        float sumSaturation = 0.0f;
        float sumBrightness = 0.0f;
        NativeImage image = ((SpriteContentsAccessor) sprite.contents()).betterfoliage$getOriginalImage();
        for (int x = 0; x < sprite.contents().width(); x++) {
            for (int y = 0; y < sprite.contents().height(); y++) {
                int pixel = net.minecraft.util.ARGB.toABGR(image.getPixel(x, y));
                int alpha = (pixel >>> 24) & 255;
                Quads.HSB hsb = Quads.HSB.fromColorRGBA(pixel);
                if (alpha == 255) {
                    numOpaque++;
                    sumHueX += Math.cos(((double) hsb.hue - 0.5) * Misc.PI2);
                    sumHueY += Math.sin(((double) hsb.hue - 0.5) * Misc.PI2);
                    sumSaturation += hsb.saturation;
                    sumBrightness += hsb.brightness;
                }
            }
        }
        float avgHue = (float) (Math.atan2(sumHueY, sumHueX) / Misc.PI2 + 0.5);
        return new Quads.HSB(avgHue, sumSaturation / numOpaque, sumBrightness / numOpaque);
    }

    public static Quads.HSB averageHSB(Identifier location) throws IOException {
        BufferedImage image = loadSprite(Resources.resourceManager(), location);
        int numOpaque = 0;
        double sumHueX = 0.0;
        double sumHueY = 0.0;
        float sumSaturation = 0.0f;
        float sumBrightness = 0.0f;
        for (int x = 0; x < image.getWidth(); x++) {
            for (int y = 0; y < image.getWidth(); y++) {
                int pixel = getPixel(image, x, y);
                int alpha = (pixel >>> 24) & 255;
                Quads.HSB hsb = Quads.HSB.fromColorBGRA(pixel);
                if (alpha == 255) {
                    numOpaque++;
                    sumHueX += Math.cos(((double) hsb.hue - 0.5) * Misc.PI2);
                    sumHueY += Math.sin(((double) hsb.hue - 0.5) * Misc.PI2);
                    sumSaturation += hsb.saturation;
                    sumBrightness += hsb.brightness;
                }
            }
        }
        float avgHue = (float) (Math.atan2(sumHueY, sumHueX) / Misc.PI2 + 0.5);
        return new Quads.HSB(avgHue, sumSaturation / numOpaque, sumBrightness / numOpaque);
    }

    public static Quads.HSB brighten(Quads.HSB hsb, float multiplier, float floor, float ceiling) {
        float brightness = hsb.brightness * multiplier;
        brightness = Math.min(Math.max(ceiling, hsb.brightness), brightness);
        brightness = Math.max(Math.min(floor, hsb.brightness), brightness);
        return new Quads.HSB(hsb.hue, hsb.saturation, brightness);
    }

    public static Quads.HSB brighten(Quads.HSB hsb) {
        return brighten(hsb, 1.5f, 0.1f, 0.9f);
    }

    public static Quads.HSB saturate(Quads.HSB hsb, float multiplier, float floor, float ceiling) {
        float saturation = hsb.saturation * multiplier;
        saturation = Math.min(Math.max(ceiling, hsb.saturation), saturation);
        saturation = Math.max(Math.min(floor, hsb.saturation), saturation);
        return new Quads.HSB(hsb.hue, saturation, hsb.brightness);
    }

    public static Quads.HSB saturate(Quads.HSB hsb) {
        return saturate(hsb, 1.5f, 0.1f, 0.9f);
    }

    public static int blendRGB(int rgb1, int rgb2, int weight1, int weight2) {
        int r = (((rgb1 >> 16) & 255) * weight1 + ((rgb2 >> 16) & 255) * weight2) / (weight1 + weight2);
        int g = (((rgb1 >> 8) & 255) * weight1 + ((rgb2 >> 8) & 255) * weight2) / (weight1 + weight2);
        int b = ((rgb1 & 255) * weight1 + (rgb2 & 255) * weight2) / (weight1 + weight2);
        int a = (rgb1 >>> 24) & 255;
        return ((a << 24) | (r << 16) | (g << 8) | b);
    }

    public static void logColorOverride(Logger logger, double threshold, Quads.HSB hsb) {
        if (hsb.saturation >= threshold) {
            logger.log(Level.INFO, "         brightness " + hsb.brightness);
            logger.log(Level.INFO, "         saturation " + hsb.saturation + " >= " + threshold + ", will use texture color");
        } else {
            logger.log(Level.INFO, "         saturation " + hsb.saturation + " < " + threshold + ", will use block color");
        }
    }

    public static Quads.Color colorOverride(Quads.HSB hsb, double threshold) {
        if (hsb.saturation < threshold) {
            return null;
        }
        float brightness = (float) Math.min(hsb.brightness * 2.0f, 0.9f);
        Quads.HSB adjusted = new Quads.HSB(hsb.hue, hsb.saturation, brightness);
        return new Quads.Color(adjusted.asInt());
    }
}