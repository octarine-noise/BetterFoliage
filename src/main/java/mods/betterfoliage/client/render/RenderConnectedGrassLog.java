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

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;

import static net.minecraft.util.EnumFacing.EAST;
import static net.minecraft.util.EnumFacing.NORTH;
import static net.minecraft.util.EnumFacing.SOUTH;
import static net.minecraft.util.EnumFacing.WEST;

@SideOnly(Side.CLIENT)
public class RenderConnectedGrassLog extends AbstractBlockRenderingHandler {

    public final List<EnumFacing> grassCheckDirs = Arrays.asList(EAST, WEST, NORTH, SOUTH);

    public RenderConnectedGrassLog() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        return Config.INSTANCE.enabled.get() && Config.INSTANCE.roundLogs.enabled.get() && Config.INSTANCE.roundLogs.connectGrass.get()
            && Utils.isDirt(ctx.block())
            && Config.INSTANCE.blocks.logClasses.matchesClass(ctx.block(Utils.up1));
    }

    @Override
    public boolean render(final BlockContext ctx, final BlockRendererDispatcher dispatcher, final BufferBuilder renderer, final BlockRenderLayer layer) {
        EnumFacing grassDir = null;
        for (EnumFacing facing : grassCheckDirs) {
            if (Utils.isGrass(ctx.block(Geometry.offset(facing)))) {
                grassDir = facing;
                break;
            }
        }
        if (grassDir == null) {
            if (Utils.isCutout(layer)) return false;
            return renderWorldBlockBase(ctx, dispatcher, renderer, layer);
        }

        if (!Utils.isCutout(layer)) return false;

        final EnumFacing dir = grassDir;
        return OffsetBlockAccess.withOffset(ctx, Geometry.Int3.zero, Geometry.offset(dir), new Callable<Boolean>() {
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
}
