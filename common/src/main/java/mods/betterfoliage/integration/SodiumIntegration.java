package mods.betterfoliage.integration;

import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.render.pipeline.RenderCtxVanilla;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Renders Better Foliage models in the Sodium chunk builder, on both Fabric and NeoForge.
 */
public final class SodiumIntegration {

    public static final float[] FULL_BRIGHTNESS = {1.0f, 1.0f, 1.0f, 1.0f};

    private static final ThreadLocal<SodiumQuadOutput> OUTPUT = ThreadLocal.withInitial(SodiumQuadOutput::new);

    private SodiumIntegration() {}

    public static void init() {
        if (IrisIntegration.isAvailable()) {
            ShadersModIntegration.chunkRenderAs = (output, renderAsState, actualState, func) -> IrisIntegration.renderAs(
                    output instanceof SodiumQuadOutput sodium ? sodium.getRenderer() : null,
                    renderAsState, actualState, func
            );
        }
    }

    public static boolean renderModel(
            SodiumBlockRendererExt renderer,
            BlockAndTintGetter world,
            BlockStateModel bakedModel,
            BlockState state,
            BlockPos pos,
            BlockPos origin,
            boolean cutoutLeaves
    ) {
        if (!(bakedModel instanceof SpecialRenderModel model)) {
            return false;
        }
        Vec3 offset = state.getOffset(pos);
        renderer.betterfoliage$setPosOffset(
                (float) (origin.getX() + offset.x),
                (float) (origin.getY() + offset.y),
                (float) (origin.getZ() + offset.z)
        );
        SodiumQuadOutput output = OUTPUT.get();
        output.begin(renderer, ModelBlockRenderer.forceOpaque(cutoutLeaves, state));
        try {
            RenderCtxVanilla.render(model, world, state, pos, output, 0.0f, 0.0f, 0.0f);
        } finally {
            output.end();
        }
        return true;
    }
}
