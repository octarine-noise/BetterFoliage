package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.integration.ShadersModIntegration;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Geometry;
import mods.octarinecore.client.render.RenderBlocks;
import mods.octarinecore.client.resource.ResourceHandler.IconSet;
import mods.octarinecore.client.resource.ResourceHandler.ModelSet;
import mods.octarinecore.client.resource.ResourceHandler.SimplexNoise;
import net.minecraft.block.material.Material;
import org.apache.logging.log4j.Level;

import static mods.betterfoliage.client.render.Utils.up1;
import static mods.betterfoliage.client.render.Utils.up2;
import static mods.octarinecore.client.render.AbstractBlockRenderingHandler.modelRenderer;
import static mods.octarinecore.client.render.ModelRenderer.noPost;

public class RenderAlgae extends AbstractBlockRenderingHandler {

    public final SimplexNoise noise = simplexNoise();

    public final IconSet algaeIcons = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "better_algae_%d");
    public final ModelSet algaeModels = modelSet(64, RenderGrass::grassTopQuads);

    public RenderAlgae() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public void afterStitch() {
        Client.log(Level.INFO, "Registered " + algaeIcons.num + " algae textures");
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        return Config.enabled.get() && Config.algae.enabled.get() &&
            ctx.cameraDistance() < Config.algae.distance.get() &&
            ctx.block(up2).getMaterial() == Material.water &&
            ctx.block(up1).getMaterial() == Material.water &&
            Config.blocks.dirt.matchesID(ctx.block()) &&
            biomeAllowed(Config.algae.biomes.get(), ctx.biomeId()) &&
            noise.get(ctx.x, ctx.z) < Config.algae.population.get();
    }

    @Override
    public boolean render(BlockContext ctx, net.minecraft.client.renderer.RenderBlocks parent) {
        if (renderWorldBlockBase(parent, RenderBlocks.alwaysRender)) return true;

        final Integer[] rand = ctx.semiRandomArray(3);

        ShadersModIntegration.grass(Config.algae.shaderWind.get(), () -> {
            modelRenderer().render(
                algaeModels.get(rand[2]),
                Geometry.Rotation.identity,
                ctx.blockCenter(),
                (sctx, qi, q) -> algaeIcons.get(rand[qi & 1]),
                q -> 0,
                noPost
            );
        });
        return true;
    }

    private static boolean biomeAllowed(Integer[] biomes, int biomeId) {
        if (biomes == null) return false;
        for (Integer biome : biomes) {
            if (biome != null && biome == biomeId) return true;
        }
        return false;
    }
}
