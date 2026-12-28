package mods.octarinecore.client.resource;

import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public abstract class TextureGenerator extends ResourceGeneration.ParameterBasedGenerator {

    public enum ResourceType {
        COLOR,
        METADATA,
        NORMAL,
        SPECULAR
    }

    public TextureGenerator(String domain) {
        super(domain);
    }

    public ResourceLocation generatedResource(String iconName, mods.octarinecore.Utils.Pair<String, Object>... extraParams) {
        ResourceLocation loc = Utils.textureLocation(iconName);
        Map<String, String> params = new HashMap<String, String>();
        params.put("dom", loc.getNamespace());
        params.put("path", loc.getPath());
        for (mods.octarinecore.Utils.Pair<String, Object> extra : extraParams) {
            params.put(extra.first, extra.second.toString());
        }
        return new ResourceLocation(domain, new ResourceGeneration.ParameterList(params, "generate").toString());
    }

    public mods.octarinecore.Utils.Pair<ResourceType, ResourceLocation> targetResource(ResourceGeneration.ParameterList params) {
        ResourceLocation baseTexture;
        if (params.contains("dom") && params.contains("path")) {
            baseTexture = new ResourceLocation(params.get("dom"), params.get("path"));
        } else {
            return null;
        }
        String value = params.value == null ? null : params.value.toLowerCase();
        if ("generate.png".equals(value)) return mods.octarinecore.Utils.Pair.of(ResourceType.COLOR, Utils.plus(baseTexture, ".png"));
        if ("generate.png.mcmeta".equals(value)) return mods.octarinecore.Utils.Pair.of(ResourceType.METADATA, Utils.plus(baseTexture, ".png.mcmeta"));
        if ("generate_n.png".equals(value)) return mods.octarinecore.Utils.Pair.of(ResourceType.NORMAL, Utils.plus(baseTexture, "_n.png"));
        if ("generate_s.png".equals(value)) return mods.octarinecore.Utils.Pair.of(ResourceType.SPECULAR, Utils.plus(baseTexture, "_s.png"));
        return null;
    }

    @Override
    public boolean resourceExists(ResourceGeneration.ParameterList params) {
        mods.octarinecore.Utils.Pair<ResourceType, ResourceLocation> target = targetResource(params);
        return target != null && Utils.get(Utils.resourceManager(), target.second) != null;
    }

    @Override
    public InputStream getInputStream(ResourceGeneration.ParameterList params) {
        mods.octarinecore.Utils.Pair<ResourceType, ResourceLocation> target = targetResource(params);
        if (target == null) return null;
        if (target.first == ResourceType.METADATA) {
            IResource resource = Utils.get(Utils.resourceManager(), target.second);
            try {
                return resource == null ? null : resource.getInputStream();
            } catch (Exception e) {
                return null;
            }
        }
        try {
            BufferedImage image = generate(params);
            return image == null ? null : Utils.asStream(image);
        } catch (Throwable t) {
            return null;
        }
    }

    public abstract BufferedImage generate(ResourceGeneration.ParameterList params);

    public IResource getMultisizeTexture(int maxSize, Function<Integer, ResourceLocation> maskPath) {
        int size = maxSize;
        List<Integer> sizes = new ArrayList<Integer>();
        while (size > 2) {
            sizes.add(size);
            size /= 2;
        }
        for (Integer candidate : sizes) {
            IResource resource = Utils.get(Utils.resourceManager(), maskPath.apply(candidate));
            if (resource != null) return resource;
        }
        return null;
    }
}
