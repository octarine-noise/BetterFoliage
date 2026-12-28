package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.integration.ShadersModIntegration;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.OffsetBlockAccess;
import mods.octarinecore.common.Geometry;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.concurrent.Callable;
import java.util.function.Predicate;

@SideOnly(Side.CLIENT)
public class RenderConnectedGrass extends AbstractBlockRenderingHandler {

    public RenderConnectedGrass() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        return Config.INSTANCE.enabled.get() && Config.INSTANCE.connectedGrass.enabled.get()
            && Utils.isDirt(ctx.block())
            && Utils.isGrass(ctx.block(Utils.up1))
            && (Config.INSTANCE.connectedGrass.snowEnabled.get() || !Utils.isSnow(ctx.blockState(Utils.up2)));
    }

    @Override
    public boolean render(final BlockContext ctx, final BlockRendererDispatcher dispatcher, final BufferBuilder renderer, final BlockRenderLayer layer) {
        boolean allOpaque = true;
        for (EnumFacing facing : Geometry.forgeDirsHorizontal) {
            if (!ctx.blockState(Geometry.offset(facing)).isOpaqueCube()) {
                allOpaque = false;
                break;
            }
        }
        if (allOpaque) {
            if (Utils.isCutout(layer)) return false;
            return renderWorldBlockBase(ctx, dispatcher, renderer, layer);
        }

        if (ctx.isSurroundedBy(new Predicate<IBlockState>() {
            @Override
            public boolean test(IBlockState state) {
                return state.isOpaqueCube();
            }
        })) return false;

        // Grass models only draw in the cutout layer. Dirt is forced onto that layer
        // when connected grass is enabled, so skip the solid pass and draw the grass
        // model at the dirt position during cutout.
        if (!Utils.isCutout(layer)) return false;

        return OffsetBlockAccess.withOffset(ctx, Geometry.Int3.zero, Utils.up1, new Callable<Boolean>() {
            @Override
            public Boolean call() {
                return OffsetBlockAccess.withOffset(ctx, Utils.up1, Utils.up2, new Callable<Boolean>() {
                    @Override
                    public Boolean call() {
                        final IBlockState grassState = ctx.blockState(Geometry.Int3.zero);
                        final boolean[] rendered = new boolean[] { false };
                        ShadersModIntegration.renderAs(grassState, EnumBlockRenderType.MODEL, renderer, new Runnable() {
                            @Override
                            public void run() {
                                rendered[0] = dispatcher.renderBlock(grassState, ctx.pos, ctx.world, renderer);
                            }
                        });
                        return rendered[0];
                    }
                });
            }
        });
    }
}
