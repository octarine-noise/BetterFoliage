package mods.octarinecore.client.resource;

import java.awt.Graphics;
import java.awt.image.BufferedImage;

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
        net.minecraft.client.resources.IResource resource = Utils.get(Utils.resourceManager(), target.second);
        BufferedImage baseTexture = resource == null ? null : Utils.loadImage(resource);
        if (baseTexture == null) return null;

        int frameWidth = baseTexture.getWidth();
        int frameHeight = aspectWidth == 0 ? baseTexture.getHeight() : baseTexture.getWidth() * aspectHeight / aspectWidth;
        if (frameHeight <= 0) frameHeight = baseTexture.getHeight();
        int frames = frameHeight <= 0 ? 0 : baseTexture.getHeight() / frameHeight;
        if (frames <= 0) {
            frames = 1;
            frameHeight = baseTexture.getHeight();
        }
        int size = Math.max(frameWidth, frameHeight);
        if (size <= 0) return baseTexture;

        BufferedImage resultTexture = new BufferedImage(size, size * frames, BufferedImage.TYPE_4BYTE_ABGR);
        Graphics graphics = resultTexture.createGraphics();

        for (int frame = 0; frame < frames; frame++) {
            int y = Math.min(frame * frameHeight, Math.max(0, baseTexture.getHeight() - frameHeight));
            int h = Math.min(frameHeight, baseTexture.getHeight() - y);
            int w = Math.min(frameWidth, baseTexture.getWidth());
            if (w <= 0 || h <= 0) continue;
            BufferedImage baseFrame = baseTexture.getSubimage(0, y, w, h);
            BufferedImage resultFrame = new BufferedImage(size, size, BufferedImage.TYPE_4BYTE_ABGR);
            resultFrame.createGraphics().drawImage(baseFrame, (size - w) / 2, (size - h) / 2, null);
            graphics.drawImage(resultFrame, 0, size * frame, null);
        }

        return resultTexture;
    }
}
