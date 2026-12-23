package mods.betterfoliage.render.particle;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.model.Quads.Color;
import mods.betterfoliage.model.SpriteSets.FixedSpriteSet;
import mods.betterfoliage.model.SpriteSets.SpriteSet;
import mods.betterfoliage.resource.VeryEarlyReloadListener;
import mods.betterfoliage.util.Misc;
import mods.betterfoliage.util.Resources;
import mods.betterfoliage.util.Sprites;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.resources.ResourceLocation;
import mods.betterfoliage.event.TextureStitchEvent;
import mods.betterfoliage.event.SubscribeEvent;
import org.apache.logging.log4j.Level;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class LeafParticleRegistry extends Misc.HasLogger implements VeryEarlyReloadListener {

    public static final LeafParticleRegistry INSTANCE = new LeafParticleRegistry();

    public final Set<String> allTypes = new HashSet<String>();
    public final Map<String, SpriteSet> particles = new HashMap<String, SpriteSet>();

    private LeafParticleRegistry() {}

    public SpriteSet get(String type) {
        SpriteSet set = particles.get(type);
        if (set == null) {
            set = particles.get("default");
        }
        return set;
    }

    @Override
    public void onReloadStarted(ResourceManager resourceManager) {
        allTypes.clear();
        java.util.Collection<ResourceLocation> resources = resourceManager.listResources(
                "textures/particle",
                new java.util.function.Predicate<String>() {
                    @Override
                    public boolean test(String path) {
                        return path.startsWith("falling_leaf_");
                    }
                });
        for (ResourceLocation location : resources) {
            if (!BetterFoliageMod.MOD_ID.equals(location.getNamespace())) {
                continue;
            }
            String stripped = Misc.stripEnd(
                    Misc.stripStart(location.getPath(), "textures/particle/falling_leaf_"),
                    ".png");
            int underscore = stripped.indexOf('_');
            String leafType = underscore < 0 ? "" : stripped.substring(0, underscore);
            if (!leafType.isEmpty()) {
                allTypes.add(leafType);
            }
        }
    }

    @SubscribeEvent
    public void handlePreStitch(TextureStitchEvent.Pre event) {
        if (event.getMap().location().equals(Sprites.Atlas.PARTICLES.resourceId)) {
            for (String leafType : allTypes) {
                List<ResourceLocation> locations = new ArrayList<ResourceLocation>();
                for (int idx = 0; idx < 16; idx++) {
                    ResourceLocation loc = new ResourceLocation(
                            BetterFoliageMod.MOD_ID, "particle/falling_leaf_" + leafType + "_" + idx);
                    if (Resources.getResourceManager().hasResource(Sprites.Atlas.PARTICLES.file(loc))) {
                        locations.add(loc);
                    }
                }
                detailLogger.log(Level.INFO,
                        "Registering sprites for leaf particle type [" + leafType + "], " + locations.size() + " sprites found");
                for (ResourceLocation loc : locations) {
                    event.addSprite(loc);
                }
            }
        }
    }

    @SubscribeEvent
    public void handlePostStitch(TextureStitchEvent.Post event) {
        if (event.getMap().location().equals(Sprites.Atlas.PARTICLES.resourceId)) {
            for (String leafType : allTypes) {
                List<net.minecraft.client.renderer.texture.TextureAtlasSprite> sprites =
                        new ArrayList<net.minecraft.client.renderer.texture.TextureAtlasSprite>();
                for (int idx = 0; idx < 16; idx++) {
                    ResourceLocation loc = new ResourceLocation(
                            BetterFoliageMod.MOD_ID, "particle/falling_leaf_" + leafType + "_" + idx);
                    net.minecraft.client.renderer.texture.TextureAtlasSprite sprite = event.getMap().getSprite(loc);
                    if (!(sprite instanceof MissingTextureAtlasSprite)) {
                        sprites.add(sprite);
                    }
                }
                detailLogger.log(Level.INFO,
                        "Leaf particle type [" + leafType + "], " + sprites.size() + " sprites in atlas");
                particles.put(leafType, new FixedSpriteSet(sprites));
            }
        }
    }

    public interface LeafBlockModel {
        LeafParticleKey getKey();
    }

    public interface LeafParticleKey {
        String getLeafType();
        int getTintIndex();
        Color getAvgColor();
    }

    public static class TextureMatcher {

        public static class Mapping {
            public final String domain;
            public final String path;
            public final String type;

            public Mapping(String domain, String path, String type) {
                this.domain = domain;
                this.path = path;
                this.type = type;
            }

            public boolean matches(ResourceLocation iconLocation) {
                return (domain == null || domain.equals(iconLocation.getNamespace()))
                        && Misc.stripStart(iconLocation.getPath(), "blocks/")
                        .toLowerCase()
                        .contains(path.toLowerCase());
            }

            public Mapping copy(String domain, String path, String type) {
                return new Mapping(domain, path, type);
            }

            public Mapping copy() {
                return copy(domain, path, type);
            }

            @Override
            public boolean equals(Object o) {
                if (this == o) return true;
                if (!(o instanceof Mapping)) return false;
                Mapping mapping = (Mapping) o;
                return java.util.Objects.equals(domain, mapping.domain)
                        && java.util.Objects.equals(path, mapping.path)
                        && java.util.Objects.equals(type, mapping.type);
            }

            @Override
            public int hashCode() {
                return java.util.Objects.hash(domain, path, type);
            }

            @Override
            public String toString() {
                return "Mapping(domain=" + domain + ", path=" + path + ", type=" + type + ")";
            }
        }

        public final List<Mapping> mappings = new ArrayList<Mapping>();

        public String getType(ResourceLocation resource) {
            for (Mapping mapping : mappings) {
                if (mapping.matches(resource)) {
                    return mapping.type;
                }
            }
            return null;
        }

        public void loadMappings(ResourceLocation mappingLocation) {
            mappings.clear();
            Resource resource = Resources.get(Resources.getResourceManager(), mappingLocation);
            if (resource == null) {
                return;
            }
            try {
                List<String> lines = Resources.getLines(resource);
                for (String line : lines) {
                    if (line.startsWith("//") || line.isEmpty()) {
                        continue;
                    }
                    String[] line2 = line.trim().split("=", -1);
                    if (line2.length == 2) {
                        String[] mapping = line2[0].trim().split(":", -1);
                        if (mapping.length == 1) {
                            mappings.add(new Mapping(null, mapping[0].trim(), line2[1].trim()));
                        } else if (mapping.length == 2) {
                            mappings.add(new Mapping(mapping[0].trim(), mapping[1].trim(), line2[1].trim()));
                        }
                    }
                }
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }
}