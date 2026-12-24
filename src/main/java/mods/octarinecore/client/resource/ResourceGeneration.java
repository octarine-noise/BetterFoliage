package mods.octarinecore.client.resource;

import cpw.mods.fml.client.FMLClientHandler;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.data.IMetadataSerializer;
import net.minecraft.client.resources.data.PackMetadataSection;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ResourceLocation;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static mods.octarinecore.metaprog.Reflection.reflectField;

public final class ResourceGeneration {
    private ResourceGeneration() {}

    public static class GeneratorPack implements IResourcePack {
        public final String name;
        public final GeneratorBase[] generators;

        @SuppressWarnings("unchecked")
        public GeneratorPack(String name, GeneratorBase... generators) {
            this.name = name;
            this.generators = generators;
            ((List<IResourcePack>) reflectField(FMLClientHandler.instance(), "resourcePackList")).add(this);
        }

        @Override
        public String getPackName() {
            return name;
        }

        @Override
        public BufferedImage getPackImage() {
            return null;
        }

        @Override
        public Set<String> getResourceDomains() {
            Set<String> domains = new HashSet<String>();
            for (GeneratorBase generator : generators) domains.add(generator.domain);
            return domains;
        }

        @Override
        public PackMetadataSection getPackMetadata(IMetadataSerializer serializer, String type) {
            return "pack".equals(type) ? new PackMetadataSection(new ChatComponentText("Generated resources"), 1) : null;
        }

        @Override
        public boolean resourceExists(ResourceLocation location) {
            if (location == null) return false;
            for (GeneratorBase generator : generators) {
                if (generator.domain.equals(location.getResourceDomain()) && generator.resourceExists(location)) return true;
            }
            return false;
        }

        @Override
        public InputStream getInputStream(ResourceLocation location) {
            if (location == null) return null;
            for (GeneratorBase generator : generators) {
                if (generator.domain.equals(location.getResourceDomain()) && generator.resourceExists(location)) {
                    InputStream stream = generator.getInputStream(location);
                    if (stream != null) return stream;
                }
            }
            return null;
        }
    }

    public static abstract class GeneratorBase {
        public final String domain;

        public GeneratorBase(String domain) {
            this.domain = domain;
        }

        public abstract boolean resourceExists(ResourceLocation location);

        public abstract InputStream getInputStream(ResourceLocation location);
    }

    public static class ParameterList {
        public final Map<String, String> params;
        public final String value;

        public ParameterList(Map<String, String> params, String value) {
            this.params = params;
            this.value = value;
        }

        @Override
        public String toString() {
            List<Map.Entry<String, String>> entries = new ArrayList<Map.Entry<String, String>>(params.entrySet());
            entries.sort((a, b) -> a.getKey().compareTo(b.getKey()));
            StringBuilder result = new StringBuilder();
            for (Map.Entry<String, String> entry : entries) {
                result.append("|").append(entry.getKey()).append("=").append(entry.getValue());
            }
            if (value != null) result.append("|").append(value);
            return result.toString();
        }

        public String get(String key) {
            return params.get(key);
        }

        public boolean contains(String key) {
            return params.containsKey(key);
        }

        public ParameterList plus(mods.octarinecore.Utils.Pair<String, String> pair) {
            Map<String, String> next = new HashMap<String, String>(params);
            next.put(pair.first, pair.second);
            return new ParameterList(next, this.value);
        }

        public static ParameterList fromString(String input) {
            Map<String, String> params = new HashMap<String, String>();
            String value = null;
            int pipe = input.indexOf('|');
            String sliced = pipe >= 0 ? input.substring(pipe) : "";
            String[] slices = sliced.split("\\|");
            for (String slice : slices) {
                if (slice.contains("=")) {
                    String[] keyValue = slice.split("=");
                    if (keyValue.length == 2) params.put(keyValue[0], keyValue[1]);
                } else if (!slice.isEmpty()) {
                    value = slice;
                }
            }
            return new ParameterList(params, value);
        }
    }

    public static abstract class ParameterBasedGenerator extends GeneratorBase {
        public ParameterBasedGenerator(String domain) {
            super(domain);
        }

        public abstract boolean resourceExists(ParameterList params);

        public abstract InputStream getInputStream(ParameterList params);

        @Override
        public boolean resourceExists(ResourceLocation location) {
            return resourceExists(ParameterList.fromString(location == null ? "" : location.getResourcePath()));
        }

        @Override
        public InputStream getInputStream(ResourceLocation location) {
            return getInputStream(ParameterList.fromString(location == null ? "" : location.getResourcePath()));
        }
    }
}
