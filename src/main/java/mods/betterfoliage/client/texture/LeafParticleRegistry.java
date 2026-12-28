package mods.betterfoliage.client.texture;

import mods.betterfoliage.BetterFoliageMod;
import mods.octarinecore.Utils;
import mods.octarinecore.client.resource.ModelProcessor;
import mods.octarinecore.client.resource.ResourceHandler;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class LeafParticleRegistry {

    public static final LeafParticleRegistry INSTANCE = new LeafParticleRegistry();

    public final TextureMatcher typeMappings = new TextureMatcher();
    public final Map<String, ResourceHandler.IconSet> particles = new HashMap<String, ResourceHandler.IconSet>();

    private LeafParticleRegistry() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    public ResourceHandler.IconSet get(String type) {
        ResourceHandler.IconSet set = particles.get(type);
        return set != null ? set : particles.get("default");
    }

    public static String inferType(String textureName) {
        if (textureName == null) return "default";
        String path = textureName.toLowerCase();
        if (path.contains("spruce") || path.contains("fir") || path.contains("pine") || path.contains("conifer")) return "spruce";
        if (path.contains("jungle")) return "jungle";
        return "default";
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void handleLoadModelData(ModelProcessor.LoadModelDataEvent event) {
        particles.clear();
        typeMappings.loadMappings(new ResourceLocation(BetterFoliageMod.DOMAIN, "leaf_texture_mappings.cfg"));
    }

    @SubscribeEvent
    public void handlePreStitch(TextureStitchEvent.Pre event) {
        Set<String> allTypes = new LinkedHashSet<String>();
        for (TextureMatcher.Mapping mapping : typeMappings.mappings) allTypes.add(mapping.type);
        allTypes.add("default");
        for (String leafType : allTypes) {
            ResourceHandler.IconSet particleSet = new ResourceHandler.IconSet("betterfoliage", "blocks/falling_leaf_" + leafType + "_%d");
            particleSet.onPreStitch(event.getMap());
            if ("default".equals(leafType) || particleSet.num > 0) particles.put(leafType, particleSet);
        }
    }

    @SubscribeEvent
    public void handlePostStitch(TextureStitchEvent.Post event) {
        for (ResourceHandler.IconSet particleSet : particles.values()) particleSet.onPostStitch(event.getMap());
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
                    && Utils.stripStart(iconLocation.getPath(), "blocks/").toLowerCase().contains(path.toLowerCase());
            }
        }

        public final List<Mapping> mappings = new ArrayList<Mapping>();

        public String getType(ResourceLocation resource) {
            for (Mapping mapping : mappings) {
                if (mapping.matches(resource)) return mapping.type;
            }
            return null;
        }

        public String getType(String iconName) {
            return getType(new ResourceLocation(iconName));
        }

        public void loadMappings(ResourceLocation mappingLocation) {
            mappings.clear();
            net.minecraft.client.resources.IResource resource =
                mods.octarinecore.client.resource.Utils.get(mods.octarinecore.client.resource.Utils.resourceManager(), mappingLocation);
            if (resource == null) return;
            for (String line : mods.octarinecore.client.resource.Utils.getLines(resource)) {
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
}
