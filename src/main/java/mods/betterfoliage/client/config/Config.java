package mods.betterfoliage.client.config;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.gui.BiomeListConfigEntry;
import mods.betterfoliage.client.integration.ShadersModIntegration;
import mods.octarinecore.common.config.DelegatingConfig;
import mods.octarinecore.common.config.Matchers;
import net.minecraft.client.Minecraft;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

@SideOnly(Side.CLIENT)
public class Config extends DelegatingConfig {

    public static final Config INSTANCE = new Config();

    private static final DelegatingConfig.ObsoleteConfigProperty OBSOLETE = new DelegatingConfig.ObsoleteConfigProperty();

    private static DelegatingConfig.ConfigPropertyBoolean featureEnable() {
        return DelegatingConfig.booleanProp(true).lang("enabled");
    }

    public static DelegatingConfig.ConfigPropertyIntList biomeList(final Predicate<Biome> defaults) {
        DelegatingConfig.ConfigPropertyIntList prop = DelegatingConfig.intList(new Supplier<Integer[]>() {
            @Override
            public Integer[] get() {
                List<Integer> ids = new ArrayList<Integer>();
                for (Biome biome : Biome.REGISTRY) {
                    if (biome != null && defaults.test(biome)) ids.add(Biome.REGISTRY.getIDForObject(biome));
                }
                return ids.toArray(new Integer[ids.size()]);
            }
        });
        prop.guiClass = BiomeListConfigEntry.class;
        return prop;
    }

    private static boolean filterTemp(Biome biome, Float min, Float max) {
        return (min == null || min <= biome.getDefaultTemperature()) && (max == null || max >= biome.getDefaultTemperature());
    }

    private static boolean filterRain(Biome biome, Float min, Float max) {
        return (min == null || min <= biome.getRainfall()) && (max == null || max >= biome.getRainfall());
    }

    private static boolean filterClass(Biome biome, String... names) {
        String className = biome.getClass().getName().toLowerCase();
        for (String name : names) {
            if (className.contains(name)) return true;
        }
        return false;
    }

    public final DelegatingConfig.ConfigPropertyBoolean enabled = DelegatingConfig.booleanProp(true);
    public final DelegatingConfig.ConfigPropertyBoolean nVidia;

    public final shaders shaders = category("shaders");
    public final blocks blocks = category("blocks");
    public final leaves leaves = category("leaves");
    public final shortGrass shortGrass = category("shortGrass");
    public final connectedGrass connectedGrass = category("connectedGrass");
    public final roundLogs roundLogs = category("roundLogs");
    public final cactus cactus = category("cactus");
    public final lilypad lilypad = category("lilypad");
    public final reed reed = category("reed");
    public final algae algae = category("algae");
    public final coral coral = category("coral");
    public final netherrack netherrack = category("netherrack");
    public final fallingLeaves fallingLeaves = category("fallingLeaves");
    public final risingSoul risingSoul = category("risingSoul");

    @SuppressWarnings("unchecked")
    private static <T> T category(String nested) {
        try {
            Class<?> cls = Class.forName("mods.betterfoliage.client.config.Config$" + nested);
            return (T) cls.getField("INSTANCE").get(null);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private Config() {
        super(BetterFoliageMod.MOD_ID, BetterFoliageMod.DOMAIN);
        String vendor = null;
        try {
            vendor = GL11.glGetString(GL11.GL_VENDOR);
        } catch (Throwable ignored) {
        }
        nVidia = DelegatingConfig.booleanProp(vendor != null && vendor.toLowerCase().contains("nvidia"));
    }

    public static class shaders {
        public static final shaders INSTANCE = new shaders();
        public final DelegatingConfig.ConfigPropertyLong leavesId =
            DelegatingConfig.longProp(1, 65535, (int) ShadersModIntegration.leavesDefaultBlockId);
        public final DelegatingConfig.ConfigPropertyLong grassId =
            DelegatingConfig.longProp(1, 65535, (int) ShadersModIntegration.grassDefaultBlockId);
    }

    public static class blocks {
        public static final blocks INSTANCE = new blocks();
        public final Matchers.ConfigurableBlockMatcher leavesClasses = new Matchers.ConfigurableBlockMatcher(BetterFoliageMod.DOMAIN, "leaves_blocks_default.cfg");
        public final Matchers.ModelTextureListConfigOption leavesModels = new Matchers.ModelTextureListConfigOption(BetterFoliageMod.DOMAIN, "leaves_models_default.cfg", 1);
        public final Matchers.ConfigurableBlockMatcher grassClasses = new Matchers.ConfigurableBlockMatcher(BetterFoliageMod.DOMAIN, "grass_blocks_default.cfg");
        public final Matchers.ModelTextureListConfigOption grassModels = new Matchers.ModelTextureListConfigOption(BetterFoliageMod.DOMAIN, "grass_models_default.cfg", 1);
        public final Matchers.ConfigurableBlockMatcher mycelium = new Matchers.ConfigurableBlockMatcher(BetterFoliageMod.DOMAIN, "mycelium_blocks_default.cfg");
        public final Matchers.ConfigurableBlockMatcher dirt = new Matchers.ConfigurableBlockMatcher(BetterFoliageMod.DOMAIN, "dirt_default.cfg");
        public final Matchers.ConfigurableBlockMatcher crops = new Matchers.ConfigurableBlockMatcher(BetterFoliageMod.DOMAIN, "crop_default.cfg");
        public final Matchers.ConfigurableBlockMatcher logClasses = new Matchers.ConfigurableBlockMatcher(BetterFoliageMod.DOMAIN, "log_blocks_default.cfg");
        public final Matchers.ModelTextureListConfigOption logModels = new Matchers.ModelTextureListConfigOption(BetterFoliageMod.DOMAIN, "log_models_default.cfg", 1);
        public final Matchers.ConfigurableBlockMatcher sand = new Matchers.ConfigurableBlockMatcher(BetterFoliageMod.DOMAIN, "sand_default.cfg");
        public final Matchers.ConfigurableBlockMatcher lilypad = new Matchers.ConfigurableBlockMatcher(BetterFoliageMod.DOMAIN, "lilypad_default.cfg");
        public final Matchers.ConfigurableBlockMatcher cactus = new Matchers.ConfigurableBlockMatcher(BetterFoliageMod.DOMAIN, "cactus_default.cfg");
        public final Matchers.ConfigurableBlockMatcher netherrack = new Matchers.ConfigurableBlockMatcher(BetterFoliageMod.DOMAIN, "netherrack_blocks_default.cfg");

        public final DelegatingConfig.ObsoleteConfigProperty leavesWhitelist = OBSOLETE;
        public final DelegatingConfig.ObsoleteConfigProperty leavesBlacklist = OBSOLETE;
        public final DelegatingConfig.ObsoleteConfigProperty grassWhitelist = OBSOLETE;
        public final DelegatingConfig.ObsoleteConfigProperty grassBlacklist = OBSOLETE;
        public final DelegatingConfig.ObsoleteConfigProperty logsWhitelist = OBSOLETE;
        public final DelegatingConfig.ObsoleteConfigProperty logsBlacklist = OBSOLETE;
    }

    public static class leaves {
        public static final leaves INSTANCE = new leaves();
        public final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public final DelegatingConfig.ConfigPropertyBoolean snowEnabled = DelegatingConfig.booleanProp(true);
        public final DelegatingConfig.ConfigPropertyDouble hOffset = DelegatingConfig.doubleProp(0.0, 0.4, 0.2).lang("hOffset");
        public final DelegatingConfig.ConfigPropertyDouble vOffset = DelegatingConfig.doubleProp(0.0, 0.4, 0.1).lang("vOffset");
        public final DelegatingConfig.ConfigPropertyDouble size = DelegatingConfig.doubleProp(0.75, 2.5, 1.4).lang("size");
        public final DelegatingConfig.ConfigPropertyBoolean dense = DelegatingConfig.booleanProp(false);
        public final DelegatingConfig.ConfigPropertyBoolean hideInternal = DelegatingConfig.booleanProp(true);
    }

    public static class shortGrass {
        public static final shortGrass INSTANCE = new shortGrass();
        public final DelegatingConfig.ConfigPropertyBoolean grassEnabled = DelegatingConfig.booleanProp(true);
        public final DelegatingConfig.ConfigPropertyBoolean myceliumEnabled = DelegatingConfig.booleanProp(true);
        public final DelegatingConfig.ConfigPropertyBoolean snowEnabled = DelegatingConfig.booleanProp(true);
        public final DelegatingConfig.ConfigPropertyDouble hOffset = DelegatingConfig.doubleProp(0.0, 0.4, 0.2).lang("hOffset");
        public final DelegatingConfig.ConfigPropertyDouble heightMin = DelegatingConfig.doubleProp(0.1, 2.5, 0.6).lang("heightMin");
        public final DelegatingConfig.ConfigPropertyDouble heightMax = DelegatingConfig.doubleProp(0.1, 2.5, 0.8).lang("heightMax");
        public final DelegatingConfig.ConfigPropertyDouble size = DelegatingConfig.doubleProp(0.5, 1.5, 1.0).lang("size");
        public final DelegatingConfig.ConfigPropertyInt population = DelegatingConfig.intProp(64, 64).lang("population");
        public final DelegatingConfig.ConfigPropertyBoolean useGenerated = DelegatingConfig.booleanProp(false);
        public final DelegatingConfig.ConfigPropertyBoolean shaderWind = DelegatingConfig.booleanProp(true).lang("shaderWind");
        public final DelegatingConfig.ConfigPropertyDouble saturationThreshold = DelegatingConfig.doubleProp(0.1);
    }

    public static class connectedGrass {
        public static final connectedGrass INSTANCE = new connectedGrass();
        public final DelegatingConfig.ConfigPropertyBoolean enabled = DelegatingConfig.booleanProp(true);
        public final DelegatingConfig.ConfigPropertyBoolean snowEnabled = DelegatingConfig.booleanProp(false);
    }

    public static class roundLogs {
        public static final roundLogs INSTANCE = new roundLogs();
        public final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public final DelegatingConfig.ConfigPropertyDouble radiusSmall = DelegatingConfig.doubleProp(0.0, 0.5, 0.25);
        public final DelegatingConfig.ConfigPropertyDouble radiusLarge = DelegatingConfig.doubleProp(0.0, 0.5, 0.44);
        public final DelegatingConfig.ConfigPropertyFloat dimming = DelegatingConfig.floatProp(0.7);
        public final DelegatingConfig.ConfigPropertyBoolean connectSolids = DelegatingConfig.booleanProp(false);
        public final DelegatingConfig.ConfigPropertyBoolean lenientConnect = DelegatingConfig.booleanProp(true);
        public final DelegatingConfig.ConfigPropertyBoolean connectPerpendicular = DelegatingConfig.booleanProp(true);
        public final DelegatingConfig.ConfigPropertyBoolean connectGrass = DelegatingConfig.booleanProp(true);
        public final DelegatingConfig.ConfigPropertyBoolean defaultY = DelegatingConfig.booleanProp(false);
        public final DelegatingConfig.ConfigPropertyDouble zProtection = DelegatingConfig.doubleProp(0.9, 1.0, 0.99);
    }

    public static class cactus {
        public static final cactus INSTANCE = new cactus();
        public final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public final DelegatingConfig.ConfigPropertyDouble size = DelegatingConfig.doubleProp(0.5, 1.5, 0.8).lang("size");
        public final DelegatingConfig.ConfigPropertyDouble sizeVariation = DelegatingConfig.doubleProp(0.0, 0.5, 0.1);
        public final DelegatingConfig.ConfigPropertyDouble hOffset = DelegatingConfig.doubleProp(0.0, 0.5, 0.1).lang("hOffset");
    }

    public static class lilypad {
        public static final lilypad INSTANCE = new lilypad();
        public final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public final DelegatingConfig.ConfigPropertyDouble hOffset = DelegatingConfig.doubleProp(0.0, 0.25, 0.1).lang("hOffset");
        public final DelegatingConfig.ConfigPropertyInt flowerChance = DelegatingConfig.intProp(0, 64, 16);
    }

    public static class reed {
        public static final reed INSTANCE = new reed();
        public final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public final DelegatingConfig.ConfigPropertyDouble hOffset = DelegatingConfig.doubleProp(0.0, 0.4, 0.2).lang("hOffset");
        public final DelegatingConfig.ConfigPropertyDouble heightMin = DelegatingConfig.doubleProp(1.5, 3.5, 1.7).lang("heightMin");
        public final DelegatingConfig.ConfigPropertyDouble heightMax = DelegatingConfig.doubleProp(1.5, 3.5, 2.2).lang("heightMax");
        public final DelegatingConfig.ConfigPropertyInt population = DelegatingConfig.intProp(64, 32).lang("population");
        public final DelegatingConfig.ConfigPropertyIntList biomes = biomeList(new Predicate<Biome>() {
            @Override
            public boolean test(Biome biome) {
                return filterTemp(biome, 0.4f, null) && filterRain(biome, 0.4f, null);
            }
        });
        public final DelegatingConfig.ConfigPropertyBoolean shaderWind = DelegatingConfig.booleanProp(true).lang("shaderWind");
    }

    public static class algae {
        public static final algae INSTANCE = new algae();
        public final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public final DelegatingConfig.ConfigPropertyDouble hOffset = DelegatingConfig.doubleProp(0.0, 0.25, 0.1).lang("hOffset");
        public final DelegatingConfig.ConfigPropertyDouble size = DelegatingConfig.doubleProp(0.5, 1.5, 1.0).lang("size");
        public final DelegatingConfig.ConfigPropertyDouble heightMin = DelegatingConfig.doubleProp(0.1, 1.5, 0.5).lang("heightMin");
        public final DelegatingConfig.ConfigPropertyDouble heightMax = DelegatingConfig.doubleProp(0.1, 1.5, 1.0).lang("heightMax");
        public final DelegatingConfig.ConfigPropertyInt population = DelegatingConfig.intProp(64, 48).lang("population");
        public final DelegatingConfig.ConfigPropertyIntList biomes = biomeList(new Predicate<Biome>() {
            @Override
            public boolean test(Biome biome) {
                return filterClass(biome, "river", "ocean");
            }
        });
        public final DelegatingConfig.ConfigPropertyBoolean shaderWind = DelegatingConfig.booleanProp(true).lang("shaderWind");
    }

    public static class coral {
        public static final coral INSTANCE = new coral();
        public final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public final DelegatingConfig.ConfigPropertyBoolean shallowWater = DelegatingConfig.booleanProp(false);
        public final DelegatingConfig.ConfigPropertyDouble hOffset = DelegatingConfig.doubleProp(0.0, 0.4, 0.2).lang("hOffset");
        public final DelegatingConfig.ConfigPropertyDouble vOffset = DelegatingConfig.doubleProp(0.0, 0.4, 0.1).lang("vOffset");
        public final DelegatingConfig.ConfigPropertyDouble size = DelegatingConfig.doubleProp(0.5, 1.5, 0.7).lang("size");
        public final DelegatingConfig.ConfigPropertyDouble crustSize = DelegatingConfig.doubleProp(0.5, 1.5, 1.4);
        public final DelegatingConfig.ConfigPropertyInt chance = DelegatingConfig.intProp(64, 32);
        public final DelegatingConfig.ConfigPropertyInt population = DelegatingConfig.intProp(64, 48).lang("population");
        public final DelegatingConfig.ConfigPropertyIntList biomes = biomeList(new Predicate<Biome>() {
            @Override
            public boolean test(Biome biome) {
                return filterClass(biome, "river", "ocean", "beach");
            }
        });
    }

    public static class netherrack {
        public static final netherrack INSTANCE = new netherrack();
        public final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public final DelegatingConfig.ConfigPropertyDouble hOffset = DelegatingConfig.doubleProp(0.0, 0.4, 0.2).lang("hOffset");
        public final DelegatingConfig.ConfigPropertyDouble heightMin = DelegatingConfig.doubleProp(0.1, 1.5, 0.6).lang("heightMin");
        public final DelegatingConfig.ConfigPropertyDouble heightMax = DelegatingConfig.doubleProp(0.1, 1.5, 0.8).lang("heightMax");
        public final DelegatingConfig.ConfigPropertyDouble size = DelegatingConfig.doubleProp(0.5, 1.5, 1.0).lang("size");
    }

    public static class fallingLeaves {
        public static final fallingLeaves INSTANCE = new fallingLeaves();
        public final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public final DelegatingConfig.ConfigPropertyDouble speed = DelegatingConfig.doubleProp(0.01, 0.15, 0.05);
        public final DelegatingConfig.ConfigPropertyDouble windStrength = DelegatingConfig.doubleProp(0.1, 2.0, 0.5);
        public final DelegatingConfig.ConfigPropertyDouble stormStrength = DelegatingConfig.doubleProp(0.1, 2.0, 0.8);
        public final DelegatingConfig.ConfigPropertyDouble size = DelegatingConfig.doubleProp(0.25, 1.5, 0.75).lang("size");
        public final DelegatingConfig.ConfigPropertyDouble chance = DelegatingConfig.doubleProp(0.001, 1.0, 0.05);
        public final DelegatingConfig.ConfigPropertyDouble perturb = DelegatingConfig.doubleProp(0.01, 1.0, 0.25);
        public final DelegatingConfig.ConfigPropertyDouble lifetime = DelegatingConfig.doubleProp(1.0, 15.0, 5.0);
        public final DelegatingConfig.ConfigPropertyBoolean opacityHack = DelegatingConfig.booleanProp(true);
    }

    public static class risingSoul {
        public static final risingSoul INSTANCE = new risingSoul();
        public final DelegatingConfig.ConfigPropertyBoolean enabled = featureEnable();
        public final DelegatingConfig.ConfigPropertyDouble chance = DelegatingConfig.doubleProp(0.001, 1.0, 0.02);
        public final DelegatingConfig.ConfigPropertyDouble perturb = DelegatingConfig.doubleProp(0.01, 0.25, 0.05);
        public final DelegatingConfig.ConfigPropertyDouble headSize = DelegatingConfig.doubleProp(0.25, 1.5, 1.0);
        public final DelegatingConfig.ConfigPropertyDouble trailSize = DelegatingConfig.doubleProp(0.25, 1.5, 0.75);
        public final DelegatingConfig.ConfigPropertyFloat opacity = DelegatingConfig.floatProp(0.05, 1.0, 0.5);
        public final DelegatingConfig.ConfigPropertyDouble sizeDecay = DelegatingConfig.doubleProp(0.5, 1.0, 0.97);
        public final DelegatingConfig.ConfigPropertyFloat opacityDecay = DelegatingConfig.floatProp(0.5, 1.0, 0.97);
        public final DelegatingConfig.ConfigPropertyDouble lifetime = DelegatingConfig.doubleProp(1.0, 15.0, 4.0);
        public final DelegatingConfig.ConfigPropertyInt trailLength = DelegatingConfig.intProp(2, 128, 48);
        public final DelegatingConfig.ConfigPropertyInt trailDensity = DelegatingConfig.intProp(1, 16, 3);
    }

    public final List<DelegatingConfig.ConfigPropertyBase> forceReloadOptions = Arrays.<DelegatingConfig.ConfigPropertyBase>asList(
        blocks.leavesClasses,
        blocks.leavesModels,
        blocks.grassClasses,
        blocks.grassModels,
        shortGrass.saturationThreshold
    );

    @Override
    public void onChange(ConfigChangedEvent.PostConfigChangedEvent event) {
        if (hasChanged(forceReloadOptions)) Minecraft.getMinecraft().refreshResources();
        else Minecraft.getMinecraft().renderGlobal.loadRenderers();
    }
}
