package mods.betterfoliage.mixin;

import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(ModelBakery.class)
public interface ModelBakeryAccessor {

    @Accessor("resolvedModels")
    Map<Identifier, ResolvedModel> betterfoliage$getResolvedModels();

    @Accessor("unbakedBlockStateModels")
    Map<BlockState, BlockStateModel.UnbakedRoot> betterfoliage$getUnbakedBlockStateModels();
}