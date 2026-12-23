package mods.betterfoliage.resource.discovery;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.model.HalfBaked.HalfBakedSimpleModelWrapper;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.model.SpecialRenderModels.WeightedModelWrapper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.client.renderer.block.model.MultiVariant;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class VanillaWrappers {

    private static final Logger DETAIL_LOGGER = BetterFoliageMod.detailLogger(WeightedUnbakedKey.class);

    private VanillaWrappers() {}

    public static class WeightedUnbakedKey implements BakingLifecycle.ModelBakingKey {
        public final Map<ResourceLocation, BakingLifecycle.ModelBakingKey> replacements;

        public WeightedUnbakedKey(Map<ResourceLocation, BakingLifecycle.ModelBakingKey> replacements) {
            this.replacements = replacements;
        }

        @Override
        public BakedModel bake(BakingLifecycle.ModelBakingContext ctx) {
            net.minecraft.client.resources.model.UnbakedModel unbaked = ctx.getUnbaked();
            if (!(unbaked instanceof MultiVariant)) {
                return BakingLifecycle.ModelBakingKey.super.bake(ctx);
            }
            MultiVariant variantList = (MultiVariant) unbaked;
            List<mods.betterfoliage.util.Collections.Pair<net.minecraft.client.renderer.block.model.Variant, SpecialRenderModel>> bakedModels = new ArrayList<>();

            for (net.minecraft.client.renderer.block.model.Variant variant : variantList.getVariants()) {
                BakingLifecycle.ModelBakingContext variantCtx = ctx.copy(
                        ctx.bakery,
                        ctx.spriteGetter,
                        variant.getModelLocation(),
                        variant,
                        ctx.logger
                );
                BakingLifecycle.ModelBakingKey replacement = replacements.get(variant.getModelLocation());
                BakedModel baked;
                if (replacement != null) {
                    ctx.logger.log(Level.INFO, "Baking replacement for variant ["
                            + variantCtx.getUnbaked().getClass().getSimpleName() + "] " + variantCtx.location
                            + " -> " + replacement);
                    baked = replacement.bake(variantCtx);
                } else {
                    baked = variantCtx.getBaked();
                }
                if (baked instanceof SpecialRenderModel) {
                    bakedModels.add(mods.betterfoliage.util.Collections.Pair.of(variant, (SpecialRenderModel) baked));
                } else if (baked instanceof SimpleBakedModel) {
                    bakedModels.add(mods.betterfoliage.util.Collections.Pair.of(
                            variant,
                            new HalfBakedSimpleModelWrapper((SimpleBakedModel) baked)
                    ));
                }
            }

            if (bakedModels.isEmpty()) {
                return BakingLifecycle.ModelBakingKey.super.bake(ctx);
            }

            if (bakedModels.size() < variantList.getVariants().size()) {
                DETAIL_LOGGER.log(
                        Level.WARN,
                        "Dropped " + (variantList.getVariants().size() - bakedModels.size())
                                + " variants from model " + ctx.location
                );
            }
            List<WeightedModelWrapper.WeightedModel> weightedSpecials = new ArrayList<>();
            for (mods.betterfoliage.util.Collections.Pair<net.minecraft.client.renderer.block.model.Variant, SpecialRenderModel> entry : bakedModels) {
                weightedSpecials.add(new WeightedModelWrapper.WeightedModel(entry.second, entry.first.getWeight()));
            }
            return new WeightedModelWrapper(weightedSpecials, weightedSpecials.get(0).model);
        }

        @Override
        public String toString() {
            return "[SpecialRenderVariantList, " + replacements.size() + " replacements]";
        }
    }
}