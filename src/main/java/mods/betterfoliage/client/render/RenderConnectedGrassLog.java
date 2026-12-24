package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.config.Config;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Geometry;
import mods.octarinecore.client.render.OffsetBlockAccess;
import mods.octarinecore.client.render.RenderBlocks;
import net.minecraftforge.common.util.ForgeDirection;

import static mods.betterfoliage.client.render.Utils.up1;
import static mods.octarinecore.client.render.Geometry.offset;
import static net.minecraftforge.common.util.ForgeDirection.EAST;
import static net.minecraftforge.common.util.ForgeDirection.NORTH;
import static net.minecraftforge.common.util.ForgeDirection.SOUTH;
import static net.minecraftforge.common.util.ForgeDirection.WEST;

public class RenderConnectedGrassLog extends AbstractBlockRenderingHandler {

    public final ForgeDirection[] grassCheckDirs = new ForgeDirection[] { EAST, WEST, NORTH, SOUTH };

    public RenderConnectedGrassLog() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        return Config.enabled.get() && Config.roundLogs.enabled.get() && Config.roundLogs.connectGrass.get() &&
            Config.blocks.dirt.matchesID(ctx.block()) &&
            Config.blocks.logs.matchesID(ctx.block(up1));
    }

    @Override
    public boolean render(BlockContext ctx, net.minecraft.client.renderer.RenderBlocks parent) {
        ForgeDirection grassDir = null;
        for (ForgeDirection dir : grassCheckDirs) {
            if (Config.blocks.grass.matchesID(ctx.block(offset(dir)))) {
                grassDir = dir;
                break;
            }
        }

        if (grassDir != null) {
            final ForgeDirection found = grassDir;
            return OffsetBlockAccess.withOffset(ctx, Geometry.Int3.zero, offset(found), () ->
                renderWorldBlockBase(parent, RenderBlocks.alwaysRender)
            );
        } else {
            return renderWorldBlockBase(parent, RenderBlocks.alwaysRender);
        }
    }
}
