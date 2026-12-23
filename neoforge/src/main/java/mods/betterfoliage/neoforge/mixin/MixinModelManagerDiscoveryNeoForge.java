package mods.betterfoliage.neoforge.mixin;

import mods.betterfoliage.mixin.ResolvedModelsAccessor;
import mods.betterfoliage.resource.discovery.ModelDiscoveryBridge;
import net.minecraft.client.resources.model.BlockStateModelLoader;
import net.minecraft.client.resources.model.ClientItemInfoLoader;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

@Mixin(ModelManager.class)
public class MixinModelManagerDiscoveryNeoForge {

    @Inject(
            method = "discoverModelDependencies(Ljava/util/Map;Lnet/minecraft/client/resources/model/BlockStateModelLoader$LoadedModels;Lnet/minecraft/client/resources/model/ClientItemInfoLoader$LoadedClientInfos;Lnet/neoforged/neoforge/client/model/standalone/StandaloneModelLoader$LoadedModels;)Lnet/minecraft/client/resources/model/ModelManager$ResolvedModels;",
            at = @At("RETURN")
    )
    private static void betterfoliage$afterDiscover(
            Map<Identifier, UnbakedModel> models,
            BlockStateModelLoader.LoadedModels loadedModels,
            ClientItemInfoLoader.LoadedClientInfos loadedClientInfos,
            StandaloneModelLoader.LoadedModels standaloneModels,
            CallbackInfoReturnable<?> cir
    ) {
        ResolvedModelsAccessor resolved = (ResolvedModelsAccessor) cir.getReturnValue();
        ModelDiscoveryBridge.onModelsResolved(loadedModels.models(), resolved.betterfoliage$getMissing(), resolved.betterfoliage$getModels());
    }
}
