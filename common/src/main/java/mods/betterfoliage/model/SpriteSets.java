package mods.betterfoliage.model;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.util.Resources;
import mods.betterfoliage.util.Sprites.Atlas;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import mods.betterfoliage.event.TextureStitchEvent;
import mods.betterfoliage.event.SubscribeEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.IntFunction;

public final class SpriteSets {

    private SpriteSets() {
    }

    public interface SpriteSet {
        int getNum();

        TextureAtlasSprite get(int idx);
    }

    public static final class FixedSpriteSet implements SpriteSet {
        private final List<TextureAtlasSprite> sprites;

        public FixedSpriteSet(List<TextureAtlasSprite> sprites) {
            this.sprites = sprites;
        }

        @Override
        public int getNum() {
            return sprites.size();
        }

        @Override
        public TextureAtlasSprite get(int idx) {
            return sprites.get(idx % getNum());
        }
    }

    public static final class SpriteDelegate {
        private final Atlas atlas;
        private final java.util.function.Supplier<Identifier> idFunc;
        private Identifier id;
        private TextureAtlasSprite value;

        public SpriteDelegate(Atlas atlas, java.util.function.Supplier<Identifier> idFunc) {
            this.atlas = atlas;
            this.idFunc = idFunc;
            BetterFoliageMod.bus.register(this);
        }

        @SubscribeEvent
        public void handlePreStitch(TextureStitchEvent.Pre event) {
            if (!event.isAtlas(atlas)) {
                return;
            }
            id = idFunc.get();
            value = null;
            event.addSprite(id);
        }

        @SubscribeEvent
        public void handlePostStitch(TextureStitchEvent.Post event) {
            if (event.isAtlas(atlas)) {
                value = null;
            }
        }

        public TextureAtlasSprite get() {
            if (value != null) {
                return value;
            }
            synchronized (this) {
                if (value != null) {
                    return value;
                }
                TextureAtlasSprite loaded = atlas.get(id);
                value = loaded;
                return loaded;
            }
        }
    }

    public static final class SpriteSetDelegate {
        private final Atlas atlas;
        private final Function<Identifier, Identifier> idRegister;
        private final IntFunction<Identifier> idFunc;
        private List<Identifier> idList = Collections.emptyList();
        private SpriteSet spriteSet;

        public SpriteSetDelegate(Atlas atlas, IntFunction<Identifier> idFunc) {
            this(atlas, Function.identity(), idFunc);
        }

        public SpriteSetDelegate(
                Atlas atlas,
                Function<Identifier, Identifier> idRegister,
                IntFunction<Identifier> idFunc
        ) {
            this.atlas = atlas;
            this.idRegister = idRegister;
            this.idFunc = idFunc;
            BetterFoliageMod.bus.register(this);
        }

        @SubscribeEvent
        public void handlePreStitch(TextureStitchEvent.Pre event) {
            if (!event.isAtlas(atlas)) {
                return;
            }
            spriteSet = null;
            List<Identifier> candidates = new ArrayList<>(16);
            for (int i = 0; i < 16; i++) {
                candidates.add(idFunc.apply(i));
            }
            List<Identifier> existing = new ArrayList<>();
            for (Identifier id : candidates) {
                if (Resources.getResourceManager().getResource(atlas.file(id)).isPresent()) {
                    existing.add(id);
                }
            }
            List<Identifier> nextIds = new ArrayList<>(existing.size());
            for (Identifier id : existing) {
                nextIds.add(idRegister.apply(id));
            }
            idList = nextIds;
            for (Identifier location : idList) {
                event.addSprite(location);
            }
        }

        @SubscribeEvent
        public void handlePostStitch(TextureStitchEvent.Post event) {
            if (event.isAtlas(atlas)) {
                spriteSet = null;
            }
        }

        public SpriteSet get() {
            if (spriteSet != null) {
                return spriteSet;
            }
            synchronized (this) {
                if (spriteSet != null) {
                    return spriteSet;
                }
                List<Identifier> ids = idList;
                if (ids.isEmpty()) {
                    ids = Collections.singletonList(MissingTextureAtlasSprite.getLocation());
                }
                List<TextureAtlasSprite> sprites = new ArrayList<>(ids.size());
                for (Identifier location : ids) {
                    sprites.add(atlas.get(location));
                }
                spriteSet = new FixedSpriteSet(sprites);
                return spriteSet;
            }
        }
    }
}