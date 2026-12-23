package mods.betterfoliage.resource.generated;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.util.Resources;
import mods.betterfoliage.util.Sprites;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.resources.ResourceLocation;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public class GeneratedLeafSprite {
    public final ResourceLocation baseSprite;
    public final String leafType;
    public final Sprites.Atlas atlas;

    public GeneratedLeafSprite(ResourceLocation baseSprite, String leafType) {
        this(baseSprite, leafType, Sprites.Atlas.BLOCKS);
    }

    public GeneratedLeafSprite(ResourceLocation baseSprite, String leafType, Sprites.Atlas atlas) {
        this.baseSprite = baseSprite;
        this.leafType = leafType;
        this.atlas = atlas;
    }

    public ResourceLocation register(ResourceGeneration.GeneratedTexturePack pack) {
        return pack.register(atlas, this, this::draw);
    }

    public byte[] draw(ResourceManager resourceManager) {
        try {
            BufferedImage baseTexture = Sprites.loadSprite(resourceManager, atlas.file(baseSprite));

            int size = baseTexture.getWidth();
            int frames = baseTexture.getHeight() / size;

            Resource maskResource = getLeafMask(leafType, size * 2);
            if (maskResource == null) {
                maskResource = getLeafMask("default", size * 2);
            }
            BufferedImage maskTexture = maskResource != null ? Sprites.loadImage(maskResource) : null;

            BufferedImage leafTexture = new BufferedImage(size * 2, size * 2 * frames, BufferedImage.TYPE_4BYTE_ABGR);
            Graphics2D graphics = leafTexture.createGraphics();

            for (int frame = 0; frame < frames; frame++) {
                BufferedImage baseFrame = baseTexture.getSubimage(0, size * frame, size, size);
                BufferedImage leafFrame = new BufferedImage(size * 2, size * 2, BufferedImage.TYPE_4BYTE_ABGR);

                Graphics2D leafGraphics = leafFrame.createGraphics();
                leafGraphics.drawImage(baseFrame, 0, 0, null);
                leafGraphics.drawImage(baseFrame, 0, size, null);
                leafGraphics.drawImage(baseFrame, size, 0, null);
                leafGraphics.drawImage(baseFrame, size, size, null);
                leafGraphics.dispose();

                if (maskTexture != null) {
                    int maskWidth = maskTexture.getWidth();
                    for (int x = 0; x < size * 2; x++) {
                        for (int y = 0; y < size * 2; y++) {
                            int sx = x * maskWidth / (size * 2);
                            int sy = y * maskWidth / (size * 2);
                            long basePixel = Sprites.getPixel(leafFrame, x, y) & 0xFFFFFFFFL;
                            long maskPixel = Sprites.getPixel(maskTexture, sx, sy) & 0xFF000000L | 0xFFFFFFL;
                            Sprites.setPixel(leafFrame, x, y, (int) (basePixel & maskPixel));
                        }
                    }
                }

                graphics.drawImage(leafFrame, 0, size * frame * 2, null);
            }
            graphics.dispose();

            return Sprites.bytes(leafTexture);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public Resource getLeafMask(String type, int maxSize) {
        return getMultisizeTexture(maxSize, size ->
                Sprites.Atlas.BLOCKS.file(ResourceLocation.fromNamespaceAndPath(BetterFoliageMod.MOD_ID,
                        "blocks/leafmask_" + size + "_" + type)));
    }

    public Resource getMultisizeTexture(int maxSize, Function<Integer, ResourceLocation> maskPath) {
        int size = maxSize;
        List<Integer> sizes = new ArrayList<>();
        while (size > 2) {
            sizes.add(size);
            size /= 2;
        }
        for (int s : sizes) {
            Resource resource = Resources.get(Resources.getResourceManager(), maskPath.apply(s));
            if (resource != null) {
                return resource;
            }
        }
        return null;
    }

    public GeneratedLeafSprite copy(ResourceLocation baseSprite, String leafType, Sprites.Atlas atlas) {
        return new GeneratedLeafSprite(baseSprite, leafType, atlas);
    }

    public GeneratedLeafSprite copy() {
        return copy(baseSprite, leafType, atlas);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof GeneratedLeafSprite)) return false;
        GeneratedLeafSprite that = (GeneratedLeafSprite) o;
        return Objects.equals(baseSprite, that.baseSprite)
                && Objects.equals(leafType, that.leafType)
                && atlas == that.atlas;
    }

    @Override
    public int hashCode() {
        return Objects.hash(baseSprite, leafType, atlas);
    }

    @Override
    public String toString() {
        return "GeneratedLeafSprite(baseSprite=" + baseSprite + ", leafType=" + leafType + ", atlas=" + atlas + ")";
    }
}