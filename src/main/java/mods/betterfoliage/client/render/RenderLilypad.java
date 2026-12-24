package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Geometry;
import mods.octarinecore.client.render.RenderBlocks;
import mods.octarinecore.client.render.Shaders;
import mods.octarinecore.client.resource.ResourceHandler.IconSet;
import mods.octarinecore.client.resource.ResourceHandler.ModelHolder;
import mods.octarinecore.client.resource.ResourceHandler.VectorSet;
import org.apache.logging.log4j.Level;

import static mods.betterfoliage.client.render.Utils.toCross;
import static mods.betterfoliage.client.render.Utils.xzDisk;
import static mods.octarinecore.Utils.pair;
import static mods.octarinecore.client.render.AbstractBlockRenderingHandler.modelRenderer;
import static mods.octarinecore.client.render.ModelRenderer.noPost;
import static net.minecraftforge.common.util.ForgeDirection.DOWN;
import static net.minecraftforge.common.util.ForgeDirection.UP;

public class RenderLilypad extends AbstractBlockRenderingHandler {

    public final ModelHolder rootModel = model(m -> {
        toCross(
            m.verticalRectangle(-0.5, 0.5, 0.5, -0.5, -1.5, -0.5)
                .setFlatShader(new Shaders.FlatOffsetNoColor(Geometry.Int3.zero)),
            UP
        ).forEach(quad -> quad.addTo(m));
    });
    public final ModelHolder flowerModel = model(m -> {
        toCross(
            m.verticalRectangle(-0.5, 0.5, 0.5, -0.5, 0.0, 1.0)
                .scale(0.5)
                .move(pair(0.5, DOWN))
                .setFlatShader(new Shaders.FlatOffsetNoColor(Geometry.Int3.zero)),
            UP
        ).forEach(quad -> quad.addTo(m));
    });
    public final IconSet rootIcon = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "better_lilypad_roots_%d");
    public final IconSet flowerIcon = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "better_lilypad_flower_%d");
    public final VectorSet perturbs = vectorSet(64, modelIdx -> xzDisk(modelIdx).times(Config.lilypad.hOffset.get()));

    public RenderLilypad() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public void afterStitch() {
        Client.log(Level.INFO, "Registered " + rootIcon.num + " lilypad root textures");
        Client.log(Level.INFO, "Registered " + flowerIcon.num + " lilypad flower textures");
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        return Config.enabled.get() && Config.lilypad.enabled.get() &&
            ctx.cameraDistance() < Config.lilypad.distance.get() &&
            Config.blocks.lilypad.matchesID(ctx.block());
    }

    @Override
    public boolean render(BlockContext ctx, net.minecraft.client.renderer.RenderBlocks parent) {
        if (renderWorldBlockBase(parent, RenderBlocks.alwaysRender)) return true;

        final Integer[] rand = ctx.semiRandomArray(5);
        modelRenderer().render(
            rootModel.model,
            Geometry.Rotation.identity,
            ctx.blockCenter().add(perturbs.get(rand[2])),
            true,
            (sctx, qi, q) -> rootIcon.get(rand[qi & 1]),
            q -> 0,
            noPost
        );

        if (rand[3] < Config.lilypad.flowerChance.get()) {
            modelRenderer().render(
                flowerModel.model,
                Geometry.Rotation.identity,
                ctx.blockCenter().add(perturbs.get(rand[4])),
                true,
                (sctx, qi, q) -> flowerIcon.get(rand[0]),
                q -> 0,
                noPost
            );
        }

        return true;
    }
}
