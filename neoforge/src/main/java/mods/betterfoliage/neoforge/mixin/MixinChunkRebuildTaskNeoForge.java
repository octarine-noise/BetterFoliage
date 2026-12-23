package mods.betterfoliage.neoforge.mixin;

import mods.betterfoliage.render.pipeline.Layers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/**
 * Adds the extra layers a block needs at the current position to the layers the chunk builder renders it in.
 */
@Mixin(SectionCompiler.class)
public class MixinChunkRebuildTaskNeoForge {

    private static final String getRenderTypes = "Lnet/minecraft/client/resources/model/BakedModel;getRenderTypes(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/util/RandomSource;Lnet/neoforged/neoforge/client/model/data/ModelData;)Lnet/neoforged/neoforge/client/ChunkRenderTypeSet;";

    @Redirect(method = "compile*", at = @At(value = "INVOKE", target = getRenderTypes))
    private ChunkRenderTypeSet onGetRenderTypes(BakedModel model, BlockState state, RandomSource random, ModelData modelData) {
        ChunkRenderTypeSet original = model.getRenderTypes(state, random, modelData);
        List<RenderType> extraLayers = Layers.getExtraLayers(state);
        if (extraLayers.isEmpty()) {
            return original;
        }
        return ChunkRenderTypeSet.union(original, ChunkRenderTypeSet.of(extraLayers));
    }
}
