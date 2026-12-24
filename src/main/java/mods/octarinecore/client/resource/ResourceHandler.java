package mods.octarinecore.client.resource;

import cpw.mods.fml.client.event.ConfigChangedEvent;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import mods.octarinecore.client.render.Geometry;
import mods.octarinecore.client.render.Model;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.gen.NoiseGeneratorSimplex;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Function;
import java.util.function.IntFunction;

import static mods.octarinecore.client.resource.Utils.get;
import static mods.octarinecore.client.resource.Utils.resourceManager;

public class ResourceHandler {
    public interface IStitchListener {
        void onStitch(IIconRegister atlas);
    }

    public interface IConfigChangeListener {
        void onConfigChange();
    }

    public interface IWorldLoadListener {
        void onWorldLoad(World world);
    }

    public final String modId;
    public final List<Object> resources = new ArrayList<Object>();

    public ResourceHandler(String modId) {
        this.modId = modId;
        MinecraftForge.EVENT_BUS.register(this);
        FMLCommonHandler.instance().bus().register(this);
    }

    public void afterStitch() {}

    public IconHolder iconStatic(String domain, String path) {
        IconHolder holder = new IconHolder(domain, path);
        resources.add(holder);
        return holder;
    }

    public IconHolder iconStatic(ResourceLocation location) {
        return iconStatic(location.getResourceDomain(), location.getResourcePath());
    }

    public IconSet iconSet(String domain, String pathPattern) {
        IconSet set = new IconSet(domain, pathPattern);
        resources.add(set);
        return set;
    }

    public IconSet iconSet(ResourceLocation location) {
        return iconSet(location.getResourceDomain(), location.getResourcePath());
    }

    public ModelHolder model(java.util.function.Consumer<Model> init) {
        ModelHolder holder = new ModelHolder(init);
        resources.add(holder);
        return holder;
    }

    public ModelSet modelSet(int num, java.util.function.BiConsumer<Model, Integer> init) {
        ModelSet set = new ModelSet(num, init);
        resources.add(set);
        return set;
    }

    public VectorSet vectorSet(int num, IntFunction<Geometry.Double3> init) {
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
    public void onStitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() == 0) {
            for (Object resource : resources) {
                if (resource instanceof IStitchListener) ((IStitchListener) resource).onStitch(event.map);
            }
            afterStitch();
        }
    }

    @SubscribeEvent
    public void handleConfigChange(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (event.modID.equals(modId)) {
            for (Object resource : resources) {
                if (resource instanceof IConfigChangeListener) ((IConfigChangeListener) resource).onConfigChange();
            }
        }
    }

    @SubscribeEvent
    public void handleWorldLoad(WorldEvent.Load event) {
        for (Object resource : resources) {
            if (resource instanceof IWorldLoadListener) ((IWorldLoadListener) resource).onWorldLoad(event.world);
        }
    }

    public static class IconHolder implements IStitchListener {
        public final String domain;
        public final String name;
        public IIcon icon = null;

        public IconHolder(String domain, String name) {
            this.domain = domain;
            this.name = name;
        }

        @Override
        public void onStitch(IIconRegister atlas) {
            icon = atlas.registerIcon(domain + ":" + name);
        }
    }

    public static class ModelHolder implements IConfigChangeListener {
        public final java.util.function.Consumer<Model> init;
        public Model model;

        public ModelHolder(java.util.function.Consumer<Model> init) {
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
        public final IIcon[] icons = new IIcon[16];
        public int num = 0;

        public IconSet(String domain, String namePattern) {
            this.domain = domain;
            this.namePattern = namePattern;
        }

        @Override
        public void onStitch(IIconRegister atlas) {
            num = 0;
            for (int idx = 0; idx <= 15; idx++) {
                icons[idx] = null;
                ResourceLocation locReal = new ResourceLocation(domain, "textures/blocks/" + String.format(namePattern, idx) + ".png");
                if (Utils.get(resourceManager(), locReal) != null) {
                    icons[num++] = atlas.registerIcon(domain + ":" + String.format(namePattern, idx));
                }
            }
        }

        public IIcon get(int idx) {
            return num == 0 ? null : icons[idx % num];
        }
    }

    public static class ModelSet implements IConfigChangeListener {
        public final int num;
        public final java.util.function.BiConsumer<Model, Integer> init;
        public final Model[] models;

        public ModelSet(int num, java.util.function.BiConsumer<Model, Integer> init) {
            this.num = num;
            this.init = init;
            this.models = new Model[num];
            for (int i = 0; i < num; i++) {
                models[i] = new Model();
                init.accept(models[i], i);
            }
        }

        @Override
        public void onConfigChange() {
            for (int i = 0; i < num; i++) {
                models[i] = new Model();
                init.accept(models[i], i);
            }
        }

        public Model get(int idx) {
            return models[idx % num];
        }
    }

    public static class VectorSet implements IConfigChangeListener {
        public final int num;
        public final IntFunction<Geometry.Double3> init;
        public final Geometry.Double3[] models;

        public VectorSet(int num, IntFunction<Geometry.Double3> init) {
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
            return MathHelper.floor_double((noise.func_151605_a(x, z) + 1.0) * 32.0);
        }

        public int get(Geometry.Int3 pos) {
            return get(pos.x, pos.z);
        }
    }
}
