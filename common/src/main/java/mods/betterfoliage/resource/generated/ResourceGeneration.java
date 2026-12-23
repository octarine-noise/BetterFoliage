package mods.betterfoliage.resource.generated;

import mods.betterfoliage.util.Misc;
import mods.betterfoliage.util.Sprites;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.apache.logging.log4j.Level;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

public final class ResourceGeneration {

    private ResourceGeneration() {}

    /**
     * Holds the generated textures. They are added to the atlases directly by
     * {@link mods.betterfoliage.resource.BetterFoliageSpriteSource}, the pack is not part of the resource pack list.
     */
    public static class GeneratedTexturePack extends Misc.HasLogger implements PackResources {
        public final String nameSpace;
        public final String packName;
        private final PackLocationInfo location;

        public final Map<Object, ResourceLocation> identifiers = Collections.synchronizedMap(new HashMap<>());
        public final Map<ResourceLocation, byte[]> resources = Collections.synchronizedMap(new HashMap<>());

        public GeneratedTexturePack(String nameSpace, String packName) {
            this.nameSpace = nameSpace;
            this.packName = packName;
            this.location = new PackLocationInfo(packName, Component.literal(packName), PackSource.BUILT_IN, Optional.empty());
        }

        @Override
        public PackLocationInfo location() {
            return location;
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
        public IoSupplier<InputStream> getRootResource(String... elements) {
            return null;
        }

        @Override
        public void listResources(PackType type, String namespace, String path, ResourceOutput resourceOutput) {
        }

        @Override
        public void close() {}

        public ResourceLocation register(Sprites.Atlas atlas, Object key, Function<ResourceManager, byte[]> func) {
            ResourceLocation existing = identifiers.get(key);
            if (existing != null) {
                return existing;
            }

            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(nameSpace, UUID.randomUUID().toString());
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
        public IoSupplier<InputStream> getResource(PackType type, ResourceLocation id) {
            if (type != PackType.CLIENT_RESOURCES) {
                return null;
            }
            byte[] data = resources.get(id);
            if (data == null) {
                return null;
            }
            return () -> new ByteArrayInputStream(data);
        }
    }
}
