package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.config.Config;
import mods.octarinecore.client.render.Geometry;

public class RenderLog extends AbstractRenderColumn {

    public RenderLog() {
        super(BetterFoliageMod.MOD_ID);
        axisFunc = (block, meta) -> {
            switch ((meta >> 2) & 3) {
                case 1: return Geometry.Axis.X;
                case 2: return Geometry.Axis.Z;
                default: return Geometry.Axis.Y;
            }
        };
        blockPredicate = (block, meta) -> Config.blocks.logs.matchesID(block);
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        return Config.enabled.get() && Config.roundLogs.enabled.get() &&
            ctx.cameraDistance() < Config.roundLogs.distance.get() &&
            Config.blocks.logs.matchesID(ctx.block());
    }

    @Override
    public double radiusSmall() {
        return Config.roundLogs.radiusSmall.get();
    }

    @Override
    public double radiusLarge() {
        return Config.roundLogs.radiusLarge.get();
    }

    @Override
    public java.util.function.Predicate<net.minecraft.block.Block> surroundPredicate() {
        return block -> block.isOpaqueCube() && !Config.blocks.logs.matchesID(block);
    }

    @Override
    public boolean connectPerpendicular() {
        return Config.roundLogs.connectPerpendicular.get();
    }

    @Override
    public boolean connectSolids() {
        return Config.roundLogs.connectSolids.get();
    }

    @Override
    public boolean lenientConnect() {
        return Config.roundLogs.lenientConnect.get();
    }
}
