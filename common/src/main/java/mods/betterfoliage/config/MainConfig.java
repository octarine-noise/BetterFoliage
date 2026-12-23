package mods.betterfoliage.config;

import net.minecraft.util.RandomSource;

public class MainConfig extends Delegate.DelegatingConfigGroup {

    public static MainConfig Config;

    public final Delegate.BooleanValue enabled;
    public final Delegate.BooleanValue nVidia;
    public final LeavesConfig leaves;
    public final ShortGrassConfig shortGrass;
    public final ConnectedGrassConfig connectedGrass;
    public final RoundLogConfig roundLogs;
    public final CactusConfig cactus;
    public final LilypadConfig lilypad;
    public final ReedConfig reed;
    public final AlgaeConfig algae;
    public final CoralConfig coral;
    public final NetherrackConfig netherrack;
    public final FallingLeavesConfig fallingLeaves;
    public final RisingSoulConfig risingSoul;

    public MainConfig() {
        this.enabled = defineBoolean("enabled", true, path -> "betterfoliage.global.enabled");
        this.nVidia = defineBoolean("nVidia", false, null);
        this.leaves = defineGroup("leaves", new LeavesConfig());
        this.shortGrass = defineGroup("shortGrass", new ShortGrassConfig());
        this.connectedGrass = defineGroup("connectedGrass", new ConnectedGrassConfig());
        this.roundLogs = defineGroup("roundLogs", new RoundLogConfig());
        this.cactus = defineGroup("cactus", new CactusConfig());
        this.lilypad = defineGroup("lilypad", new LilypadConfig());
        this.reed = defineGroup("reed", new ReedConfig());
        this.algae = defineGroup("algae", new AlgaeConfig());
        this.coral = defineGroup("coral", new CoralConfig());
        this.netherrack = defineGroup("netherrack", new NetherrackConfig());
        this.fallingLeaves = defineGroup("fallingLeaves", new FallingLeavesConfig());
        this.risingSoul = defineGroup("risingSoul", new RisingSoulConfig());
    }

    public static abstract class PopulationConfigGroup extends Delegate.DelegatingConfigGroup {
        public abstract boolean isEnabled();

        public abstract int getPopulation();

        public boolean enabled(RandomSource random) {
            return random.nextInt(64) < getPopulation() && isEnabled();
        }
    }

    public static class LeavesConfig extends Delegate.DelegatingConfigGroup {
        public final Delegate.BooleanValue enabled;
        public final Delegate.BooleanValue snowEnabled;
        public final Delegate.DoubleValue hOffset;
        public final Delegate.DoubleValue vOffset;
        public final Delegate.DoubleValue size;
        public final Delegate.BooleanValue dense;
        public final Delegate.BooleanValue hideInternal;
        public final Delegate.DoubleValue saturationThreshold;

        public LeavesConfig() {
            this.enabled = defineBoolean("enabled", true, Delegate.RECURRING);
            this.snowEnabled = defineBoolean("snowEnabled", true, null);
            this.hOffset = defineDouble("hOffset", 0.2, 0.0, 0.4, Delegate.RECURRING);
            this.vOffset = defineDouble("vOffset", 0.1, 0.0, 0.4, Delegate.RECURRING);
            this.size = defineDouble("size", 1.4, 0.75, 2.5, Delegate.RECURRING);
            this.dense = defineBoolean("dense", false, null);
            this.hideInternal = defineBoolean("hideInternal", true, null);
            this.saturationThreshold = defineDouble("saturationThreshold", 0.1, 0.0, 1.0, Delegate.RECURRING);
        }
    }

    public static class ShortGrassConfig extends PopulationConfigGroup {
        public final Delegate.BooleanValue enabled;
        public final Delegate.BooleanValue grassEnabled;
        public final Delegate.BooleanValue myceliumEnabled;
        public final Delegate.BooleanValue snowEnabled;
        public final Delegate.DoubleValue hOffset;
        public final Delegate.DoubleValue heightMin;
        public final Delegate.DoubleValue heightMax;
        public final Delegate.DoubleValue size;
        public final Delegate.IntValue population;
        public final Delegate.BooleanValue useGenerated;
        public final Delegate.BooleanValue shaderWind;
        public final Delegate.DoubleValue saturationThreshold;

        public ShortGrassConfig() {
            this.enabled = defineBoolean("enabled", true, Delegate.RECURRING);
            this.grassEnabled = defineBoolean("grassEnabled", true, null);
            this.myceliumEnabled = defineBoolean("myceliumEnabled", true, null);
            this.snowEnabled = defineBoolean("snowEnabled", true, null);
            this.hOffset = defineDouble("hOffset", 0.2, 0.0, 0.4, Delegate.RECURRING);
            this.heightMin = defineDouble("heightMin", 0.6, 0.1, 2.5, Delegate.RECURRING);
            this.heightMax = defineDouble("heightMax", 0.8, 0.1, 2.5, Delegate.RECURRING);
            this.size = defineDouble("size", 1.0, 0.5, 1.5, Delegate.RECURRING);
            this.population = defineInt("population", 64, 0, 64, Delegate.RECURRING);
            this.useGenerated = defineBoolean("useGenerated", false, null);
            this.shaderWind = defineBoolean("shaderWind", true, Delegate.RECURRING);
            this.saturationThreshold = defineDouble("saturationThreshold", 0.1, 0.0, 1.0, Delegate.RECURRING);
        }

        @Override
        public boolean isEnabled() {
            return enabled.get();
        }

        @Override
        public int getPopulation() {
            return population.get();
        }
    }

    public static class ConnectedGrassConfig extends Delegate.DelegatingConfigGroup {
        public final Delegate.BooleanValue enabled;
        public final Delegate.BooleanValue snowEnabled;

        public ConnectedGrassConfig() {
            this.enabled = defineBoolean("enabled", true, null);
            this.snowEnabled = defineBoolean("snowEnabled", false, null);
        }
    }

    public static class RoundLogConfig extends Delegate.DelegatingConfigGroup {
        public final Delegate.BooleanValue enabled;
        public final Delegate.BooleanValue plantsOnly;
        public final Delegate.DoubleValue radiusSmall;
        public final Delegate.DoubleValue radiusLarge;
        public final Delegate.DoubleValue dimming;
        public final Delegate.BooleanValue connectSolids;
        public final Delegate.BooleanValue lenientConnect;
        public final Delegate.BooleanValue connectPerpendicular;
        public final Delegate.BooleanValue connectGrass;
        public final Delegate.BooleanValue defaultY;
        public final Delegate.DoubleValue zProtection;

        public RoundLogConfig() {
            this.enabled = defineBoolean("enabled", true, Delegate.RECURRING);
            this.plantsOnly = defineBoolean("plantsOnly", true, null);
            this.radiusSmall = defineDouble("radiusSmall", 0.25, 0.0, 0.5, null);
            this.radiusLarge = defineDouble("radiusLarge", 0.44, 0.0, 0.5, null);
            this.dimming = defineDouble("dimming", 0.7, 0.0, 1.0, null);
            this.connectSolids = defineBoolean("connectSolids", false, null);
            this.lenientConnect = defineBoolean("lenientConnect", true, null);
            this.connectPerpendicular = defineBoolean("connectPerpendicular", true, null);
            this.connectGrass = defineBoolean("connectGrass", true, null);
            this.defaultY = defineBoolean("defaultY", false, null);
            this.zProtection = defineDouble("zProtection", 0.99, 0.9, 1.0, null);
        }
    }

    public static class CactusConfig extends Delegate.DelegatingConfigGroup {
        public final Delegate.BooleanValue enabled;
        public final Delegate.DoubleValue size;
        public final Delegate.DoubleValue sizeVariation;
        public final Delegate.DoubleValue hOffset;

        public CactusConfig() {
            this.enabled = defineBoolean("enabled", true, Delegate.RECURRING);
            this.size = defineDouble("size", 0.8, 0.5, 1.5, Delegate.RECURRING);
            this.sizeVariation = defineDouble("sizeVariation", 0.1, 0.0, 0.5, null);
            this.hOffset = defineDouble("hOffset", 0.1, 0.0, 0.5, Delegate.RECURRING);
        }
    }

    public static class LilypadConfig extends PopulationConfigGroup {
        public final Delegate.BooleanValue enabled;
        public final Delegate.DoubleValue hOffset;
        public final Delegate.IntValue population;
        public final Delegate.BooleanValue shaderWind;

        public LilypadConfig() {
            this.enabled = defineBoolean("enabled", true, Delegate.RECURRING);
            this.hOffset = defineDouble("hOffset", 0.1, 0.0, 0.25, Delegate.RECURRING);
            this.population = defineInt("population", 16, 0, 64, Delegate.RECURRING);
            this.shaderWind = defineBoolean("shaderWind", true, Delegate.RECURRING);
        }

        @Override
        public boolean isEnabled() {
            return enabled.get();
        }

        @Override
        public int getPopulation() {
            return population.get();
        }
    }

    public static class ReedConfig extends PopulationConfigGroup {
        public final Delegate.BooleanValue enabled;
        public final Delegate.DoubleValue hOffset;
        public final Delegate.DoubleValue heightMin;
        public final Delegate.DoubleValue heightMax;
        public final Delegate.IntValue population;
        public final Delegate.DoubleValue minBiomeTemp;
        public final Delegate.DoubleValue minBiomeRainfall;
        public final Delegate.BooleanValue shaderWind;

        public ReedConfig() {
            this.enabled = defineBoolean("enabled", true, Delegate.RECURRING);
            this.hOffset = defineDouble("hOffset", 0.2, 0.0, 0.4, Delegate.RECURRING);
            this.heightMin = defineDouble("heightMin", 1.7, 1.5, 3.5, Delegate.RECURRING);
            this.heightMax = defineDouble("heightMax", 2.2, 1.5, 3.5, Delegate.RECURRING);
            this.population = defineInt("population", 32, 0, 64, Delegate.RECURRING);
            this.minBiomeTemp = defineDouble("minBiomeTemp", 0.4, 0.0, 1.0, null);
            this.minBiomeRainfall = defineDouble("minBiomeRainfall", 0.4, 0.0, 1.0, null);
            this.shaderWind = defineBoolean("shaderWind", true, Delegate.RECURRING);
        }

        @Override
        public boolean isEnabled() {
            return enabled.get();
        }

        @Override
        public int getPopulation() {
            return population.get();
        }
    }

    public static class AlgaeConfig extends PopulationConfigGroup {
        public final Delegate.BooleanValue enabled;
        public final Delegate.DoubleValue hOffset;
        public final Delegate.DoubleValue size;
        public final Delegate.DoubleValue heightMin;
        public final Delegate.DoubleValue heightMax;
        public final Delegate.IntValue population;
        public final Delegate.BooleanValue shaderWind;

        public AlgaeConfig() {
            this.enabled = defineBoolean("enabled", true, Delegate.RECURRING);
            this.hOffset = defineDouble("hOffset", 0.1, 0.0, 0.25, Delegate.RECURRING);
            this.size = defineDouble("size", 1.0, 0.5, 1.5, Delegate.RECURRING);
            this.heightMin = defineDouble("heightMin", 0.5, 0.1, 1.5, Delegate.RECURRING);
            this.heightMax = defineDouble("heightMax", 1.0, 0.1, 1.5, Delegate.RECURRING);
            this.population = defineInt("population", 48, 0, 64, Delegate.RECURRING);
            this.shaderWind = defineBoolean("shaderWind", true, Delegate.RECURRING);
        }

        @Override
        public boolean isEnabled() {
            return enabled.get();
        }

        @Override
        public int getPopulation() {
            return population.get();
        }
    }

    public static class CoralConfig extends PopulationConfigGroup {
        public final Delegate.BooleanValue enabled;
        public final Delegate.BooleanValue shallowWater;
        public final Delegate.DoubleValue hOffset;
        public final Delegate.DoubleValue vOffset;
        public final Delegate.DoubleValue size;
        public final Delegate.DoubleValue crustSize;
        public final Delegate.IntValue chance;
        public final Delegate.IntValue population;

        public CoralConfig() {
            this.enabled = defineBoolean("enabled", true, Delegate.RECURRING);
            this.shallowWater = defineBoolean("shallowWater", false, null);
            this.hOffset = defineDouble("hOffset", 0.2, 0.0, 0.4, Delegate.RECURRING);
            this.vOffset = defineDouble("vOffset", 0.1, 0.0, 0.4, Delegate.RECURRING);
            this.size = defineDouble("size", 0.7, 0.5, 1.5, Delegate.RECURRING);
            this.crustSize = defineDouble("crustSize", 1.4, 0.5, 1.5, null);
            this.chance = defineInt("chance", 32, 0, 64, null);
            this.population = defineInt("population", 48, 0, 64, Delegate.RECURRING);
        }

        @Override
        public boolean isEnabled() {
            return enabled.get();
        }

        @Override
        public int getPopulation() {
            return population.get();
        }
    }

    public static class NetherrackConfig extends Delegate.DelegatingConfigGroup {
        public final Delegate.BooleanValue enabled;
        public final Delegate.DoubleValue hOffset;
        public final Delegate.DoubleValue heightMin;
        public final Delegate.DoubleValue heightMax;
        public final Delegate.DoubleValue size;

        public NetherrackConfig() {
            this.enabled = defineBoolean("enabled", true, Delegate.RECURRING);
            this.hOffset = defineDouble("hOffset", 0.2, 0.0, 0.4, Delegate.RECURRING);
            this.heightMin = defineDouble("heightMin", 0.6, 0.1, 1.5, Delegate.RECURRING);
            this.heightMax = defineDouble("heightMax", 0.8, 0.1, 1.5, Delegate.RECURRING);
            this.size = defineDouble("size", 1.0, 0.5, 1.5, Delegate.RECURRING);
        }
    }

    public static class FallingLeavesConfig extends Delegate.DelegatingConfigGroup {
        public final Delegate.BooleanValue enabled;
        public final Delegate.DoubleValue speed;
        public final Delegate.DoubleValue windStrength;
        public final Delegate.DoubleValue stormStrength;
        public final Delegate.DoubleValue size;
        public final Delegate.DoubleValue chance;
        public final Delegate.DoubleValue perturb;
        public final Delegate.DoubleValue lifetime;
        public final Delegate.BooleanValue opacityHack;

        public FallingLeavesConfig() {
            this.enabled = defineBoolean("enabled", true, Delegate.RECURRING);
            this.speed = defineDouble("speed", 0.05, 0.01, 0.15, null);
            this.windStrength = defineDouble("windStrength", 0.5, 0.1, 2.0, null);
            this.stormStrength = defineDouble("stormStrength", 0.8, 0.1, 2.0, null);
            this.size = defineDouble("size", 0.75, 0.25, 1.5, Delegate.RECURRING);
            this.chance = defineDouble("chance", 0.02, 0.001, 1.0, null);
            this.perturb = defineDouble("perturb", 0.25, 0.01, 1.0, null);
            this.lifetime = defineDouble("lifetime", 5.0, 1.0, 15.0, null);
            this.opacityHack = defineBoolean("opacityHack", true, null);
        }
    }

    public static class RisingSoulConfig extends Delegate.DelegatingConfigGroup {
        public final Delegate.BooleanValue enabled;
        public final Delegate.DoubleValue chance;
        public final Delegate.DoubleValue perturb;
        public final Delegate.DoubleValue headSize;
        public final Delegate.DoubleValue trailSize;
        public final Delegate.DoubleValue opacity;
        public final Delegate.DoubleValue sizeDecay;
        public final Delegate.DoubleValue opacityDecay;
        public final Delegate.DoubleValue lifetime;
        public final Delegate.IntValue trailLength;
        public final Delegate.IntValue trailDensity;

        public RisingSoulConfig() {
            this.enabled = defineBoolean("enabled", true, Delegate.RECURRING);
            this.chance = defineDouble("chance", 0.02, 0.001, 1.0, null);
            this.perturb = defineDouble("perturb", 0.05, 0.01, 0.25, null);
            this.headSize = defineDouble("headSize", 1.0, 0.25, 1.5, null);
            this.trailSize = defineDouble("trailSize", 0.75, 0.25, 1.5, null);
            this.opacity = defineDouble("opacity", 0.5, 0.05, 1.0, null);
            this.sizeDecay = defineDouble("sizeDecay", 0.97, 0.5, 1.0, null);
            this.opacityDecay = defineDouble("opacityDecay", 0.97, 0.5, 1.0, null);
            this.lifetime = defineDouble("lifetime", 4.0, 1.0, 15.0, null);
            this.trailLength = defineInt("trailLength", 48, 2, 128, null);
            this.trailDensity = defineInt("trailDensity", 3, 1, 16, null);
        }
    }
}