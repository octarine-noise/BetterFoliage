package mods.betterfoliage.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.render.pipeline.RenderCtxVanilla;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Renders Better Foliage models during chunk compilation. Also covers Fabric's and NeoForge's compile paths,
 * which keep this call.
 */
@Mixin(SectionCompiler.class)
public class MixinSectionCompiler {

    @WrapOperation(
            // NeoForge has a second "compile" overload that does the actual work
            method = "compile*",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/block/ModelBlockRenderer;tesselateBlock(Lnet/minecraft/client/renderer/block/BlockQuadOutput;FFFLnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/client/renderer/block/dispatch/BlockStateModel;J)V"
            )
    )
    private void betterfoliage$tesselateBlock(
            ModelBlockRenderer renderer,
            BlockQuadOutput output,
            float x, float y, float z,
            BlockAndTintGetter level,
            BlockPos pos,
            BlockState state,
            BlockStateModel model,
            long seed,
            Operation<Void> original
    ) {
        if (model instanceof SpecialRenderModel special) {
            Vec3 offset = state.getOffset(pos);
            RenderCtxVanilla.render(special, level, state, pos, output,
                    x + (float) offset.x, y + (float) offset.y, z + (float) offset.z);
        } else {
            original.call(renderer, output, x, y, z, level, pos, state, model, seed);
        }
    }
}
