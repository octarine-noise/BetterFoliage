package mods.betterfoliage.client.texture;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

import static mods.octarinecore.Utils.stripStart;
import static mods.octarinecore.client.resource.Utils.get;
import static mods.octarinecore.client.resource.Utils.getLines;
import static mods.octarinecore.client.resource.Utils.resourceManager;

public class TextureMatcher {

    public static class Mapping {
        public final String domain;
        public final String path;
        public final String type;

        public Mapping(String domain, String path, String type) {
            this.domain = domain;
            this.path = path;
            this.type = type;
        }

        public boolean matches(TextureAtlasSprite icon) {
            ResourceLocation iconLocation = new ResourceLocation(icon.getIconName());
            return (domain == null || domain.equals(iconLocation.getResourceDomain())) &&
                stripStart(iconLocation.getResourcePath(), "blocks/").toLowerCase().contains(path.toLowerCase());
        }
    }

    public final List<Mapping> mappings = new ArrayList<Mapping>();

    public String getType(TextureAtlasSprite icon) {
        for (Mapping mapping : mappings) {
            if (mapping.matches(icon)) return mapping.type;
        }
        return null;
    }

    public void loadMappings(ResourceLocation mappingLocation) {
        mappings.clear();
        IResource resource = get(resourceManager(), mappingLocation);
        if (resource == null) return;
        List<String> lines = getLines(resource);
        if (lines == null) return;
        for (String line : lines) {
            if (line.startsWith("//") || line.isEmpty()) continue;
            String[] line2 = line.trim().split("=");
            if (line2.length == 2) {
                String[] mapping = line2[0].trim().split(":");
                if (mapping.length == 1) mappings.add(new Mapping(null, mapping[0].trim(), line2[1].trim()));
                else if (mapping.length == 2) mappings.add(new Mapping(mapping[0].trim(), mapping[1].trim(), line2[1].trim()));
            }
        }
    }
}
