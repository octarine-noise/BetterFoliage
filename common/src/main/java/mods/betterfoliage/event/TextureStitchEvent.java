package mods.betterfoliage.event;

import mods.betterfoliage.util.Sprites;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;

import java.util.Set;

public abstract class TextureStitchEvent {

    private TextureStitchEvent() {
    }

    public abstract boolean isAtlas(Sprites.Atlas atlas);

    /**
     * Posted from the atlas sprite source while the sprites of an atlas are listed; sprites added here are
     * stitched into the atlas. Runs on a worker thread.
     */
    public static class Pre extends TextureStitchEvent {
        private final Sprites.Atlas atlas;
        private final Set<Identifier> sprites;

        public Pre(Sprites.Atlas atlas, Set<Identifier> sprites) {
            this.atlas = atlas;
            this.sprites = sprites;
        }

        public Sprites.Atlas getAtlas() {
            return atlas;
        }

        @Override
        public boolean isAtlas(Sprites.Atlas atlas) {
            return this.atlas == atlas;
        }

        public boolean addSprite(Identifier sprite) {
            return sprites.add(sprite);
        }
    }

    /** Posted after an atlas has been uploaded and its sprites can be looked up. */
    public static class Post extends TextureStitchEvent {
        private final TextureAtlas map;

        public Post(TextureAtlas map) {
            this.map = map;
        }

        public TextureAtlas getMap() {
            return map;
        }

        @Override
        public boolean isAtlas(Sprites.Atlas atlas) {
            return map.location().equals(atlas.resourceId);
        }
    }
}
