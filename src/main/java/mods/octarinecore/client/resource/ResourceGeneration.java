package mods.octarinecore.client.resource;

import mods.octarinecore.metaprog.Reflection;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.MetadataSerializer;
import net.minecraft.client.resources.data.PackMetadataSection;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.client.FMLClientHandler;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class ResourceGeneration {

    private ResourceGeneration() {}

    public static class GeneratorPack implements IResourcePack {
        public final String name;
        public final GeneratorBase[] generators;

        public GeneratorPack(String name, GeneratorBase... generators) {
            this.name = name;
            this.generators = generators;
        }

        public void inject() {
            List<IResourcePack> list = Reflection.reflectField(FMLClientHandler.instance(), "resourcePackList");
            if (list != null) list.add(this);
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
        @SuppressWarnings("unchecked")
        public <T extends IMetadataSection> T getPackMetadata(MetadataSerializer serializer, String sectionName) {
            if ("pack".equals(sectionName)) {
                return (T) new PackMetadataSection(new TextComponentString("Generated resources"), 1);
            }
            return null;
        }

        @Override
        public boolean resourceExists(ResourceLocation location) {
            if (location == null) return false;
            for (GeneratorBase generator : generators) {
                if (generator.domain.equals(location.getNamespace()) && generator.resourceExists(location)) return true;
            }
            return false;
        }

        @Override
        public InputStream getInputStream(ResourceLocation location) {
            if (location == null) return null;
            for (GeneratorBase generator : generators) {
                if (generator.domain.equals(location.getNamespace()) && generator.resourceExists(location)) {
                    InputStream stream = generator.getInputStream(location);
                    if (stream != null) return stream;
                }
            }
            throw new RuntimeException("No generated resource for " + location);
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
            StringBuilder result = new StringBuilder();
            TreeMap<String, String> sorted = new TreeMap<String, String>(params);
            for (Map.Entry<String, String> entry : sorted.entrySet()) {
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
            return new ParameterList(next, value);
        }

        public static ParameterList fromString(String input) {
            Map<String, String> params = new HashMap<String, String>();
            String value = null;
            int pipe = input.indexOf('|');
            String sliced = pipe < 0 ? "" : input.substring(pipe);
            String[] slices = sliced.split("\\|");
            for (String slice : slices) {
                if (slice.contains("=")) {
                    String[] keyValue = slice.split("=");
                    if (keyValue.length == 2) params.put(keyValue[0], keyValue[1]);
                } else {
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
            return resourceExists(ParameterList.fromString(location == null ? "" : location.getPath()));
        }

        @Override
        public InputStream getInputStream(ResourceLocation location) {
            return getInputStream(ParameterList.fromString(location == null ? "" : location.getPath()));
        }
    }
}
