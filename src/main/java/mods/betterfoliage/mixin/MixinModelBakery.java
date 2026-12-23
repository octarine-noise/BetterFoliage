package mods.betterfoliage.mixin;

import mods.betterfoliage.BetterFoliage;
import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.event.ModelBakeEvent;
import mods.betterfoliage.resource.discovery.BakingLifecycle;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.renderer.texture.AtlasSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Function;

@Mixin(ModelBakery.class)
abstract public class MixinModelBakery {

    private static final String profilerSection = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V";
    private static final String bake = "Lnet/minecraft/client/resources/model/ModelBakery;bake(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/client/resources/model/ModelState;)Lnet/minecraft/client/resources/model/BakedModel;";
    private static final String bakeModel = "Lnet/minecraft/client/resources/model/UnbakedModel;bake(Lnet/minecraft/client/resources/model/ModelBakery;Ljava/util/function/Function;Lnet/minecraft/client/resources/model/ModelState;Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/resources/model/BakedModel;";

    /** Right before the textures of all loaded models are collected */
    @Inject(method = "<init>", at = @At(value = "INVOKE", target = profilerSection, ordinal = 4))
    void onBeforeTextures(ResourceManager resourceManager, BlockColors blockColors, ProfilerFiller profiler, int maxMipmapLevel, CallbackInfo ci) {
        profiler.popPush("betterfoliage");
        BetterFoliageMod.bus.post(new BakingLifecycle.ModelDefinitionsLoadedEvent(ModelBakery.class.cast(this)));
    }

    @Redirect(method = bake, at = @At(value = "INVOKE", target = bakeModel))
    BakedModel onBakeModel(
            UnbakedModel unbaked,
            ModelBakery bakery,
            Function<Material, TextureAtlasSprite> spriteGetter,
            ModelState transform,
            ResourceLocation locationIn
    ) {
        return BetterFoliage.modelManager.onBake(unbaked, bakery, spriteGetter, transform, locationIn);
    }

    @Inject(method = "uploadTextures", at = @At("RETURN"))
    void onModelsBaked(TextureManager textureManager, ProfilerFiller profiler, CallbackInfoReturnable<AtlasSet> cir) {
        BetterFoliageMod.bus.post(new ModelBakeEvent(ModelBakery.class.cast(this)));
    }
}
