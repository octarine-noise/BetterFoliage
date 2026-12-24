package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Geometry;
import mods.octarinecore.client.render.RenderBlocks;
import mods.octarinecore.client.resource.ResourceHandler.IconSet;
import mods.octarinecore.client.resource.ResourceHandler.ModelSet;
import net.minecraft.init.Blocks;
import org.apache.logging.log4j.Level;

import static mods.betterfoliage.client.render.Utils.down1;
import static mods.betterfoliage.client.render.Utils.toCross;
import static mods.betterfoliage.client.render.Utils.xzDisk;
import static mods.octarinecore.Utils.random;
import static mods.octarinecore.client.render.AbstractBlockRenderingHandler.modelRenderer;
import static mods.octarinecore.client.render.ModelRenderer.noPost;
import static mods.octarinecore.client.render.Shaders.cornerAo;
import static mods.octarinecore.client.render.Shaders.cornerFlat;
import static mods.octarinecore.client.render.Shading.faceOrientedAuto;
import static net.minecraftforge.common.util.ForgeDirection.DOWN;
import static net.minecraftforge.common.util.ForgeDirection.UP;

public class RenderNetherrack extends AbstractBlockRenderingHandler {

    public final IconSet netherrackIcon = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "better_netherrack_%d");
    public final ModelSet netherrackModel = modelSet(64, (model, modelIdx) -> {
        toCross(
            model.verticalRectangle(-0.5, 0.5, 0.5, -0.5, -0.5 - random(Config.netherrack.heightMin.get(), Config.netherrack.heightMax.get()), -0.5)
                .setAoShader(faceOrientedAuto(DOWN, cornerAo(Geometry.Axis.Y)))
                .setFlatShader(faceOrientedAuto(DOWN, cornerFlat)),
            UP,
            it -> it.move(xzDisk(modelIdx).times(Config.shortGrass.hOffset.get()))
        ).forEach(quad -> quad.addTo(model));
    });

    public RenderNetherrack() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public void afterStitch() {
        Client.log(Level.INFO, "Registered " + netherrackIcon.num + " netherrack textures");
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        if (!Config.enabled.get() || !Config.netherrack.enabled.get()) return false;
        return ctx.block() == Blocks.netherrack &&
            ctx.cameraDistance() < Config.netherrack.distance.get();
    }

    @Override
    public boolean render(BlockContext ctx, net.minecraft.client.renderer.RenderBlocks parent) {
        if (renderWorldBlockBase(parent, RenderBlocks.alwaysRender)) return true;
        if (ctx.block(down1).isOpaqueCube()) return true;

        final Integer[] rand = ctx.semiRandomArray(2);
        modelRenderer().render(
            netherrackModel.get(rand[0]),
            (sctx, qi, q) -> netherrackIcon.get(rand[qi & 1]),
            q -> 0,
            noPost
        );

        return true;
    }
}
