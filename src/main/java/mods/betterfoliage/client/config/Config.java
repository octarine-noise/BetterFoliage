package mods.betterfoliage.client.config;

import cpw.mods.fml.client.event.ConfigChangedEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.gui.BiomeListConfigEntry;
import mods.octarinecore.common.config.DelegatingConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.biome.BiomeGenBase;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

@SideOnly(Side.CLIENT)
public class Config extends DelegatingConfig {
    public static final Config INSTANCE = new Config();

    public static final DelegatingConfig.ConfigPropertyBoolean enabled = boolean_(true);

    private Config() {
        super(BetterFoliageMod.MOD_ID, BetterFoliageMod.DOMAIN);
    }

    public static DelegatingConfig.ConfigPropertyBoolean featureEnable() {
        DelegatingConfig.ConfigPropertyBoolean prop = boolean_(true);
        prop.lang("enabled");
        return prop;
    }

    public static DelegatingConfig.ConfigPropertyBoolean shaderWind() {
        DelegatingConfig.ConfigPropertyBoolean prop = boolean_(true);
        prop.lang("shaderWind");
        return prop;
    }

    public static DelegatingConfig.ConfigPropertyInt distanceLimit() {
        return (DelegatingConfig.ConfigPropertyInt) int_(1, 1000, 1000).lang("distance");
    }

    public static DelegatingConfig.ConfigPropertyIntList biomeList(Predicate<BiomeGenBase> defaults) {
        DelegatingConfig.ConfigPropertyIntList list = intList(() -> {
            List<Integer> ids = new ArrayList<Integer>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
                if (biome != null && defaults.test(biome)) ids.add(biome.biomeID);
            }
            return ids.toArray(new Integer[ids.size()]);
        });
        list.guiClass = BiomeListConfigEntry.class;
        return list;
    }

    public static boolean filterTemp(BiomeGenBase biome, Float min, Float max) {
        return (min == null || min <= biome.temperature) && (max == null || max >= biome.temperature);
    }

    public static boolean filterRain(BiomeGenBase biome, Float min, Float max) {
        return (min == null || min <= biome.rainfall) && (max == null || max >= biome.rainfall);
    }

    public static boolean filterClass(BiomeGenBase biome, String... names) {
        String className = biome.getClass().getName().toLowerCase();
        for (String name : names) {
            if (className.contains(name)) return true;
        }
        return false;
    }

    public static class blocks {
        public static final blocks INSTANCE = new blocks();
        public static final BlockMatcher dirt = new BlockMatcher(BetterFoliageMod.DOMAIN, "DirtDefault.cfg");
        public static final BlockMatcher grass = new BlockMatcher(BetterFoliageMod.DOMAIN, "GrassDefault.cfg");
        public static final BlockMatcher leaves = new BlockMatcher(BetterFoliageMod.DOMAIN, "LeavesDefault.cfg");
        public static final BlockMatcher crops = new BlockMatcher(BetterFoliageMod.DOMAIN, "CropDefault.cfg");
        public static final BlockMatcher logs = new BlockMatcher(BetterFoliageMod.DOMAIN, "LogDefault.cfg");
        public static final BlockMatcher sand = new BlockMatcher(BetterFoliageMod.DOMAIN, "SandDefault.cfg");
        public static final BlockMatcher lilypad = new BlockMatcher(BetterFoliageMod.DOMAIN, "LilypadDefault.cfg");
        public static final BlockMatcher cactus = new BlockMatcher(BetterFoliageMod.DOMAIN, "CactusDefault.cfg");
    }

    public static class leaves {
        public static final leaves INSTANCE = new leaves();
        public static final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public static final DelegatingConfig.ConfigPropertyBoolean snowEnabled = boolean_(true);
        public static final DelegatingConfig.ConfigPropertyInt distance = distanceLimit();
        public static final DelegatingConfig.ConfigPropertyDouble hOffset = (DelegatingConfig.ConfigPropertyDouble) double_(0.0, 0.4, 0.2).lang("hOffset");
        public static final DelegatingConfig.ConfigPropertyDouble vOffset = (DelegatingConfig.ConfigPropertyDouble) double_(0.0, 0.4, 0.1).lang("vOffset");
        public static final DelegatingConfig.ConfigPropertyDouble size = (DelegatingConfig.ConfigPropertyDouble) double_(0.75, 2.5, 1.4).lang("size");
        public static final DelegatingConfig.ConfigPropertyBoolean dense = boolean_(false);
    }

    public static class shortGrass {
        public static final shortGrass INSTANCE = new shortGrass();
        public static final DelegatingConfig.ConfigPropertyBoolean grassEnabled = boolean_(true);
        public static final DelegatingConfig.ConfigPropertyBoolean myceliumEnabled = boolean_(true);
        public static final DelegatingConfig.ConfigPropertyBoolean snowEnabled = boolean_(true);
        public static final DelegatingConfig.ConfigPropertyInt distance = distanceLimit();
        public static final DelegatingConfig.ConfigPropertyDouble hOffset = (DelegatingConfig.ConfigPropertyDouble) double_(0.0, 0.4, 0.2).lang("hOffset");
        public static final DelegatingConfig.ConfigPropertyDouble heightMin = (DelegatingConfig.ConfigPropertyDouble) double_(0.1, 2.5, 0.6).lang("heightMin");
        public static final DelegatingConfig.ConfigPropertyDouble heightMax = (DelegatingConfig.ConfigPropertyDouble) double_(0.1, 2.5, 0.8).lang("heightMax");
        public static final DelegatingConfig.ConfigPropertyDouble size = (DelegatingConfig.ConfigPropertyDouble) double_(0.5, 1.5, 1.0).lang("size");
        public static final DelegatingConfig.ConfigPropertyBoolean useGenerated = boolean_(false);
        public static final DelegatingConfig.ConfigPropertyBoolean shaderWind = shaderWind();
        public static final DelegatingConfig.ConfigPropertyDouble saturationThreshold = double_(0.1);
    }

    public static class connectedGrass {
        public static final connectedGrass INSTANCE = new connectedGrass();
        public static final DelegatingConfig.ConfigPropertyBoolean enabled = boolean_(true);
        public static final DelegatingConfig.ConfigPropertyBoolean snowEnabled = boolean_(false);
    }

    public static class roundLogs {
        public static final roundLogs INSTANCE = new roundLogs();
        public static final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public static final DelegatingConfig.ConfigPropertyInt distance = distanceLimit();
        public static final DelegatingConfig.ConfigPropertyDouble radiusSmall = double_(0.0, 0.5, 0.25);
        public static final DelegatingConfig.ConfigPropertyDouble radiusLarge = double_(0.0, 0.5, 0.44);
        public static final DelegatingConfig.ConfigPropertyFloat dimming = float_(0.7);
        public static final DelegatingConfig.ConfigPropertyBoolean connectSolids = boolean_(false);
        public static final DelegatingConfig.ConfigPropertyBoolean lenientConnect = boolean_(true);
        public static final DelegatingConfig.ConfigPropertyBoolean connectPerpendicular = boolean_(true);
        public static final DelegatingConfig.ConfigPropertyBoolean connectGrass = boolean_(true);
        public static final DelegatingConfig.ConfigPropertyDouble zProtection = double_(0.9, 1.0, 0.99);
    }

    public static class cactus {
        public static final cactus INSTANCE = new cactus();
        public static final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public static final DelegatingConfig.ConfigPropertyInt distance = distanceLimit();
        public static final DelegatingConfig.ConfigPropertyDouble size = (DelegatingConfig.ConfigPropertyDouble) double_(0.5, 1.5, 0.8).lang("size");
        public static final DelegatingConfig.ConfigPropertyDouble sizeVariation = double_(0.0, 0.5, 0.1);
        public static final DelegatingConfig.ConfigPropertyDouble hOffset = (DelegatingConfig.ConfigPropertyDouble) double_(0.0, 0.5, 0.1).lang("hOffset");
    }

    public static class lilypad {
        public static final lilypad INSTANCE = new lilypad();
        public static final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public static final DelegatingConfig.ConfigPropertyInt distance = distanceLimit();
        public static final DelegatingConfig.ConfigPropertyDouble hOffset = (DelegatingConfig.ConfigPropertyDouble) double_(0.0, 0.25, 0.1).lang("hOffset");
        public static final DelegatingConfig.ConfigPropertyInt flowerChance = int_(0, 64, 16);
    }

    public static class reed {
        public static final reed INSTANCE = new reed();
        public static final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public static final DelegatingConfig.ConfigPropertyInt distance = distanceLimit();
        public static final DelegatingConfig.ConfigPropertyDouble hOffset = (DelegatingConfig.ConfigPropertyDouble) double_(0.0, 0.4, 0.2).lang("hOffset");
        public static final DelegatingConfig.ConfigPropertyDouble heightMin = (DelegatingConfig.ConfigPropertyDouble) double_(1.5, 3.5, 1.7).lang("heightMin");
        public static final DelegatingConfig.ConfigPropertyDouble heightMax = (DelegatingConfig.ConfigPropertyDouble) double_(1.5, 3.5, 2.2).lang("heightMax");
        public static final DelegatingConfig.ConfigPropertyInt population = (DelegatingConfig.ConfigPropertyInt) int_(0, 64, 32).lang("population");
        public static final DelegatingConfig.ConfigPropertyIntList biomes = biomeList(it -> filterTemp(it, 0.4f, null) && filterRain(it, 0.4f, null));
        public static final DelegatingConfig.ConfigPropertyBoolean shaderWind = shaderWind();
    }

    public static class algae {
        public static final algae INSTANCE = new algae();
        public static final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public static final DelegatingConfig.ConfigPropertyInt distance = distanceLimit();
        public static final DelegatingConfig.ConfigPropertyDouble hOffset = (DelegatingConfig.ConfigPropertyDouble) double_(0.0, 0.25, 0.1).lang("hOffset");
        public static final DelegatingConfig.ConfigPropertyDouble size = (DelegatingConfig.ConfigPropertyDouble) double_(0.5, 1.5, 1.0).lang("size");
        public static final DelegatingConfig.ConfigPropertyDouble heightMin = (DelegatingConfig.ConfigPropertyDouble) double_(0.1, 1.5, 0.5).lang("heightMin");
        public static final DelegatingConfig.ConfigPropertyDouble heightMax = (DelegatingConfig.ConfigPropertyDouble) double_(0.1, 1.5, 1.0).lang("heightMax");
        public static final DelegatingConfig.ConfigPropertyInt population = (DelegatingConfig.ConfigPropertyInt) int_(0, 64, 48).lang("population");
        public static final DelegatingConfig.ConfigPropertyIntList biomes = biomeList(it -> filterClass(it, "river", "ocean"));
        public static final DelegatingConfig.ConfigPropertyBoolean shaderWind = shaderWind();
    }

    public static class coral {
        public static final coral INSTANCE = new coral();
        public static final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public static final DelegatingConfig.ConfigPropertyInt distance = distanceLimit();
        public static final DelegatingConfig.ConfigPropertyBoolean shallowWater = boolean_(false);
        public static final DelegatingConfig.ConfigPropertyDouble hOffset = (DelegatingConfig.ConfigPropertyDouble) double_(0.0, 0.4, 0.2).lang("hOffset");
        public static final DelegatingConfig.ConfigPropertyDouble vOffset = (DelegatingConfig.ConfigPropertyDouble) double_(0.0, 0.4, 0.1).lang("vOffset");
        public static final DelegatingConfig.ConfigPropertyDouble size = (DelegatingConfig.ConfigPropertyDouble) double_(0.5, 1.5, 0.7).lang("size");
        public static final DelegatingConfig.ConfigPropertyDouble crustSize = double_(0.5, 1.5, 1.4);
        public static final DelegatingConfig.ConfigPropertyInt chance = int_(0, 64, 32);
        public static final DelegatingConfig.ConfigPropertyInt population = (DelegatingConfig.ConfigPropertyInt) int_(0, 64, 48).lang("population");
        public static final DelegatingConfig.ConfigPropertyIntList biomes = biomeList(it -> filterClass(it, "river", "ocean", "beach"));
    }

    public static class netherrack {
        public static final netherrack INSTANCE = new netherrack();
        public static final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public static final DelegatingConfig.ConfigPropertyInt distance = distanceLimit();
        public static final DelegatingConfig.ConfigPropertyDouble hOffset = (DelegatingConfig.ConfigPropertyDouble) double_(0.0, 0.4, 0.2).lang("hOffset");
        public static final DelegatingConfig.ConfigPropertyDouble heightMin = (DelegatingConfig.ConfigPropertyDouble) double_(0.1, 1.5, 0.6).lang("heightMin");
        public static final DelegatingConfig.ConfigPropertyDouble heightMax = (DelegatingConfig.ConfigPropertyDouble) double_(0.1, 1.5, 0.8).lang("heightMax");
        public static final DelegatingConfig.ConfigPropertyDouble size = (DelegatingConfig.ConfigPropertyDouble) double_(0.5, 1.5, 1.0).lang("size");
    }

    public static class fallingLeaves {
        public static final fallingLeaves INSTANCE = new fallingLeaves();
        public static final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public static final DelegatingConfig.ConfigPropertyDouble speed = double_(0.01, 0.15, 0.05);
        public static final DelegatingConfig.ConfigPropertyDouble windStrength = double_(0.1, 2.0, 0.5);
        public static final DelegatingConfig.ConfigPropertyDouble stormStrength = double_(0.1, 2.0, 0.8);
        public static final DelegatingConfig.ConfigPropertyDouble size = (DelegatingConfig.ConfigPropertyDouble) double_(0.25, 1.5, 0.75).lang("size");
        public static final DelegatingConfig.ConfigPropertyDouble chance = double_(0.001, 1.0, 0.05);
        public static final DelegatingConfig.ConfigPropertyDouble perturb = double_(0.01, 1.0, 0.25);
        public static final DelegatingConfig.ConfigPropertyDouble lifetime = double_(1.0, 15.0, 5.0);
        public static final DelegatingConfig.ConfigPropertyBoolean opacityHack = boolean_(true);
    }

    public static class risingSoul {
        public static final risingSoul INSTANCE = new risingSoul();
        public static final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public static final DelegatingConfig.ConfigPropertyDouble chance = double_(0.001, 1.0, 0.02);
        public static final DelegatingConfig.ConfigPropertyDouble perturb = double_(0.01, 0.25, 0.05);
        public static final DelegatingConfig.ConfigPropertyDouble headSize = double_(0.25, 1.5, 1.0);
        public static final DelegatingConfig.ConfigPropertyDouble trailSize = double_(0.25, 1.5, 0.75);
        public static final DelegatingConfig.ConfigPropertyFloat opacity = float_(0.05, 1.0, 0.5);
        public static final DelegatingConfig.ConfigPropertyDouble sizeDecay = double_(0.5, 1.0, 0.97);
        public static final DelegatingConfig.ConfigPropertyFloat opacityDecay = float_(0.5, 1.0, 0.97);
        public static final DelegatingConfig.ConfigPropertyDouble lifetime = double_(1.0, 15.0, 4.0);
        public static final DelegatingConfig.ConfigPropertyInt trailLength = int_(2, 128, 48);
        public static final DelegatingConfig.ConfigPropertyInt trailDensity = int_(1, 16, 3);
    }

    @Override
    public void onChange(ConfigChangedEvent.OnConfigChangedEvent event) {
        super.onChange(event);
        if (hasChanged(blocks.INSTANCE, shortGrass.saturationThreshold))
            Minecraft.getMinecraft().refreshResources();
        else
            Minecraft.getMinecraft().renderGlobal.loadRenderers();
    }
}
