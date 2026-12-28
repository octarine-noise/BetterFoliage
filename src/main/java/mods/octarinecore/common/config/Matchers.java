package mods.octarinecore.common.config;

import mods.octarinecore.metaprog.Reflection;
import net.minecraft.block.Block;
import net.minecraft.util.ResourceLocation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public final class Matchers {

    private Matchers() {}

    public interface IBlockMatcher {
        boolean matchesClass(Block block);
        Class<?> matchingClass(Block block);
    }

    public static class SimpleBlockMatcher implements IBlockMatcher {
        public final Class<?>[] classes;
        private final ConcurrentHashMap<Block, Class<?>> matchCache = new ConcurrentHashMap<Block, Class<?>>();
        private static final Class<?> NO_MATCH = SimpleBlockMatcher.class;

        public SimpleBlockMatcher(Class<?>... classes) {
            this.classes = classes;
        }

        @Override
        public boolean matchesClass(Block block) {
            return matchingClass(block) != null;
        }

        @Override
        public Class<?> matchingClass(Block block) {
            if (block == null) return null;
            Class<?> cached = matchCache.get(block);
            if (cached != null) return cached == NO_MATCH ? null : cached;
            Class<?> matched = computeMatch(block);
            matchCache.put(block, matched == null ? NO_MATCH : matched);
            return matched;
        }

        private Class<?> computeMatch(Block block) {
            Class<?> blockClass = block.getClass();
            for (Class<?> clazz : classes) {
                if (clazz.isAssignableFrom(blockClass)) return clazz;
            }
            return null;
        }
    }

    public static class ConfigurableBlockMatcher extends BlackWhiteListConfigOption<Class<?>> implements IBlockMatcher {
        private final ConcurrentHashMap<Block, Class<?>> matchCache = new ConcurrentHashMap<Block, Class<?>>();
        private static final Class<?> NO_MATCH = ConfigurableBlockMatcher.class;

        public ConfigurableBlockMatcher(String domain, String path) {
            super(domain, path);
        }

        @Override
        public Class<?> convertValue(String line) {
            return Reflection.getJavaClass(line);
        }

        @Override
        public void read() {
            super.read();
            matchCache.clear();
        }

        @Override
        public boolean matchesClass(Block block) {
            return matchingClass(block) != null;
        }

        @Override
        public Class<?> matchingClass(Block block) {
            if (block == null) return null;
            Class<?> cached = matchCache.get(block);
            if (cached != null) return cached == NO_MATCH ? null : cached;
            Class<?> matched = computeMatch(block);
            matchCache.put(block, matched == null ? NO_MATCH : matched);
            return matched;
        }

        private Class<?> computeMatch(Block block) {
            Class<?> blockClass = block.getClass();
            for (Class<?> clazz : blackList) {
                if (clazz.isAssignableFrom(blockClass)) return null;
            }
            for (Class<?> clazz : whiteList) {
                if (clazz.isAssignableFrom(blockClass)) return clazz;
            }
            return null;
        }
    }

    public static class ModelTextureList {
        public final ResourceLocation modelLocation;
        public final List<String> textureNames;

        public ModelTextureList(ResourceLocation modelLocation, List<String> textureNames) {
            this.modelLocation = modelLocation;
            this.textureNames = textureNames;
        }

        public ModelTextureList(String... args) {
            this(new ResourceLocation(args[0]), new ArrayList<String>(Arrays.asList(args).subList(1, args.length)));
        }
    }

    public static class ModelTextureListConfigOption extends StringListConfigOption<ModelTextureList> {
        public final int minTextures;

        public ModelTextureListConfigOption(String domain, String path, int minTextures) {
            super(domain, path);
            this.minTextures = minTextures;
        }

        @Override
        public ModelTextureList convertValue(String line) {
            String[] elements = line.split(",");
            if (elements.length < minTextures + 1) return null;
            List<String> textures = new ArrayList<String>();
            for (int i = 1; i < elements.length; i++) textures.add(elements[i]);
            return new ModelTextureList(new ResourceLocation(elements[0]), textures);
        }
    }
}
