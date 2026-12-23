package mods.betterfoliage.render.pipeline;

import mods.betterfoliage.CommonRefs;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderData;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderTypeLookup;

import java.util.function.Predicate;

public final class Layers {

    public static final RenderType tufts = RenderType.cutout();
    public static final RenderType connectedGrass = RenderType.solid();
    public static final RenderType connectedDirt = RenderType.cutoutMipped();
    public static final RenderType coral = RenderType.cutoutMipped();

    private static final Predicate<RenderType> DEFAULT_LAYER_BEHAVIOUR = new Predicate<RenderType>() {
        @Override
        public boolean test(RenderType layer) {
            return layer == RenderType.solid();
        }
    };

    private Layers() {}

    public static Predicate<RenderType> getLayerPredicate(Block block) {
        return CommonRefs.RenderTypeLookup.INSTANCE.getBlockRenderChecks().getStatic()
                .get(block.delegate);
    }

    public static void setLayerPredicate(Block block, Predicate<RenderType> value) {
        CommonRefs.RenderTypeLookup.INSTANCE.getBlockRenderChecks().getStatic()
                .put(block.delegate, value);
    }

    public static void extendLayers(Block block) {
        Predicate<RenderType> original = getLayerPredicate(block);
        if (original == null) {
            original = DEFAULT_LAYER_BEHAVIOUR;
        }
        if (!(original instanceof WrappedLayerPredicate)) {
            setLayerPredicate(block, new WrappedLayerPredicate(original, new java.util.function.BiPredicate<RenderType, Predicate<RenderType>>() {
                @Override
                public boolean test(RenderType layer, Predicate<RenderType> orig) {
                    return orig.test(layer) || canSpecialRenderInLayer(layer);
                }
            }));
        }
    }

    /** @return true if the block renders in the given layer without Better Foliage */
    public static boolean isOriginalLayer(BlockState state, RenderType layer) {
        Predicate<RenderType> predicate = getLayerPredicate(state.getBlock());
        if (predicate instanceof WrappedLayerPredicate) {
            return ((WrappedLayerPredicate) predicate).original.test(layer);
        }
        return RenderTypeLookup.canRenderInLayer(state, layer);
    }

    private static boolean canSpecialRenderInLayer(RenderType layer) {
        Object data = RenderCtxBase.specialRenderData.get();
        if (data instanceof SpecialRenderData) {
            return ((SpecialRenderData) data).canRenderInLayer(layer);
        }
        return false;
    }

    public static class WrappedLayerPredicate implements Predicate<RenderType> {
        public final Predicate<RenderType> original;
        private final java.util.function.BiPredicate<RenderType, Predicate<RenderType>> func;

        public WrappedLayerPredicate(
                Predicate<RenderType> original,
                java.util.function.BiPredicate<RenderType, Predicate<RenderType>> func) {
            this.original = original;
            this.func = func;
        }

        @Override
        public boolean test(RenderType layer) {
            return func.test(layer, original);
        }
    }
}