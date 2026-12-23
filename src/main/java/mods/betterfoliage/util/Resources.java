package mods.betterfoliage.util;

import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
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

    public static ReloadableResourceManager resourceManager() {
        return (ReloadableResourceManager) Minecraft.getInstance().getResourceManager();
    }

    public static ReloadableResourceManager getResourceManager() {
        return resourceManager();
    }

    public static ResourceLocation prependLocation(ResourceLocation location, String basePath) {
        String stripped = Misc.stripEnd(basePath, "/");
        return new ResourceLocation(location.getNamespace(), stripped + "/" + location.getPath());
    }

    public static ResourceLocation plus(ResourceLocation location, String str) {
        return new ResourceLocation(location.getNamespace(), location.getPath() + str);
    }

    public static Resource get(ResourceManager manager, String domain, String path) {
        return get(manager, new ResourceLocation(domain, path));
    }

    public static Resource get(ResourceManager manager, ResourceLocation location) {
        return Misc.tryDefault(null, () -> manager.getResource(location));
    }

    public static List<String> getLines(Resource resource) throws java.io.IOException {
        ArrayList<String> result = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                result.add(line);
            }
        }
        return result;
    }
}