package mods.betterfoliage.util;

import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.resources.ResourceLocation;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class Resources {

    private Resources() {}

    public static ResourceManager resourceManager() {
        return Minecraft.getInstance().getResourceManager();
    }

    public static ResourceManager getResourceManager() {
        return resourceManager();
    }

    public static ResourceLocation prependLocation(ResourceLocation location, String basePath) {
        String stripped = Misc.stripEnd(basePath, "/");
        return ResourceLocation.fromNamespaceAndPath(location.getNamespace(), stripped + "/" + location.getPath());
    }

    public static ResourceLocation plus(ResourceLocation location, String str) {
        return ResourceLocation.fromNamespaceAndPath(location.getNamespace(), location.getPath() + str);
    }

    public static Resource get(ResourceManager manager, String domain, String path) {
        return get(manager, ResourceLocation.fromNamespaceAndPath(domain, path));
    }

    public static Resource get(ResourceManager manager, ResourceLocation location) {
        return manager.getResource(location).orElse(null);
    }

    public static List<String> getLines(Resource resource) throws java.io.IOException {
        ArrayList<String> result = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.open(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                result.add(line);
            }
        }
        return result;
    }
}