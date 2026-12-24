package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Geometry;
import mods.octarinecore.client.render.Model;
import mods.octarinecore.client.render.RenderBlocks;
import mods.octarinecore.client.resource.ResourceHandler.IconSet;
import mods.octarinecore.client.resource.ResourceHandler.ModelSet;
import mods.octarinecore.client.resource.ResourceHandler.SimplexNoise;
import net.minecraft.block.material.Material;
import org.apache.logging.log4j.Level;

import static mods.betterfoliage.client.render.Utils.rotationFromUp;
import static mods.betterfoliage.client.render.Utils.toCross;
import static mods.betterfoliage.client.render.Utils.up1;
import static mods.betterfoliage.client.render.Utils.up2;
import static mods.betterfoliage.client.render.Utils.xzDisk;
import static mods.octarinecore.Utils.pair;
import static mods.octarinecore.Utils.random;
import static mods.octarinecore.client.render.AbstractBlockRenderingHandler.blockContext;
import static mods.octarinecore.client.render.AbstractBlockRenderingHandler.modelRenderer;
import static mods.octarinecore.client.render.Geometry.forgeDirOffsets;
import static mods.octarinecore.client.render.Geometry.forgeDirs;
import static mods.octarinecore.client.render.ModelRenderer.noPost;
import static mods.octarinecore.client.render.Shaders.cornerAo;
import static mods.octarinecore.client.render.Shaders.cornerFlat;
import static mods.octarinecore.client.render.Shading.faceOrientedAuto;
import static net.minecraftforge.common.util.ForgeDirection.UP;

public class RenderCoral extends AbstractBlockRenderingHandler {

    public final SimplexNoise noise = simplexNoise();

    public final IconSet coralIcons = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "better_coral_%d");
    public final IconSet crustIcons = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "better_crust_%d");
    public final ModelSet coralModels = modelSet(64, (model, modelIdx) -> {
        toCross(
            model.verticalRectangle(-0.5, 0.5, 0.5, -0.5, 0.0, 1.0)
                .scale(Config.coral.size.get())
                .move(pair(0.5, UP)),
            UP,
            it -> it.move(xzDisk(modelIdx).times(Config.coral.hOffset.get()))
        ).forEach(quad -> quad.addTo(model));

        double separation = random(0.01, Config.coral.vOffset.get());
        model.horizontalRectangle(-0.5, -0.5, 0.5, 0.5, 0.0)
            .scale(Config.coral.crustSize.get())
            .move(pair(0.5 + separation, UP))
            .addTo(model);

        model.transformQ(it ->
            it.setAoShader(faceOrientedAuto(UP, cornerAo(Geometry.Axis.Y)))
                .setFlatShader(faceOrientedAuto(UP, cornerFlat))
        );
    });

    public RenderCoral() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public void afterStitch() {
        Client.log(Level.INFO, "Registered " + coralIcons.num + " algae textures");
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        return Config.enabled.get() && Config.coral.enabled.get() &&
            ctx.cameraDistance() < Config.coral.distance.get() &&
            (ctx.block(up2).getMaterial() == Material.water || Config.coral.shallowWater.get()) &&
            ctx.block(up1).getMaterial() == Material.water &&
            Config.blocks.sand.matchesID(ctx.block()) &&
            biomeAllowed(Config.coral.biomes.get(), ctx.biomeId()) &&
            noise.get(ctx.x, ctx.z) < Config.coral.population.get();
    }

    @Override
    public boolean render(BlockContext ctx, net.minecraft.client.renderer.RenderBlocks parent) {
        if (renderWorldBlockBase(parent, RenderBlocks.alwaysRender)) return true;

        for (int idx = 0; idx < forgeDirs.length; idx++) {
            if (!ctx.block(forgeDirOffsets[idx]).isOpaqueCube() && blockContext().random(idx) < Config.coral.chance.get()) {
                int variation = blockContext().random(6);
                Model coralModel = coralModels.get(variation);
                variation++;
                final int iconVariation = variation;
                modelRenderer().render(
                    coralModel,
                    rotationFromUp[idx],
                    (sctx, qi, q) -> qi == 4 ? crustIcons.get(iconVariation) : coralIcons.get(iconVariation + (qi & 1)),
                    q -> 0,
                    noPost
                );
            }
        }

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
