package mods.betterfoliage.resource;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mods.betterfoliage.BetterFoliage;
import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.event.TextureStitchEvent;
import mods.betterfoliage.mixin.SpriteSourcesAccessor;
import mods.betterfoliage.util.Sprites;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.apache.logging.log4j.Logger;

import java.io.ByteArrayInputStream;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Atlas sprite source adding the sprites Better Foliage needs, collected through {@link TextureStitchEvent.Pre}.
 * Referenced from the atlas definitions in assets/minecraft/atlases.
 */
public final class BetterFoliageSpriteSource implements SpriteSource {

    public static final MapCodec<BetterFoliageSpriteSource> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.fieldOf("atlas").forGetter(source -> source.atlas.name().toLowerCase())
    ).apply(instance, name -> new BetterFoliageSpriteSource(Sprites.Atlas.valueOf(name.toUpperCase()))));

    private static final Logger LOGGER = BetterFoliageMod.logger(BetterFoliageSpriteSource.class);

    private static SpriteSourceType type;

    private final Sprites.Atlas atlas;

    private BetterFoliageSpriteSource(Sprites.Atlas atlas) {
        this.atlas = atlas;
    }

    public static synchronized void register() {
        if (type == null) {
            type = new SpriteSourceType(CODEC);
            SpriteSourcesAccessor.getTypes().put(ResourceLocation.fromNamespaceAndPath(BetterFoliageMod.MOD_ID, "sprites"), type);
        }
    }

    @Override
    public void run(ResourceManager resourceManager, Output output) {
        Set<ResourceLocation> sprites = new LinkedHashSet<>();
        BetterFoliageMod.bus.post(new TextureStitchEvent.Pre(atlas, sprites));

        int added = 0;
        for (ResourceLocation sprite : sprites) {
            ResourceLocation file = atlas.file(sprite);
            byte[] generated = BetterFoliage.generatedPack.resources.get(file);
            if (generated != null) {
                output.add(sprite, new Resource(BetterFoliage.generatedPack, () -> new ByteArrayInputStream(generated)));
                added++;
                continue;
            }
            Optional<Resource> resource = resourceManager.getResource(file);
            if (resource.isPresent()) {
                output.add(sprite, resource.get());
                added++;
            } else {
                LOGGER.warn("Missing texture {} for sprite {}", file, sprite);
            }
        }
        LOGGER.info("Added {} sprites to the {} atlas", added, atlas.name().toLowerCase());
    }

    @Override
    public SpriteSourceType type() {
        return type;
    }
}
