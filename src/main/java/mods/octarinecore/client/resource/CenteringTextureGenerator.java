package mods.octarinecore.client.resource;

import java.awt.image.BufferedImage;

import static mods.octarinecore.client.resource.Utils.get;
import static mods.octarinecore.client.resource.Utils.loadImage;
import static mods.octarinecore.client.resource.Utils.resourceManager;

public class CenteringTextureGenerator extends TextureGenerator {
    public final int aspectWidth;
    public final int aspectHeight;

    public CenteringTextureGenerator(String domain, int aspectWidth, int aspectHeight) {
        super(domain);
        this.aspectWidth = aspectWidth;
        this.aspectHeight = aspectHeight;
    }

    @Override
    public BufferedImage generate(ResourceGeneration.ParameterList params) {
        mods.octarinecore.Utils.Pair<ResourceType, net.minecraft.util.ResourceLocation> target = targetResource(params);
        if (target == null) return null;
        net.minecraft.client.resources.IResource baseResource = get(resourceManager(), target.second);
        BufferedImage baseTexture = baseResource == null ? null : loadImage(baseResource);
        if (baseTexture == null) return null;

        int frameWidth = baseTexture.getWidth();
        int frameHeight = baseTexture.getWidth() * aspectHeight / aspectWidth;
        int frames = baseTexture.getHeight() / frameHeight;
        int size = Math.max(frameWidth, frameHeight);

        BufferedImage resultTexture = new BufferedImage(size, size * frames, BufferedImage.TYPE_4BYTE_ABGR);
        java.awt.Graphics graphics = resultTexture.createGraphics();

        for (int frame = 0; frame < frames; frame++) {
            BufferedImage baseFrame = baseTexture.getSubimage(0, size * frame, frameWidth, frameHeight);
            BufferedImage resultFrame = new BufferedImage(size, size, BufferedImage.TYPE_4BYTE_ABGR);
            resultFrame.createGraphics().drawImage(baseFrame, (size - frameWidth) / 2, (size - frameHeight) / 2, null);
            graphics.drawImage(resultFrame, 0, size * frame, null);
        }

        return resultTexture;
    }
}
