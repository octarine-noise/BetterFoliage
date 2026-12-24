package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Geometry;
import mods.octarinecore.client.render.RenderBlocks;
import mods.octarinecore.client.resource.ResourceHandler.IconSet;
import mods.octarinecore.client.resource.ResourceHandler.ModelSet;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import org.apache.logging.log4j.Level;

import static mods.betterfoliage.client.render.Utils.snowOffset;
import static mods.betterfoliage.client.render.Utils.up1;
import static mods.betterfoliage.client.render.Utils.whitewash;
import static mods.octarinecore.client.render.AbstractBlockRenderingHandler.modelRenderer;
import static mods.octarinecore.client.render.ModelRenderer.noPost;

public class RenderMycelium extends AbstractBlockRenderingHandler {

    public final IconSet myceliumIcon = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "better_mycel_%d");
    public final ModelSet myceliumModel = modelSet(64, RenderGrass::grassTopQuads);

    public RenderMycelium() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public void afterStitch() {
        Client.log(Level.INFO, "Registered " + myceliumIcon.num + " mycelium textures");
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        if (!Config.enabled.get() || !Config.shortGrass.myceliumEnabled.get()) return false;
        return ctx.block() == Blocks.mycelium &&
            ctx.cameraDistance() < Config.shortGrass.distance.get();
    }

    @Override
    public boolean render(BlockContext ctx, net.minecraft.client.renderer.RenderBlocks parent) {
        Material material = ctx.block(up1).getMaterial();
        boolean isSnowed = material == Material.snow || material == Material.craftedSnow;

        if (renderWorldBlockBase(parent, RenderBlocks.alwaysRender)) return true;
        if (isSnowed && !Config.shortGrass.snowEnabled.get()) return true;
        if (ctx.block(up1).isOpaqueCube()) return true;

        final Integer[] rand = ctx.semiRandomArray(2);
        modelRenderer().render(
            myceliumModel.get(rand[0]),
            Geometry.Rotation.identity,
            ctx.blockCenter().plus(isSnowed ? snowOffset : Geometry.Double3.zero()),
            (sctx, qi, q) -> myceliumIcon.get(rand[qi & 1]),
            q -> 0,
            isSnowed ? whitewash : noPost
        );

        return true;
    }
}
