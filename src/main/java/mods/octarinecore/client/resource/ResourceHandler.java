package mods.octarinecore.client.resource;

import mods.octarinecore.client.render.Model;
import mods.octarinecore.common.Geometry;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.gen.NoiseGeneratorSimplex;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;

public class ResourceHandler {

    public interface IStitchListener {
        void onPreStitch(TextureMap atlas);
        void onPostStitch(TextureMap atlas);
    }

    public interface IConfigChangeListener {
        void onConfigChange();
    }

    public interface IWorldLoadListener {
        void onWorldLoad(World world);
    }

    public interface ModelInit extends Consumer<Model> {}
    public interface ModelSetInit {
        void init(Model model, int idx);
    }

    public final String modId;
    public final List<Object> resources = new ArrayList<Object>();

    public ResourceHandler(String modId) {
        this.modId = modId;
        MinecraftForge.EVENT_BUS.register(this);
    }

    public void afterPreStitch() {}
    public void afterPostStitch() {}

    public IconHolder iconStatic(String domain, String path) {
        IconHolder holder = new IconHolder(domain, path);
        resources.add(holder);
        return holder;
    }

    public IconHolder iconStatic(ResourceLocation location) {
        return iconStatic(location.getNamespace(), location.getPath());
    }

    public IconSet iconSet(String domain, String pathPattern) {
        IconSet set = new IconSet(domain, pathPattern);
        resources.add(set);
        return set;
    }

    public IconSet iconSet(ResourceLocation location) {
        return iconSet(location.getNamespace(), location.getPath());
    }

    public ModelHolder model(Consumer<Model> init) {
        ModelHolder holder = new ModelHolder(init);
        resources.add(holder);
        return holder;
    }

    public ModelSet modelSet(int num, ModelSetInit init) {
        ModelSet set = new ModelSet(num, init);
        resources.add(set);
        return set;
    }

    public VectorSet vectorSet(int num, Function<Integer, Geometry.Double3> init) {
        VectorSet set = new VectorSet(num, init);
        resources.add(set);
        return set;
    }

    public SimplexNoise simplexNoise() {
        SimplexNoise noise = new SimplexNoise();
        resources.add(noise);
        return noise;
    }

    @SubscribeEvent
    public void onPreStitch(TextureStitchEvent.Pre event) {
        for (Object resource : resources) {
            if (resource instanceof IStitchListener) ((IStitchListener) resource).onPreStitch(event.getMap());
        }
        afterPreStitch();
    }

    @SubscribeEvent
    public void onPostStitch(TextureStitchEvent.Post event) {
        for (Object resource : resources) {
            if (resource instanceof IStitchListener) ((IStitchListener) resource).onPostStitch(event.getMap());
        }
        afterPostStitch();
    }

    @SubscribeEvent
    public void handleConfigChange(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (event.getModID().equals(modId)) {
            for (Object resource : resources) {
                if (resource instanceof IConfigChangeListener) ((IConfigChangeListener) resource).onConfigChange();
            }
        }
    }

    @SubscribeEvent
    public void handleWorldLoad(WorldEvent.Load event) {
        for (Object resource : resources) {
            if (resource instanceof IWorldLoadListener) ((IWorldLoadListener) resource).onWorldLoad(event.getWorld());
        }
    }

    public static class IconHolder implements IStitchListener {
        public final String domain;
        public final String name;
        public final ResourceLocation iconRes;
        public TextureAtlasSprite icon;

        public IconHolder(String domain, String name) {
            this.domain = domain;
            this.name = name;
            this.iconRes = new ResourceLocation(domain, name);
        }

        @Override
        public void onPreStitch(TextureMap atlas) {
            atlas.registerSprite(iconRes);
        }

        @Override
        public void onPostStitch(TextureMap atlas) {
            icon = Utils.get(atlas, iconRes);
        }
    }

    public static class ModelHolder implements IConfigChangeListener {
        public final Consumer<Model> init;
        public Model model;

        public ModelHolder(Consumer<Model> init) {
            this.init = init;
            this.model = new Model();
            init.accept(this.model);
        }

        @Override
        public void onConfigChange() {
            model = new Model();
            init.accept(model);
        }
    }

    public static class IconSet implements IStitchListener {
        public final String domain;
        public final String namePattern;
        public final ResourceLocation[] resources = new ResourceLocation[16];
        public final TextureAtlasSprite[] icons = new TextureAtlasSprite[16];
        public int num = 0;

        public IconSet(String domain, String namePattern) {
            this.domain = domain;
            this.namePattern = namePattern;
        }

        @Override
        public void onPreStitch(TextureMap atlas) {
            num = 0;
            for (int idx = 0; idx <= 15; idx++) {
                icons[idx] = null;
                ResourceLocation locReal = new ResourceLocation(domain, "textures/" + String.format(namePattern, idx) + ".png");
                if (Utils.get(Utils.resourceManager(), locReal) != null) {
                    resources[num++] = new ResourceLocation(domain, String.format(namePattern, idx));
                    atlas.registerSprite(resources[num - 1]);
                }
            }
        }

        @Override
        public void onPostStitch(TextureMap atlas) {
            for (int idx = 0; idx < num; idx++) icons[idx] = Utils.get(atlas, resources[idx]);
        }

        public TextureAtlasSprite get(int idx) {
            if (num <= 0) return null;
            int wrapped = idx % num;
            if (wrapped < 0) wrapped += num;
            return icons[wrapped];
        }
    }

    public static class ModelSet implements IConfigChangeListener {
        public final int num;
        public final ModelSetInit init;
        public final Model[] models;

        public ModelSet(int num, ModelSetInit init) {
            this.num = num;
            this.init = init;
            this.models = new Model[num];
            for (int i = 0; i < num; i++) {
                models[i] = new Model();
                init.init(models[i], i);
            }
        }

        @Override
        public void onConfigChange() {
            for (int i = 0; i < num; i++) {
                models[i] = new Model();
                init.init(models[i], i);
            }
        }

        public Model get(int idx) {
            return models[idx % num];
        }
    }

    public static class VectorSet implements IConfigChangeListener {
        public final int num;
        public final Function<Integer, Geometry.Double3> init;
        public final Geometry.Double3[] models;

        public VectorSet(int num, Function<Integer, Geometry.Double3> init) {
            this.num = num;
            this.init = init;
            this.models = new Geometry.Double3[num];
            for (int i = 0; i < num; i++) models[i] = init.apply(i);
        }

        @Override
        public void onConfigChange() {
            for (int i = 0; i < num; i++) models[i] = init.apply(i);
        }

        public Geometry.Double3 get(int idx) {
            return models[idx % num];
        }
    }

    public static class SimplexNoise implements IWorldLoadListener {
        public NoiseGeneratorSimplex noise = new NoiseGeneratorSimplex();

        @Override
        public void onWorldLoad(World world) {
            noise = new NoiseGeneratorSimplex(new Random(world.getWorldInfo().getSeed()));
        }

        public int get(int x, int z) {
            return MathHelper.floor((noise.getValue(x, z) + 1.0) * 32.0);
        }

        public int get(Geometry.Int3 pos) {
            return get(pos.x, pos.z);
        }

        public int get(BlockPos pos) {
            return get(pos.getX(), pos.getZ());
        }
    }
}
