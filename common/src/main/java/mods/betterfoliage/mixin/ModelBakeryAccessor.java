package mods.betterfoliage.mixin;

import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Map;

@Mixin(ModelBakery.class)
public interface ModelBakeryAccessor {

    @Invoker("getModel")
    UnbakedModel betterfoliage$getModel(ResourceLocation location);

    @Accessor("topLevelModels")
    Map<ModelResourceLocation, UnbakedModel> betterfoliage$getTopLevelModels();
}
