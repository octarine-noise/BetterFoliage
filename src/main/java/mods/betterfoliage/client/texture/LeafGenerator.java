package mods.betterfoliage.client.texture;

import mods.betterfoliage.BetterFoliageMod;
import mods.octarinecore.Utils;
import mods.octarinecore.client.resource.ResourceGeneration.ParameterList;
import mods.octarinecore.client.resource.TextureGenerator;
import mods.octarinecore.client.resource.TextureGenerator.ResourceType;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static mods.octarinecore.Utils.stripStart;
import static mods.octarinecore.client.resource.Utils.get;
import static mods.octarinecore.client.resource.Utils.loadImage;
import static mods.octarinecore.client.resource.Utils.resourceManager;
import static mods.octarinecore.client.resource.Utils.set;

/**
 * Generate round leaf textures from leaf block textures.
 * The base texture is tiled 2x2, then parts of it are made transparent by applying a mask to the alpha channel.
 *
 * Generator parameter _type_: Leaf type (configurable by user). Different leaf types may have their own alpha mask.
 */
public class LeafGenerator extends TextureGenerator {

    public LeafGenerator(String domain) {
        super(domain);
    }

    @Override
    public BufferedImage generate(ParameterList params) {
        Utils.Pair<ResourceType, ResourceLocation> target = targetResource(params);
        String leafType = params.get("type");
        if (leafType == null) leafType = "default";

        ResourceLocation stripped = stripStart(stripStart(target.second, "textures/"), "blocks/");
        ResourceLocation handDrawnLoc = new ResourceLocation(
            BetterFoliageMod.DOMAIN,
            stripped.getResourceDomain() + "/textures/blocks/" + stripped.getResourcePath()
        );
        IResource handDrawn = get(resourceManager(), handDrawnLoc);
        if (handDrawn != null) {
            BufferedImage handDrawnImage = loadImage(handDrawn);
            if (handDrawnImage != null) return handDrawnImage;
        }

        IResource baseResource = get(resourceManager(), target.second);
        BufferedImage baseTexture = baseResource == null ? null : loadImage(baseResource);
        if (baseTexture == null) return null;
        int size = baseTexture.getWidth();
        int frames = baseTexture.getHeight() / size;

        IResource maskResource = getLeafMask(leafType, size * 2);
        if (maskResource == null) maskResource = getLeafMask("default", size * 2);
        final BufferedImage maskTexture = maskResource == null ? null : loadImage(maskResource);

        BufferedImage leafTexture = new BufferedImage(size * 2, size * 2 * frames, BufferedImage.TYPE_4BYTE_ABGR);
        Graphics2D graphics = leafTexture.createGraphics();

        for (int frame = 0; frame <= frames - 1; frame++) {
            BufferedImage baseFrame = baseTexture.getSubimage(0, size * frame, size, size);
            BufferedImage leafFrame = new BufferedImage(size * 2, size * 2, BufferedImage.TYPE_4BYTE_ABGR);

            Graphics2D leafGraphics = leafFrame.createGraphics();
            leafGraphics.drawImage(baseFrame, 0, 0, null);
            leafGraphics.drawImage(baseFrame, 0, size, null);
            leafGraphics.drawImage(baseFrame, size, 0, null);
            leafGraphics.drawImage(baseFrame, size, size, null);

            if (target.first == ResourceType.COLOR && maskTexture != null) {
                for (int x = 0; x <= size * 2 - 1; x++) {
                    for (int y = 0; y <= size * 2 - 1; y++) {
                        long basePixel = get(leafFrame, x, y) & 0xFFFFFFFFL;
                        int scaleX = x * maskTexture.getWidth() / (size * 2);
                        int scaleY = y * maskTexture.getHeight() / (size * 2);
                        long maskPixel = (get(maskTexture, scaleX, scaleY) & 0xFF000000L) | 0xFFFFFFL;
                        set(leafFrame, x, y, (int) (basePixel & maskPixel));
                    }
                }
            }

            graphics.drawImage(leafFrame, 0, size * frame * 2, null);
        }

        return leafTexture;
    }

    /**
     * Get the alpha mask to use
     *
     * @param type Alpha mask type.
     * @param maxSize Preferred mask size.
     */
    public IResource getLeafMask(final String type, int maxSize) {
        return getMultisizeTexture(maxSize, size ->
            new ResourceLocation(BetterFoliageMod.DOMAIN, "textures/blocks/leafmask_" + size + "_" + type + ".png")
        );
    }
}
