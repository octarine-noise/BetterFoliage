package mods.betterfoliage.client.texture;

import mods.betterfoliage.BetterFoliageMod;
import mods.octarinecore.Utils;
import mods.octarinecore.client.resource.ResourceGeneration;
import mods.octarinecore.client.resource.TextureGenerator;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.util.function.Function;

public class LeafGenerator extends TextureGenerator {

    public LeafGenerator(String domain) {
        super(domain);
    }

    @Override
    public BufferedImage generate(ResourceGeneration.ParameterList params) {
        mods.octarinecore.Utils.Pair<ResourceType, ResourceLocation> target = targetResource(params);
        String leafType = params.get("type") != null ? params.get("type") : "default";

        ResourceLocation stripped = Utils.stripStart(Utils.stripStart(target.second, "textures/"), "blocks/");
        ResourceLocation handDrawnLoc = new ResourceLocation(
            BetterFoliageMod.DOMAIN,
            stripped.getNamespace() + "/textures/blocks/" + stripped.getPath()
        );
        IResource handDrawn = mods.octarinecore.client.resource.Utils.get(
            mods.octarinecore.client.resource.Utils.resourceManager(), handDrawnLoc);
        if (handDrawn != null) {
            BufferedImage image = mods.octarinecore.client.resource.Utils.loadImage(handDrawn);
            if (image != null) return image;
        }

        IResource baseResource = mods.octarinecore.client.resource.Utils.get(
            mods.octarinecore.client.resource.Utils.resourceManager(), target.second);
        BufferedImage baseTexture = baseResource == null ? null : mods.octarinecore.client.resource.Utils.loadImage(baseResource);
        if (baseTexture == null) return null;
        int size = baseTexture.getWidth();
        if (size <= 0) return null;
        int frames = Math.max(1, baseTexture.getHeight() / size);

        IResource maskResource = getLeafMask(leafType, size * 2);
        if (maskResource == null) maskResource = getLeafMask("default", size * 2);
        final BufferedImage maskTexture = maskResource == null ? null : mods.octarinecore.client.resource.Utils.loadImage(maskResource);

        BufferedImage leafTexture = new BufferedImage(size * 2, size * 2 * frames, BufferedImage.TYPE_4BYTE_ABGR);
        Graphics graphics = leafTexture.createGraphics();

        for (int frame = 0; frame < frames; frame++) {
            if (size * frame + size > baseTexture.getHeight() || size > baseTexture.getWidth()) break;
            BufferedImage baseFrame = baseTexture.getSubimage(0, size * frame, size, size);
            BufferedImage leafFrame = new BufferedImage(size * 2, size * 2, BufferedImage.TYPE_4BYTE_ABGR);

            Graphics leafGraphics = leafFrame.createGraphics();
            leafGraphics.drawImage(baseFrame, 0, 0, null);
            leafGraphics.drawImage(baseFrame, 0, size, null);
            leafGraphics.drawImage(baseFrame, size, 0, null);
            leafGraphics.drawImage(baseFrame, size, size, null);

            if (target.first == ResourceType.COLOR && maskTexture != null) {
                for (int x = 0; x < size * 2; x++) {
                    for (int y = 0; y < size * 2; y++) {
                        long basePixel = mods.octarinecore.client.resource.Utils.get(leafFrame, x, y) & 0xFFFFFFFFL;
                        int scaleX = x * maskTexture.getWidth() / (size * 2);
                        int scaleY = y * maskTexture.getHeight() / (size * 2);
                        long maskPixel = (mods.octarinecore.client.resource.Utils.get(maskTexture, scaleX, scaleY) & 0xFF000000L) | 0xFFFFFFL;
                        mods.octarinecore.client.resource.Utils.set(leafFrame, x, y, (int) (basePixel & maskPixel));
                    }
                }
            }

            graphics.drawImage(leafFrame, 0, size * frame * 2, null);
        }

        return leafTexture;
    }

    public IResource getLeafMask(final String type, int maxSize) {
        return getMultisizeTexture(maxSize, new Function<Integer, ResourceLocation>() {
            @Override
            public ResourceLocation apply(Integer size) {
                return new ResourceLocation(BetterFoliageMod.DOMAIN, "textures/blocks/leafmask_" + size + "_" + type + ".png");
            }
        });
    }
}
