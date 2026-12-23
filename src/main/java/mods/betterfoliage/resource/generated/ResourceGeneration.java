package mods.betterfoliage.resource.generated;

import mods.betterfoliage.util.Misc;
import mods.betterfoliage.util.Sprites;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.TextComponent;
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

    public static class GeneratedTexturePack extends Misc.HasLogger implements PackResources {
        public final String nameSpace;
        public final String packName;

        public final Map<Object, ResourceLocation> identifiers = Collections.synchronizedMap(new HashMap<>());
        public final Map<ResourceLocation, byte[]> resources = Collections.synchronizedMap(new HashMap<>());

        public final RepositorySource finder;

        public GeneratedTexturePack(String nameSpace, String packName) {
            this.nameSpace = nameSpace;
            this.packName = packName;
            this.finder = new RepositorySource() {
                private final Pack packInfo = new Pack(
                        packName, true, (Supplier<PackResources>) () -> GeneratedTexturePack.this,
                        new TextComponent(packName),
                        new TextComponent("Generated block textures resource pack"),
                        PackCompatibility.COMPATIBLE, Pack.Position.TOP, true,
                        net.minecraft.server.packs.repository.PackSource.DEFAULT
                );

                @Override
                public void loadPacks(Consumer<Pack> consumer, Pack.PackConstructor factory) {
                    consumer.accept(packInfo);
                }
            };
        }

        @Override
        public String getName() {
            return packName;
        }

        @Override
        public Set<String> getNamespaces(PackType type) {
            return Collections.singleton(nameSpace);
        }

        @Override
        public <T> T getMetadataSection(MetadataSectionSerializer<T> deserializer) {
            return null;
        }

        @Override
        public InputStream getRootResource(String id) {
            return null;
        }

        @Override
        public List<ResourceLocation> getResources(
                PackType type,
                String namespace,
                String path,
                int maxDepth,
                Predicate<String> filter
        ) {
            return Collections.emptyList();
        }

        @Override
        public void close() {}

        public ResourceLocation register(Sprites.Atlas atlas, Object key, Function<ResourceManager, byte[]> func) {
            ResourceLocation existing = identifiers.get(key);
            if (existing != null) {
                return existing;
            }

            ResourceLocation id = new ResourceLocation(nameSpace, UUID.randomUUID().toString());
            ResourceLocation fileName = atlas.file(id);
            byte[] resource;
            try {
                resource = func.apply(Minecraft.getInstance().getResourceManager());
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
        public InputStream getResource(PackType type, ResourceLocation id) {
            if (type != PackType.CLIENT_RESOURCES) {
                return null;
            }
            byte[] data = resources.get(id);
            if (data == null) {
                return null;
            }
            return new ByteArrayInputStream(data);
        }

        @Override
        public boolean hasResource(PackType type, ResourceLocation id) {
            return type == PackType.CLIENT_RESOURCES && resources.containsKey(id);
        }
    }
}