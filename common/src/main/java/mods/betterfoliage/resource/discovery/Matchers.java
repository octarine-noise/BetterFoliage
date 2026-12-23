package mods.betterfoliage.resource.discovery;

import mods.betterfoliage.util.Misc;
import mods.betterfoliage.util.Reflection;
import mods.betterfoliage.util.Resources;
import net.minecraft.world.level.block.Block;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.Level;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class Matchers {

    private Matchers() {}

    public interface IBlockMatcher {
        boolean matchesClass(Block block);

        Class<?> matchingClass(Block block);
    }

    public static class SimpleBlockMatcher implements IBlockMatcher {
        private final Class<?>[] classes;

        public SimpleBlockMatcher(Class<?>... classes) {
            this.classes = classes;
        }

        @Override
        public boolean matchesClass(Block block) {
            return matchingClass(block) != null;
        }

        @Override
        public Class<?> matchingClass(Block block) {
            Class<?> blockClass = block.getClass();
            for (Class<?> cls : classes) {
                if (cls.isAssignableFrom(blockClass)) {
                    return cls;
                }
            }
            return null;
        }
    }

    public static class ConfigurableBlockMatcher extends Misc.HasLogger implements IBlockMatcher {
        public final ResourceLocation location;
        public final List<Class<?>> blackList = new ArrayList<>();
        public final List<Class<?>> whiteList = new ArrayList<>();

        public ConfigurableBlockMatcher(ResourceLocation location) {
            this.location = location;
        }

        @Override
        public boolean matchesClass(Block block) {
            Class<?> blockClass = block.getClass();
            for (Class<?> cls : blackList) {
                if (cls.isAssignableFrom(blockClass)) {
                    return false;
                }
            }
            for (Class<?> cls : whiteList) {
                if (cls.isAssignableFrom(blockClass)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public Class<?> matchingClass(Block block) {
            Class<?> blockClass = block.getClass();
            for (Class<?> cls : blackList) {
                if (cls.isAssignableFrom(blockClass)) {
                    return null;
                }
            }
            for (Class<?> cls : whiteList) {
                if (cls.isAssignableFrom(blockClass)) {
                    return cls;
                }
            }
            return null;
        }

        public void readDefaults() {
            blackList.clear();
            whiteList.clear();
            try {
                for (Resource resource : Resources.getResourceManager().getResourceStack(location)) {
                    detailLogger.log(Level.INFO, "Reading block class configuration " + location
                            + " from pack " + resource.sourcePackId());
                    for (String line : Resources.getLines(resource)) {
                        String trimmed = line.trim();
                        if (trimmed.startsWith("//") || trimmed.isEmpty()) {
                            continue;
                        }
                        if (trimmed.startsWith("-")) {
                            Class<?> cls = Reflection.getJavaClass(trimmed.substring(1));
                            if (cls != null) {
                                blackList.add(cls);
                            }
                        } else {
                            Class<?> cls = Reflection.getJavaClass(trimmed);
                            if (cls != null) {
                                whiteList.add(cls);
                            }
                        }
                    }
                }
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public static final class ModelTextureList {
        public final ResourceLocation modelLocation;
        public final List<String> textureNames;

        public ModelTextureList(ResourceLocation modelLocation, List<String> textureNames) {
            this.modelLocation = modelLocation;
            this.textureNames = textureNames;
        }

        public ModelTextureList(String... args) {
            this.modelLocation = ResourceLocation.parse(args[0]);
            List<String> names = new ArrayList<>();
            for (int i = 1; i < args.length; i++) {
                names.add(args[i]);
            }
            this.textureNames = names;
        }

        public ModelTextureList copy(ResourceLocation modelLocation, List<String> textureNames) {
            return new ModelTextureList(modelLocation, textureNames);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ModelTextureList)) return false;
            ModelTextureList that = (ModelTextureList) o;
            return Objects.equals(modelLocation, that.modelLocation)
                    && Objects.equals(textureNames, that.textureNames);
        }

        @Override
        public int hashCode() {
            return Objects.hash(modelLocation, textureNames);
        }

        @Override
        public String toString() {
            return "ModelTextureList(modelLocation=" + modelLocation + ", textureNames=" + textureNames + ")";
        }
    }

    public static class ModelTextureListConfiguration extends Misc.HasLogger {
        public final ResourceLocation location;
        public final List<ModelTextureList> modelList = new ArrayList<>();

        public ModelTextureListConfiguration(ResourceLocation location) {
            this.location = location;
        }

        public void readDefaults() {
            try {
                for (Resource resource : Resources.getResourceManager().getResourceStack(location)) {
                    detailLogger.log(Level.INFO, "Reading model/texture configuration " + location
                            + " from pack " + resource.sourcePackId());
                    for (String line : Resources.getLines(resource)) {
                        String trimmed = line.trim();
                        if (trimmed.startsWith("//") || trimmed.isEmpty()) {
                            continue;
                        }
                        String[] elements = trimmed.split(",", -1);
                        List<String> textureNames = new ArrayList<>();
                        for (int i = 1; i < elements.length; i++) {
                            textureNames.add(elements[i]);
                        }
                        modelList.add(new ModelTextureList(ResourceLocation.parse(elements[0]), textureNames));
                    }
                }
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }
}