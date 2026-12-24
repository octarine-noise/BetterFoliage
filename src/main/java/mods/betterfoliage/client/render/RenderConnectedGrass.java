package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.config.Config;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Geometry;
import mods.octarinecore.client.render.OffsetBlockAccess;
import mods.octarinecore.client.render.RenderBlocks;

import static mods.betterfoliage.client.render.Utils.isSnow;
import static mods.betterfoliage.client.render.Utils.up1;
import static mods.betterfoliage.client.render.Utils.up2;

public class RenderConnectedGrass extends AbstractBlockRenderingHandler {

    public RenderConnectedGrass() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        return Config.enabled.get() && Config.connectedGrass.enabled.get() &&
            Config.blocks.dirt.matchesID(ctx.block()) &&
            Config.blocks.grass.matchesID(ctx.block(up1)) &&
            (Config.connectedGrass.snowEnabled.get() || !isSnow(ctx.block(up2)));
    }

    @Override
    public boolean render(BlockContext ctx, net.minecraft.client.renderer.RenderBlocks parent) {
        return OffsetBlockAccess.withOffset(ctx, Geometry.Int3.zero, up1, () ->
            OffsetBlockAccess.withOffset(ctx, up1, up2, () ->
                renderWorldBlockBase(parent, RenderBlocks.alwaysRender)
            )
        );
    }
}
