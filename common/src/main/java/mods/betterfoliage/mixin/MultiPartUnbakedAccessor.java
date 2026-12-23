package mods.betterfoliage.mixin;

import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.block.model.multipart.MultiPartModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(MultiPartModel.Unbaked.class)
public interface MultiPartUnbakedAccessor {

    @Accessor("selectors")
    List<MultiPartModel.Selector<BlockStateModel.Unbaked>> betterfoliage$getSelectors();
}