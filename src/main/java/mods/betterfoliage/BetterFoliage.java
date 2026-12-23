package mods.betterfoliage;

import mods.betterfoliage.chunk.Overlay.ChunkOverlayManager;
import mods.betterfoliage.config.BlockConfig;
import mods.betterfoliage.render.block.vanilla.Cactus;
import mods.betterfoliage.render.block.vanilla.Dirt;
import mods.betterfoliage.render.block.vanilla.Grass;
import mods.betterfoliage.render.block.vanilla.Leaf;
import mods.betterfoliage.render.block.vanilla.Lilypad;
import mods.betterfoliage.render.block.vanilla.Mycelium;
import mods.betterfoliage.render.block.vanilla.Netherrack;
import mods.betterfoliage.render.block.vanilla.RoundLog;
import mods.betterfoliage.render.block.vanilla.Sand;
import mods.betterfoliage.render.particle.FallingLeaves;
import mods.betterfoliage.render.particle.LeafParticleRegistry;
import mods.betterfoliage.resource.discovery.BakingLifecycle.BakeWrapperManager;
import mods.betterfoliage.resource.discovery.BlockTypeCache;
import mods.betterfoliage.resource.discovery.RuleBasedDiscovery;
import mods.betterfoliage.resource.generated.ResourceGeneration.GeneratedTexturePack;
import mods.betterfoliage.util.Misc;
import mods.betterfoliage.util.Resources;

public final class BetterFoliage {

    private BetterFoliage() {
    }

    public static final GeneratedTexturePack generatedPack =
            new GeneratedTexturePack("bf_gen", "Better Foliage generated assets");

    public static BlockTypeCache blockTypes = new BlockTypeCache();

    public static final BlockConfig blockConfig = new BlockConfig();

    public static final RuleBasedDiscovery standardModelSupport = createStandardModelSupport();

    public static final BakeWrapperManager modelManager = createModelManager();

    private static RuleBasedDiscovery createStandardModelSupport() {
        RuleBasedDiscovery discovery = new RuleBasedDiscovery();
        discovery.discoverers.put("cactus", Cactus.StandardCactusDiscovery.INSTANCE);
        discovery.discoverers.put("dirt", Dirt.StandardDirtDiscovery.INSTANCE);
        discovery.discoverers.put("grass", Grass.StandardGrassDiscovery.INSTANCE);
        discovery.discoverers.put("leaf", Leaf.StandardLeafDiscovery.INSTANCE);
        discovery.discoverers.put("lilypad", Lilypad.StandardLilypadDiscovery.INSTANCE);
        discovery.discoverers.put("mycelium", Mycelium.StandardMyceliumDiscovery.INSTANCE);
        discovery.discoverers.put("netherrack", Netherrack.StandardNetherrackDiscovery.INSTANCE);
        discovery.discoverers.put("round-log", RoundLog.StandardRoundLogDiscovery.INSTANCE);
        discovery.discoverers.put("sand", Sand.StandardSandDiscovery.INSTANCE);
        return discovery;
    }

    private static BakeWrapperManager createModelManager() {
        BakeWrapperManager manager = new BakeWrapperManager();
        manager.discoverers.add(standardModelSupport);
        return manager;
    }

    public static void init() {
        BetterFoliageMod.bus.register(modelManager);
        BetterFoliageMod.bus.register(LeafParticleRegistry.INSTANCE);
        Resources.getResourceManager().registerReloadListener(LeafParticleRegistry.INSTANCE);

        ChunkOverlayManager.INSTANCE.layers.add(RoundLog.RoundLogOverlayLayer.INSTANCE);

        forceClassInit("mods.betterfoliage.render.lighting.AoSideHelper");
        ChunkOverlayManager.INSTANCE.getClass();
        FallingLeaves.LeafWindTracker.INSTANCE.getClass();
        forceClassInit("mods.betterfoliage.render.block.vanilla.Leaf$StandardLeafModel");
        forceClassInit("mods.betterfoliage.render.block.vanilla.Grass$StandardGrassModel");
        forceClassInit("mods.betterfoliage.render.block.vanilla.Dirt$StandardDirtModel");
        forceClassInit("mods.betterfoliage.render.block.vanilla.Mycelium$StandardMyceliumModel");
        forceClassInit("mods.betterfoliage.render.block.vanilla.Sand$StandardSandModel");
        forceClassInit("mods.betterfoliage.render.block.vanilla.Lilypad$StandardLilypadModel");
        forceClassInit("mods.betterfoliage.render.block.vanilla.Cactus$StandardCactusModel");
        forceClassInit("mods.betterfoliage.render.block.vanilla.Netherrack$StandardNetherrackModel");
        forceClassInit("mods.betterfoliage.render.block.vanilla.RoundLog$StandardRoundLogModel");
        forceClassInit("mods.betterfoliage.render.particle.RisingSouls$RisingSoulParticle");
        forceClassInit("mods.betterfoliage.integration.ShadersModIntegration");
    }

    private static void forceClassInit(String binaryName) {
        Misc.tryDefault(null, () -> {
            Class.forName(binaryName);
            return null;
        });
    }
}