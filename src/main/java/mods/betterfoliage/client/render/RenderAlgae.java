package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.integration.ShadersModIntegration;
import mods.betterfoliage.client.render.column.AbstractRenderer;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Model;
import mods.octarinecore.client.render.ModelRenderer;
import mods.octarinecore.client.resource.ResourceHandler;
import mods.octarinecore.common.Geometry;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.BlockRenderLayer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Level;

@SideOnly(Side.CLIENT)
public class RenderAlgae extends AbstractBlockRenderingHandler {

    public final ResourceHandler.SimplexNoise noise = simplexNoise();
    public final ResourceHandler.IconSet algaeIcons = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "blocks/better_algae_%d");
    public final ResourceHandler.ModelSet algaeModels = modelSet(64, RenderGrass.grassTopQuads(
        Config.INSTANCE.algae.heightMin.get(), Config.INSTANCE.algae.heightMax.get()));

    public RenderAlgae() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public void afterPreStitch() {
        Client.log(Level.INFO, "Registered " + algaeIcons.num + " algae textures");
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        return Config.INSTANCE.enabled.get() && Config.INSTANCE.algae.enabled.get()
            && ctx.blockState(Utils.up2).getMaterial() == Material.WATER
            && ctx.blockState(Utils.up1).getMaterial() == Material.WATER
            && Utils.isDirt(ctx.block())
            && RenderReeds.contains(Config.INSTANCE.algae.biomes.get(), ctx.biomeId())
            && noise.get(ctx.pos) < Config.INSTANCE.algae.population.get();
    }

    @Override
    public boolean render(final BlockContext ctx, BlockRendererDispatcher dispatcher, final BufferBuilder renderer, BlockRenderLayer layer) {
        boolean baseRender = renderWorldBlockBase(ctx, dispatcher, renderer, layer);
        if (!Utils.isCutout(layer)) return baseRender;

        modelRenderer().updateShading(Geometry.Int3.zero, ModelRenderer.allFaces);
        final int[] rand = ctx.semiRandomArray(3);

        ShadersModIntegration.grass(renderer, Config.INSTANCE.algae.shaderWind.get(), new Runnable() {
            @Override
            public void run() {
                modelRenderer().render(
                    renderer, algaeModels.get(rand[2]), Geometry.Rotation.identity, ctx.blockCenter(), false,
                    AbstractRenderer.alwaysQuad(),
                    new ModelRenderer.QuadIconResolver() {
                        @Override
                        public TextureAtlasSprite apply(ModelRenderer.ShadingContext shading, int qi, Model.Quad quad) {
                            return algaeIcons.get(rand[qi & 1]);
                        }
                    },
                    ModelRenderer.noPost
                );
            }
        });
        return true;
    }
}
