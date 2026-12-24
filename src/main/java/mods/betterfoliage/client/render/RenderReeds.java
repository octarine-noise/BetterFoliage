package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.integration.ShadersModIntegration;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Geometry;
import mods.octarinecore.client.render.Model;
import mods.octarinecore.client.render.RenderBlocks;
import mods.octarinecore.client.render.Shaders;
import mods.octarinecore.client.resource.ResourceHandler.IconSet;
import mods.octarinecore.client.resource.ResourceHandler.ModelSet;
import mods.octarinecore.client.resource.ResourceHandler.SimplexNoise;
import net.minecraft.block.material.Material;
import org.apache.logging.log4j.Level;

import static mods.betterfoliage.client.render.Utils.toCross;
import static mods.betterfoliage.client.render.Utils.up1;
import static mods.betterfoliage.client.render.Utils.up2;
import static mods.betterfoliage.client.render.Utils.xzDisk;
import static mods.octarinecore.Utils.random;
import static mods.octarinecore.client.render.AbstractBlockRenderingHandler.modelRenderer;
import static mods.octarinecore.client.render.ModelRenderer.noPost;
import static net.minecraftforge.common.util.ForgeDirection.UP;

public class RenderReeds extends AbstractBlockRenderingHandler {

    public final SimplexNoise noise = simplexNoise();
    public final IconSet reedIcons = iconSet(Client.genReeds.generatedResource(BetterFoliageMod.LEGACY_DOMAIN + ":better_reed_%d"));
    public final ModelSet reedModels = modelSet(64, (model, modelIdx) -> {
        double height = random(Config.reed.heightMin.get(), Config.reed.heightMax.get());
        float waterline = 0.875f;
        double vCutLine = 0.5 - waterline / height;
        Model.Quad below = model.verticalRectangle(-0.5, 0.5, 0.5, -0.5, 0.5, 0.5 + waterline)
            .setFlatShader(new Shaders.FlatOffsetNoColor(up1))
            .clampUV(-0.5, 0.5, vCutLine, 0.5);
        Model.Quad above = model.verticalRectangle(-0.5, 0.5, 0.5, -0.5, 0.5 + waterline, 0.5 + height)
            .setFlatShader(new Shaders.FlatOffsetNoColor(up2))
            .clampUV(-0.5, 0.5, -0.5, vCutLine);
        Model.Quad[] parts = new Model.Quad[] { below, above };
        for (Model.Quad part : parts) {
            toCross(
                part.clampUV(-0.25, 0.25, -0.5, 0.5),
                UP,
                it -> it.move(xzDisk(modelIdx).times(Config.reed.hOffset.get()))
            ).forEach(quad -> quad.addTo(model));
        }
    });

    public RenderReeds() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public void afterStitch() {
        Client.log(Level.INFO, "Registered " + reedIcons.num + " reed textures");
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        return Config.enabled.get() && Config.reed.enabled.get() &&
            ctx.cameraDistance() < Config.reed.distance.get() &&
            ctx.block(up2).getMaterial() == Material.air &&
            ctx.block(up1).getMaterial() == Material.water &&
            Config.blocks.dirt.matchesID(ctx.block()) &&
            biomeAllowed(Config.reed.biomes.get(), ctx.biomeId()) &&
            noise.get(ctx.x, ctx.z) < Config.reed.population.get();
    }

    @Override
    public boolean render(BlockContext ctx, net.minecraft.client.renderer.RenderBlocks parent) {
        if (renderWorldBlockBase(parent, RenderBlocks.alwaysRender)) return true;

        final int iconVar = ctx.random(1);
        ShadersModIntegration.grass(Config.reed.shaderWind.get(), () -> {
            modelRenderer().render(
                reedModels.get(ctx.random(0)),
                Geometry.Rotation.identity,
                true,
                (sctx, qi, q) -> reedIcons.get(iconVar),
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
