package mods.betterfoliage.resource.discovery;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.model.HalfBaked.HalfBakedPartWrapper;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.model.SpecialRenderModels.WeightedModelWrapper;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.renderer.block.dispatch.WeightedVariants;
import net.minecraft.resources.Identifier;
import net.minecraft.util.random.Weighted;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class VanillaWrappers {

    private static final Logger DETAIL_LOGGER = BetterFoliageMod.detailLogger(WeightedUnbakedKey.class);

    private VanillaWrappers() {}

    public static class WeightedUnbakedKey implements BakingLifecycle.ModelBakingKey {
        public final Map<Identifier, BakingLifecycle.ModelBakingKey> replacements;

        public WeightedUnbakedKey(Map<Identifier, BakingLifecycle.ModelBakingKey> replacements) {
            this.replacements = replacements;
        }

        @Override
        public BlockStateModel bake(BakingLifecycle.ModelBakingContext ctx) {
            List<VariantWeight> variants = variantsOf(ctx.unbaked);
            if (variants.isEmpty()) {
                return BakingLifecycle.ModelBakingKey.super.bake(ctx);
            }
            List<WeightedModelWrapper.WeightedModel> bakedModels = new ArrayList<>();
            for (VariantWeight entry : variants) {
                BakingLifecycle.ModelBakingContext variantCtx = new BakingLifecycle.ModelBakingContext(
                        ctx.baker,
                        entry.variant.modelLocation(),
                        entry.variant.modelState().asModelState(),
                        ctx.logger,
                        new SingleVariant.Unbaked(entry.variant)
                );
                BakingLifecycle.ModelBakingKey replacement = replacements.get(entry.variant.modelLocation());
                BlockStateModel baked;
                if (replacement != null) {
                    ctx.logger.log(Level.INFO, "Baking replacement for variant "
                            + variantCtx.location + " -> " + replacement);
                    baked = replacement.bake(variantCtx);
                } else {
                    baked = variantCtx.getBaked();
                }
                if (baked instanceof SpecialRenderModel special) {
                    bakedModels.add(new WeightedModelWrapper.WeightedModel(special, entry.weight));
                } else {
                    BlockStateModelPart part = variantCtx.getBakedPart();
                    bakedModels.add(new WeightedModelWrapper.WeightedModel(new HalfBakedPartWrapper(part), entry.weight));
                }
            }

            if (bakedModels.isEmpty()) {
                return BakingLifecycle.ModelBakingKey.super.bake(ctx);
            }
            return new WeightedModelWrapper(bakedModels, bakedModels.get(0).model);
        }

        @Override
        public String toString() {
            return "[SpecialRenderVariantList, " + replacements.size() + " replacements]";
        }
    }

    private record VariantWeight(Variant variant, int weight) {}

    private static List<VariantWeight> variantsOf(BlockStateModel.Unbaked unbaked) {
        List<VariantWeight> result = new ArrayList<>();
        collect(unbaked, 1, result);
        return result;
    }

    private static void collect(BlockStateModel.Unbaked unbaked, int weight, List<VariantWeight> result) {
        if (unbaked instanceof SingleVariant.Unbaked single) {
            result.add(new VariantWeight(single.variant(), weight));
        } else if (unbaked instanceof WeightedVariants.Unbaked weighted) {
            for (Weighted<BlockStateModel.Unbaked> entry : weighted.entries().unwrap()) {
                collect(entry.value(), entry.weight(), result);
            }
        }
    }
}
