package mods.betterfoliage.resource.generated;

import mods.betterfoliage.util.Sprites;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.resources.ResourceLocation;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Objects;

public final class CenteringTextureGenerator {

    private CenteringTextureGenerator() {}

    public static class CenteredSprite {
        public final ResourceLocation sprite;
        public final int aspectHeight;
        public final int aspectWidth;
        public final Sprites.Atlas atlas;

        public CenteredSprite(ResourceLocation sprite) {
            this(sprite, 1, 1, Sprites.Atlas.BLOCKS);
        }

        public CenteredSprite(ResourceLocation sprite, int aspectHeight, int aspectWidth) {
            this(sprite, aspectHeight, aspectWidth, Sprites.Atlas.BLOCKS);
        }

        public CenteredSprite(ResourceLocation sprite, int aspectHeight, int aspectWidth, Sprites.Atlas atlas) {
            this.sprite = sprite;
            this.aspectHeight = aspectHeight;
            this.aspectWidth = aspectWidth;
            this.atlas = atlas;
        }

        public ResourceLocation register(ResourceGeneration.GeneratedTexturePack pack) {
            return pack.register(atlas, this, this::draw);
        }

        public byte[] draw(ResourceManager resourceManager) {
            try {
                BufferedImage baseTexture = Sprites.loadSprite(resourceManager, atlas.file(sprite));

                int frameWidth = baseTexture.getWidth();
                int frameHeight = baseTexture.getWidth() * aspectHeight / aspectWidth;
                int frames = baseTexture.getHeight() / frameHeight;
                int size = Math.max(frameWidth, frameHeight);

                BufferedImage resultTexture = new BufferedImage(size, size * frames, BufferedImage.TYPE_4BYTE_ABGR);
                Graphics2D graphics = resultTexture.createGraphics();

                for (int frame = 0; frame < frames; frame++) {
                    BufferedImage baseFrame = baseTexture.getSubimage(0, size * frame, frameWidth, frameHeight);
                    BufferedImage resultFrame = new BufferedImage(size, size, BufferedImage.TYPE_4BYTE_ABGR);

                    Graphics2D frameGraphics = resultFrame.createGraphics();
                    frameGraphics.drawImage(baseFrame, (size - frameWidth) / 2, (size - frameHeight) / 2, null);
                    frameGraphics.dispose();

                    graphics.drawImage(resultFrame, 0, size * frame, null);
                }
                graphics.dispose();

                return Sprites.bytes(resultTexture);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        public CenteredSprite copy(ResourceLocation sprite, int aspectHeight, int aspectWidth, Sprites.Atlas atlas) {
            return new CenteredSprite(sprite, aspectHeight, aspectWidth, atlas);
        }

        public CenteredSprite copy() {
            return copy(sprite, aspectHeight, aspectWidth, atlas);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof CenteredSprite)) return false;
            CenteredSprite that = (CenteredSprite) o;
            return aspectHeight == that.aspectHeight
                    && aspectWidth == that.aspectWidth
                    && Objects.equals(sprite, that.sprite)
                    && atlas == that.atlas;
        }

        @Override
        public int hashCode() {
            return Objects.hash(sprite, aspectHeight, aspectWidth, atlas);
        }

        @Override
        public String toString() {
            return "CenteredSprite(sprite=" + sprite + ", aspectHeight=" + aspectHeight + ", aspectWidth=" + aspectWidth
                    + ", atlas=" + atlas + ")";
        }
    }
}