package mods.betterfoliage.resource.generated;

import mods.betterfoliage.util.Misc;
import mods.betterfoliage.util.Sprites;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.IResourceManager;
import net.minecraft.resources.IResourcePack;
import net.minecraft.resources.IPackFinder;
import net.minecraft.resources.ResourcePackInfo;
import net.minecraft.resources.ResourcePackType;
import net.minecraft.resources.data.IMetadataSectionSerializer;
import net.minecraft.resources.PackCompatibility;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.StringTextComponent;
import org.apache.logging.log4j.Level;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class ResourceGeneration {

    private ResourceGeneration() {}

    public static class GeneratedTexturePack extends Misc.HasLogger implements IResourcePack {
        public final String nameSpace;
        public final String packName;

        protected IResourceManager manager = Minecraft.getInstance().getResourceManager();
        public final Map<Object, ResourceLocation> identifiers = Collections.synchronizedMap(new HashMap<>());
        public final Map<ResourceLocation, byte[]> resources = Collections.synchronizedMap(new HashMap<>());

        public final IPackFinder finder;

        public GeneratedTexturePack(String nameSpace, String packName) {
            this.nameSpace = nameSpace;
            this.packName = packName;
            this.finder = new IPackFinder() {
                private final ResourcePackInfo packInfo = new ResourcePackInfo(
                        packName, true, (Supplier<IResourcePack>) () -> GeneratedTexturePack.this,
                        new StringTextComponent(packName),
                        new StringTextComponent("Generated block textures resource pack"),
                        PackCompatibility.COMPATIBLE, ResourcePackInfo.Priority.TOP, true,
                        net.minecraft.resources.IPackNameDecorator.DEFAULT, true
                );

                @Override
                public void loadPacks(Consumer<ResourcePackInfo> consumer, ResourcePackInfo.IFactory factory) {
                    consumer.accept(packInfo);
                }
            };
        }

        @Override
        public String getName() {
            return packName;
        }

        @Override
        public Set<String> getNamespaces(ResourcePackType type) {
            return Collections.singleton(nameSpace);
        }

        @Override
        public <T> T getMetadataSection(IMetadataSectionSerializer<T> deserializer) {
            return null;
        }

        @Override
        public InputStream getRootResource(String id) {
            return null;
        }

        @Override
        public List<ResourceLocation> getResources(
                ResourcePackType type,
                String namespace,
                String path,
                int maxDepth,
                Predicate<String> filter
        ) {
            return Collections.emptyList();
        }

        @Override
        public void close() {}

        public ResourceLocation register(Sprites.Atlas atlas, Object key, Function<IResourceManager, byte[]> func) {
            ResourceLocation existing = identifiers.get(key);
            if (existing != null) {
                return existing;
            }

            ResourceLocation id = new ResourceLocation(nameSpace, UUID.randomUUID().toString());
            ResourceLocation fileName = atlas.file(id);
            byte[] resource;
            try {
                resource = func.apply(manager);
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new RuntimeException(e);
            }

            identifiers.put(key, id);
            resources.put(fileName, resource);
            detailLogger.log(Level.INFO, "generated resource " + key + " -> " + fileName);
            return id;
        }

        @Override
        public InputStream getResource(ResourcePackType type, ResourceLocation id) {
            if (type != ResourcePackType.CLIENT_RESOURCES) {
                return null;
            }
            byte[] data = resources.get(id);
            if (data == null) {
                return null;
            }
            return new ByteArrayInputStream(data);
        }

        @Override
        public boolean hasResource(ResourcePackType type, ResourceLocation id) {
            return type == ResourcePackType.CLIENT_RESOURCES && resources.containsKey(id);
        }
    }
}