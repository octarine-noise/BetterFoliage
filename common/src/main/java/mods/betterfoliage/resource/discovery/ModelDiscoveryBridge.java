package mods.betterfoliage.resource.discovery;

import mods.betterfoliage.BetterFoliageMod;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

/**
 * Starts Better Foliage model discovery as soon as block models are resolved.
 * On 1.21.11 the real {@link ModelBakery} is constructed only after atlas stitching,
 * and stitching waits for this discovery, so discovery cannot wait for that constructor.
 */
public final class ModelDiscoveryBridge {

    private ModelDiscoveryBridge() {
    }

    public static void onModelsResolved(
            Map<BlockState, BlockStateModel.UnbakedRoot> blockStateModels,
            ResolvedModel missingModel,
            Map<Identifier, ResolvedModel> resolvedModels
    ) {
        ModelBakery bakery = new ModelBakery(null, null, null, blockStateModels, Map.of(), resolvedModels, missingModel);
        BetterFoliageMod.bus.post(new BakingLifecycle.ModelDefinitionsLoadedEvent(bakery));
    }
}
