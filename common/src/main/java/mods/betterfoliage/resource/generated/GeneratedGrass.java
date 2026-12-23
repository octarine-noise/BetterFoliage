package mods.betterfoliage.resource.generated;

import mods.betterfoliage.util.Sprites;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.resources.ResourceLocation;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Objects;

public class GeneratedGrass {
    public final ResourceLocation baseSprite;
    public final boolean isSnowed;
    public final Sprites.Atlas atlas;

    public GeneratedGrass(String sprite, boolean isSnowed) {
        this(ResourceLocation.parse(sprite), isSnowed);
    }

    public GeneratedGrass(ResourceLocation baseSprite, boolean isSnowed) {
        this(baseSprite, isSnowed, Sprites.Atlas.BLOCKS);
    }

    public GeneratedGrass(ResourceLocation baseSprite, boolean isSnowed, Sprites.Atlas atlas) {
        this.baseSprite = baseSprite;
        this.isSnowed = isSnowed;
        this.atlas = atlas;
    }

    public ResourceLocation register(ResourceGeneration.GeneratedTexturePack pack) {
        return pack.register(atlas, this, this::draw);
    }

    public byte[] draw(ResourceManager resourceManager) {
        try {
            BufferedImage baseTexture = Sprites.loadSprite(resourceManager, atlas.file(baseSprite));

            BufferedImage result = new BufferedImage(baseTexture.getWidth(), baseTexture.getHeight(), BufferedImage.TYPE_4BYTE_ABGR);
            Graphics2D graphics = result.createGraphics();

            int size = baseTexture.getWidth();
            int frames = baseTexture.getHeight() / size;

            for (int frame = 0; frame < frames; frame++) {
                BufferedImage baseFrame = baseTexture.getSubimage(0, size * frame, size, size);
                BufferedImage grassFrame = new BufferedImage(size, size, BufferedImage.TYPE_4BYTE_ABGR);

                Graphics2D grassGraphics = grassFrame.createGraphics();
                grassGraphics.drawImage(baseFrame, 0, 3 * size / 8, null);
                grassGraphics.dispose();

                graphics.drawImage(grassFrame, 0, size * frame, null);
            }
            graphics.dispose();

            if (isSnowed) {
                for (int x = 0; x < result.getWidth(); x++) {
                    for (int y = 0; y < result.getHeight(); y++) {
                        Sprites.setPixel(result, x, y, Sprites.blendRGB(Sprites.getPixel(result, x, y), 16777215, 2, 3));
                    }
                }
            }
            return Sprites.bytes(result);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public GeneratedGrass copy(ResourceLocation baseSprite, boolean isSnowed, Sprites.Atlas atlas) {
        return new GeneratedGrass(baseSprite, isSnowed, atlas);
    }

    public GeneratedGrass copy() {
        return copy(baseSprite, isSnowed, atlas);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof GeneratedGrass)) return false;
        GeneratedGrass that = (GeneratedGrass) o;
        return isSnowed == that.isSnowed
                && Objects.equals(baseSprite, that.baseSprite)
                && atlas == that.atlas;
    }

    @Override
    public int hashCode() {
        return Objects.hash(baseSprite, isSnowed, atlas);
    }

    @Override
    public String toString() {
        return "GeneratedGrass(baseSprite=" + baseSprite + ", isSnowed=" + isSnowed + ", atlas=" + atlas + ")";
    }
}