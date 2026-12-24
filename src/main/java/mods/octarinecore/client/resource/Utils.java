package mods.octarinecore.client.resource;

import mods.octarinecore.client.render.PixelFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.SimpleReloadableResourceManager;
import net.minecraft.util.ResourceLocation;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

import static mods.octarinecore.Utils.PI2;
import static mods.octarinecore.Utils.tryDefault;

public final class Utils {
    private Utils() {}

    public static SimpleReloadableResourceManager resourceManager() {
        return (SimpleReloadableResourceManager) Minecraft.getMinecraft().getResourceManager();
    }

    public static ResourceLocation plus(ResourceLocation self, String str) {
        return new ResourceLocation(self.getResourceDomain(), self.getResourcePath() + str);
    }

    public static IResource get(IResourceManager self, String domain, String path) {
        return get(self, new ResourceLocation(domain, path));
    }

    public static IResource get(IResourceManager self, ResourceLocation location) {
        return tryDefault(null, () -> {
            try {
                return self.getResource(location);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    public static BufferedImage loadImage(IResource self) {
        return tryDefault(null, () -> {
            try {
                return ImageIO.read(self.getInputStream());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    public static List<String> getLines(IResource self) {
        List<String> result = new ArrayList<String>();
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(self.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) result.add(line);
            reader.close();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return result;
    }

    public static int get(BufferedImage self, int x, int y) {
        return self.getRGB(x, y);
    }

    public static void set(BufferedImage self, int x, int y, int value) {
        self.setRGB(x, y, value);
    }

    public static InputStream asStream(BufferedImage self) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(self, "PNG", out);
            return new ByteArrayInputStream(out.toByteArray());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static Integer averageColor(TextureAtlasSprite self) {
        ResourceLocation locationNoDirs = new ResourceLocation(self.getIconName());
        ResourceLocation locationWithDirs = new ResourceLocation(locationNoDirs.getResourceDomain(), String.format("textures/blocks/%s.png", locationNoDirs.getResourcePath()));
        IResource resource = get(resourceManager(), locationWithDirs);
        BufferedImage image = resource == null ? null : loadImage(resource);
        if (image == null) return null;

        int numOpaque = 0;
        double sumHueX = 0.0;
        double sumHueY = 0.0;
        float sumSaturation = 0.0f;
        float sumBrightness = 0.0f;
        for (int x = 0; x < image.getWidth(); x++) {
            for (int y = 0; y < image.getHeight(); y++) {
                int pixel = get(image, x, y);
                int alpha = (pixel >> 24) & 255;
                PixelFormat.HSB hsb = PixelFormat.HSB.fromColor(pixel);
                if (alpha == 255) {
                    numOpaque++;
                    sumHueX += Math.cos((hsb.hue - 0.5) * PI2);
                    sumHueY += Math.sin((hsb.hue - 0.5) * PI2);
                    sumSaturation += hsb.saturation;
                    sumBrightness += hsb.brightness;
                }
            }
        }

        float avgHue = (float) (Math.atan2(sumHueY, sumHueX) / PI2 + 0.5);
        return new PixelFormat.HSB(avgHue, sumSaturation / (float) numOpaque, sumBrightness / (float) numOpaque).asColor();
    }

    public static ResourceLocation textureLocation(String iconName) {
        ResourceLocation location = new ResourceLocation(iconName);
        if (location.getResourcePath().startsWith("mcpatcher")) return location;
        return new ResourceLocation(location.getResourceDomain(), "textures/blocks/" + location.getResourcePath());
    }
}
