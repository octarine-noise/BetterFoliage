package mods.betterfoliage.client.texture;

import mods.octarinecore.Utils;
import mods.octarinecore.client.resource.ResourceGeneration.ParameterList;
import mods.octarinecore.client.resource.TextureGenerator;
import mods.octarinecore.client.resource.TextureGenerator.ResourceType;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static mods.betterfoliage.client.texture.Utils.blendRGB;
import static mods.octarinecore.client.resource.Utils.get;
import static mods.octarinecore.client.resource.Utils.loadImage;
import static mods.octarinecore.client.resource.Utils.resourceManager;
import static mods.octarinecore.client.resource.Utils.set;

/**
 * Generate Short Grass textures from [Blocks.tallgrass] block textures.
 * The bottom 3/8 of the base texture is chopped off.
 */
public class GrassGenerator extends TextureGenerator {

    public GrassGenerator(String domain) {
        super(domain);
    }

    @Override
    public BufferedImage generate(ParameterList params) {
        Utils.Pair<ResourceType, ResourceLocation> target = targetResource(params);
        String snowedParam = params.get("snowed");
        boolean isSnowed = snowedParam != null && Boolean.parseBoolean(snowedParam);

        IResource baseResource = get(resourceManager(), target.second);
        BufferedImage baseTexture = baseResource == null ? null : loadImage(baseResource);
        if (baseTexture == null) return null;

        BufferedImage result = new BufferedImage(baseTexture.getWidth(), baseTexture.getHeight(), BufferedImage.TYPE_4BYTE_ABGR);
        Graphics2D graphics = result.createGraphics();

        int size = baseTexture.getWidth();
        int frames = baseTexture.getHeight() / size;

        for (int frame = 0; frame <= frames - 1; frame++) {
            BufferedImage baseFrame = baseTexture.getSubimage(0, size * frame, size, size);
            BufferedImage grassFrame = new BufferedImage(size, size, BufferedImage.TYPE_4BYTE_ABGR);

            Graphics2D grassGraphics = grassFrame.createGraphics();
            grassGraphics.drawImage(baseFrame, 0, 3 * size / 8, null);

            graphics.drawImage(grassFrame, 0, size * frame, null);
        }

        if (isSnowed && target.first == ResourceType.COLOR) {
            for (int x = 0; x <= result.getWidth() - 1; x++) {
                for (int y = 0; y <= result.getHeight() - 1; y++) {
                    set(result, x, y, blendRGB(get(result, x, y), 16777215, 2, 3));
                }
            }
        }

        return result;
    }
}
