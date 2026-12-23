package mods.betterfoliage.mixin;

import net.minecraft.client.renderer.block.model.BlockStateModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BlockStateModel.SimpleCachedUnbakedRoot.class)
public interface SimpleCachedUnbakedRootAccessor {

    @Accessor("contents")
    BlockStateModel.Unbaked betterfoliage$getContents();
}
