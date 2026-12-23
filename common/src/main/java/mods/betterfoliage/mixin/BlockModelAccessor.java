package mods.betterfoliage.mixin;

import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CuboidModel.class)
public interface BlockModelAccessor {

    @Accessor("parent")
    Identifier betterfoliage$getParentLocation();
}