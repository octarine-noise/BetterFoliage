package mods.betterfoliage.client.texture;

import mods.octarinecore.client.resource.ResourceGeneration;
import mods.octarinecore.client.resource.TextureGenerator;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;

import java.awt.Graphics;
import java.awt.image.BufferedImage;

public class GrassGenerator extends TextureGenerator {

    public GrassGenerator(String domain) {
        super(domain);
    }

    @Override
    public BufferedImage generate(ResourceGeneration.ParameterList params) {
        mods.octarinecore.Utils.Pair<ResourceType, ResourceLocation> target = targetResource(params);
        boolean isSnowed = params.get("snowed") != null && Boolean.parseBoolean(params.get("snowed"));

        IResource resource = mods.octarinecore.client.resource.Utils.get(
            mods.octarinecore.client.resource.Utils.resourceManager(), target.second);
        BufferedImage baseTexture = resource == null ? null : mods.octarinecore.client.resource.Utils.loadImage(resource);
        if (baseTexture == null) return null;

        BufferedImage result = new BufferedImage(baseTexture.getWidth(), baseTexture.getHeight(), BufferedImage.TYPE_4BYTE_ABGR);
        Graphics graphics = result.createGraphics();

        int size = baseTexture.getWidth();
        int frames = baseTexture.getHeight() / size;

        for (int frame = 0; frame < frames; frame++) {
            BufferedImage baseFrame = baseTexture.getSubimage(0, size * frame, size, size);
            BufferedImage grassFrame = new BufferedImage(size, size, BufferedImage.TYPE_4BYTE_ABGR);
            grassFrame.createGraphics().drawImage(baseFrame, 0, 3 * size / 8, null);
            graphics.drawImage(grassFrame, 0, size * frame, null);
        }

        if (isSnowed && target.first == ResourceType.COLOR) {
            for (int x = 0; x < result.getWidth(); x++) {
                for (int y = 0; y < result.getHeight(); y++) {
                    mods.octarinecore.client.resource.Utils.set(
                        result, x, y,
                        Utils.blendRGB(mods.octarinecore.client.resource.Utils.get(result, x, y), 16777215, 2, 3)
                    );
                }
            }
        }

        return result;
    }
}
