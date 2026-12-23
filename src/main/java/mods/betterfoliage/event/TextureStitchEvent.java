package mods.betterfoliage.event;

import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

import java.util.Set;

public abstract class TextureStitchEvent {

    private final TextureAtlas map;

    protected TextureStitchEvent(TextureAtlas map) {
        this.map = map;
    }

    public TextureAtlas getMap() {
        return map;
    }

    /** Posted before the sprites of an atlas are loaded; sprites added here are stitched into the atlas. */
    public static class Pre extends TextureStitchEvent {
        private final Set<ResourceLocation> sprites;

        public Pre(TextureAtlas map, Set<ResourceLocation> sprites) {
            super(map);
            this.sprites = sprites;
        }

        public boolean addSprite(ResourceLocation sprite) {
            return sprites.add(sprite);
        }
    }

    /** Posted after an atlas has been uploaded and its sprites can be looked up. */
    public static class Post extends TextureStitchEvent {
        public Post(TextureAtlas map) {
            super(map);
        }
    }
}
