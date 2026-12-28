package mods.octarinecore.client.resource;

import mods.betterfoliage.loader.Refs;
import mods.octarinecore.client.render.PixelFormat;
import mods.octarinecore.metaprog.Reflection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ModelBlock;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.SimpleReloadableResourceManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.IModel;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

import static mods.octarinecore.Utils.PI2;
import static mods.octarinecore.Utils.stripStart;
import static mods.octarinecore.Utils.tryDefault;

public final class Utils {

    private Utils() {}

    /** Concise getter for the Minecraft resource manager. */
    public static SimpleReloadableResourceManager resourceManager() {
        return (SimpleReloadableResourceManager) Minecraft.getMinecraft().getResourceManager();
    }

    /** Append a string to the ResourceLocation's path. */
    public static ResourceLocation plus(ResourceLocation self, String str) {
        return new ResourceLocation(self.getNamespace(), self.getPath() + str);
    }

    public static IResource get(IResourceManager self, String domain, String path) {
        return get(self, new ResourceLocation(domain, path));
    }

    public static IResource get(final IResourceManager self, final ResourceLocation location) {
        return tryDefault(null, new Callable<IResource>() {
            @Override
            public IResource call() throws Exception {
                return self.getResource(location);
            }
        });
    }

    public static TextureAtlasSprite get(TextureMap self, String name) {
        return self.getTextureExtry(new ResourceLocation(name).toString());
    }

    public static TextureAtlasSprite get(TextureMap self, ResourceLocation res) {
        return self.getTextureExtry(res.toString());
    }

    /** Load an image resource. */
    public static BufferedImage loadImage(IResource self) {
        try {
            return ImageIO.read(self.getInputStream());
        } catch (Exception e) {
            return null;
        }
    }

    /** Get the lines of a text resource. */
    public static List<String> getLines(IResource self) {
        List<String> result = new ArrayList<String>();
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(self.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) result.add(line);
            reader.close();
        } catch (Exception ignored) {
        }
        return result;
    }

    public static int get(BufferedImage self, int x, int y) {
        return self.getRGB(x, y);
    }

    public static void set(BufferedImage self, int x, int y, int value) {
        self.setRGB(x, y, value);
    }

    /** Get an InputStream to an image object in PNG format. */
    public static InputStream asStream(BufferedImage self) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(self, "PNG", out);
            return new ByteArrayInputStream(out.toByteArray());
        } catch (Exception e) {
            return null;
        }
    }

    public static Integer averageColor(TextureAtlasSprite self) {
        ResourceLocation locationNoDirs = stripStart(new ResourceLocation(self.getIconName()), "blocks/");
        ResourceLocation locationWithDirs = new ResourceLocation(
            locationNoDirs.getNamespace(),
            String.format("textures/blocks/%s.png", locationNoDirs.getPath())
        );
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
        ResourceLocation loc = new ResourceLocation(iconName);
        if (loc.getPath().startsWith("mcpatcher")) return loc;
        return new ResourceLocation(loc.getNamespace(), "textures/" + loc.getPath());
    }

    @SuppressWarnings("unchecked")
    public static List<mods.octarinecore.Utils.Pair<ModelBlock, ResourceLocation>> modelBlockAndLoc(IModel self) {
        if (Refs.VanillaModelWrapper.isInstance(self)) {
            List<mods.octarinecore.Utils.Pair<ModelBlock, ResourceLocation>> result =
                new ArrayList<mods.octarinecore.Utils.Pair<ModelBlock, ResourceLocation>>();
            ModelBlock model = (ModelBlock) Refs.model_VMW.get(self);
            ResourceLocation location = (ResourceLocation) Refs.location_VMW.get(self);
            if (model != null && location != null) {
                result.add(mods.octarinecore.Utils.Pair.of(model, location));
            }
            return result;
        } else if (Refs.WeightedRandomModel.isInstance(self)) {
            Object models = Refs.models_WRM.get(self);
            if (models != null) {
                List<mods.octarinecore.Utils.Pair<ModelBlock, ResourceLocation>> result =
                    new ArrayList<mods.octarinecore.Utils.Pair<ModelBlock, ResourceLocation>>();
                for (IModel model : (List<IModel>) models) result.addAll(modelBlockAndLoc(model));
                return result;
            }
        } else if (Refs.MultipartModel.isInstance(self)) {
            Object parts = Refs.partModels_MPM.get(self);
            if (parts != null) {
                List<mods.octarinecore.Utils.Pair<ModelBlock, ResourceLocation>> result =
                    new ArrayList<mods.octarinecore.Utils.Pair<ModelBlock, ResourceLocation>>();
                if (parts instanceof Map) {
                    for (Object model : ((Map<?, ?>) parts).values()) {
                        if (model instanceof IModel) result.addAll(modelBlockAndLoc((IModel) model));
                    }
                } else if (parts instanceof Iterable) {
                    for (Object model : (Iterable<?>) parts) {
                        if (model instanceof IModel) result.addAll(modelBlockAndLoc((IModel) model));
                    }
                }
                return result;
            }
        } else if (Refs.MultiModel.isInstance(self)) {
            List<mods.octarinecore.Utils.Pair<ModelBlock, ResourceLocation>> result =
                new ArrayList<mods.octarinecore.Utils.Pair<ModelBlock, ResourceLocation>>();
            Object base = Refs.base_MM.get(self);
            if (base instanceof IModel) result.addAll(modelBlockAndLoc((IModel) base));
            collectNestedModels(self, result);
            return result;
        } else {
            List<mods.octarinecore.Utils.Pair<ModelBlock, ResourceLocation>> result =
                new ArrayList<mods.octarinecore.Utils.Pair<ModelBlock, ResourceLocation>>();
            collectNestedModels(self, result);
            return result;
        }
        List<mods.octarinecore.Utils.Pair<ModelBlock, ResourceLocation>> fallback =
            new ArrayList<mods.octarinecore.Utils.Pair<ModelBlock, ResourceLocation>>();
        collectNestedModels(self, fallback);
        return fallback;
    }

    @SuppressWarnings("unchecked")
    private static void collectNestedModels(IModel self, List<mods.octarinecore.Utils.Pair<ModelBlock, ResourceLocation>> result) {
        Class<?> type = self.getClass();
        while (type != null && type != Object.class) {
            for (java.lang.reflect.Field field : type.getDeclaredFields()) {
                try {
                    field.setAccessible(true);
                    Object value = field.get(self);
                    if (value instanceof IModel) {
                        result.addAll(modelBlockAndLoc((IModel) value));
                    } else if (value instanceof Iterable) {
                        for (Object element : (Iterable<?>) value) {
                            if (element instanceof IModel) result.addAll(modelBlockAndLoc((IModel) element));
                        }
                    } else if (value instanceof Map) {
                        for (Object element : ((Map<?, ?>) value).values()) {
                            if (element instanceof IModel) result.addAll(modelBlockAndLoc((IModel) element));
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
            type = type.getSuperclass();
        }
    }

    public static boolean derivesFrom(mods.octarinecore.Utils.Pair<ModelBlock, ResourceLocation> self, ResourceLocation targetLocation) {
        if (stripStart(self.second, "models/").equals(targetLocation)) return true;
        if (self.first.parent != null && self.first.getParentLocation() != null) {
            return derivesFrom(mods.octarinecore.Utils.Pair.of(self.first.parent, self.first.getParentLocation()), targetLocation);
        }
        return false;
    }
}
