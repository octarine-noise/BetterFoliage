package mods.octarinecore.client.resource;

import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

import static mods.octarinecore.client.resource.ResourceGeneration.ParameterBasedGenerator;
import static mods.octarinecore.client.resource.ResourceGeneration.ParameterList;
import static mods.octarinecore.client.resource.TextureGenerator.ResourceType.COLOR;
import static mods.octarinecore.client.resource.TextureGenerator.ResourceType.METADATA;
import static mods.octarinecore.client.resource.TextureGenerator.ResourceType.NORMAL;
import static mods.octarinecore.client.resource.TextureGenerator.ResourceType.SPECULAR;
import static mods.octarinecore.client.resource.Utils.asStream;
import static mods.octarinecore.client.resource.Utils.get;
import static mods.octarinecore.client.resource.Utils.plus;
import static mods.octarinecore.client.resource.Utils.resourceManager;
import static mods.octarinecore.client.resource.Utils.textureLocation;

public abstract class TextureGenerator extends ParameterBasedGenerator {

    public enum ResourceType {
        COLOR,
        METADATA,
        NORMAL,
        SPECULAR
    }

    public TextureGenerator(String domain) {
        super(domain);
    }

    public ResourceLocation generatedResource(String iconName, mods.octarinecore.Utils.Pair<String, ?>... extraParams) {
        ResourceLocation texture = textureLocation(iconName);
        Map<String, String> params = new HashMap<String, String>();
        params.put("dom", texture.getResourceDomain());
        params.put("path", texture.getResourcePath());
        for (mods.octarinecore.Utils.Pair<String, ?> extra : extraParams) {
            params.put(extra.first, String.valueOf(extra.second));
        }
        return new ResourceLocation(domain, new ParameterList(params, "generate").toString());
    }

    public mods.octarinecore.Utils.Pair<ResourceType, ResourceLocation> targetResource(ParameterList params) {
        if (!(params.contains("dom") && params.contains("path"))) return null;
        ResourceLocation baseTexture = new ResourceLocation(params.get("dom"), params.get("path"));
        String value = params.value == null ? null : params.value.toLowerCase();
        if ("generate.png".equals(value)) return mods.octarinecore.Utils.pair(COLOR, plus(baseTexture, ".png"));
        if ("generate.png.mcmeta".equals(value)) return mods.octarinecore.Utils.pair(METADATA, plus(baseTexture, ".png.mcmeta"));
        if ("generate_n.png".equals(value)) return mods.octarinecore.Utils.pair(NORMAL, plus(baseTexture, "_n.png"));
        if ("generate_s.png".equals(value)) return mods.octarinecore.Utils.pair(SPECULAR, plus(baseTexture, "_s.png"));
        return null;
    }

    @Override
    public boolean resourceExists(ParameterList params) {
        mods.octarinecore.Utils.Pair<ResourceType, ResourceLocation> target = targetResource(params);
        return target != null && get(resourceManager(), target.second) != null;
    }

    @Override
    public InputStream getInputStream(ParameterList params) {
        mods.octarinecore.Utils.Pair<ResourceType, ResourceLocation> target = targetResource(params);
        if (target == null) return null;
        if (target.first == METADATA) {
            IResource resource = get(resourceManager(), target.second);
            return resource == null ? null : resource.getInputStream();
        }
        BufferedImage image = generate(params);
        return image == null ? null : asStream(image);
    }

    public abstract BufferedImage generate(ParameterList params);

    public IResource getMultisizeTexture(int maxSize, IntFunction<ResourceLocation> maskPath) {
        int size = maxSize;
        List<Integer> sizes = new ArrayList<Integer>();
        while (size > 2) {
            sizes.add(size);
            size /= 2;
        }
        for (int candidate : sizes) {
            IResource resource = get(resourceManager(), maskPath.apply(candidate));
            if (resource != null) return resource;
        }
        return null;
    }
}
