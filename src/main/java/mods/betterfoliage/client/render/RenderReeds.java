package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.integration.ShadersModIntegration;
import mods.betterfoliage.client.render.column.AbstractRenderer;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Model;
import mods.octarinecore.client.render.ModelRenderer;
import mods.octarinecore.client.render.Shaders;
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

import java.util.Arrays;
import java.util.function.Function;

import static net.minecraft.util.EnumFacing.UP;

@SideOnly(Side.CLIENT)
public class RenderReeds extends AbstractBlockRenderingHandler {

    public final ResourceHandler.SimplexNoise noise = simplexNoise();
    public final ResourceHandler.IconSet reedIcons = iconSet(Client.genReeds.generatedResource(BetterFoliageMod.LEGACY_DOMAIN + ":blocks/better_reed_%d"));
    public final ResourceHandler.ModelSet reedModels = modelSet(64, new ResourceHandler.ModelSetInit() {
        @Override
        public void init(Model model, final int modelIdx) {
            double height = mods.octarinecore.Utils.random(Config.INSTANCE.reed.heightMin.get(), Config.INSTANCE.reed.heightMax.get());
            float waterline = 0.875f;
            double vCutLine = 0.5 - waterline / height;
            for (Model.Quad quad : Arrays.asList(
                model.verticalRectangle(-0.5, 0.5, 0.5, -0.5, 0.5, 0.5 + waterline)
                    .setFlatShader(new Shaders.FlatOffsetNoColor(Utils.up1)).clampUVMinV(vCutLine),
                model.verticalRectangle(-0.5, 0.5, 0.5, -0.5, 0.5 + waterline, 0.5 + height)
                    .setFlatShader(new Shaders.FlatOffsetNoColor(Utils.up2)).clampUVMaxV(vCutLine)
            )) {
                model.addAll(Utils.toCross(
                    quad.clampUV(-0.25, 0.25, -0.5, 0.5),
                    UP,
                    new Function<Model.Quad, Model.Quad>() {
                        @Override
                        public Model.Quad apply(Model.Quad q) {
                            return q.move(Utils.xzDisk(modelIdx).times(Config.INSTANCE.reed.hOffset.get()));
                        }
                    }
                ));
            }
        }
    });

    public RenderReeds() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public void afterPreStitch() {
        Client.log(Level.INFO, "Registered " + reedIcons.num + " reed textures");
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        return Config.INSTANCE.enabled.get() && Config.INSTANCE.reed.enabled.get()
            && ctx.blockState(Utils.up2).getMaterial() == Material.AIR
            && ctx.blockState(Utils.up1).getMaterial() == Material.WATER
            && Utils.isDirt(ctx.block())
            && Config.INSTANCE.reed.biomes.get() != null
            && (contains(Config.INSTANCE.reed.biomes.get(), ctx.biomeId())
                || mods.betterfoliage.client.integration.TFCIntegration.isReedBiome(ctx.biomeId()))
            && noise.get(ctx.pos) < Config.INSTANCE.reed.population.get();
    }

    static boolean contains(Integer[] values, int id) {
        for (Integer value : values) if (value != null && value == id) return true;
        return false;
    }

    @Override
    public boolean render(final BlockContext ctx, BlockRendererDispatcher dispatcher, final BufferBuilder renderer, BlockRenderLayer layer) {
        boolean baseRender = renderWorldBlockBase(ctx, dispatcher, renderer, layer);
        if (!Utils.isCutout(layer)) return baseRender;

        if (reedIcons.num <= 0) return baseRender;
        modelRenderer().updateShading(Geometry.Int3.zero, ModelRenderer.allFaces);
        final int iconVar = ctx.random(1);
        ShadersModIntegration.grass(renderer, Config.INSTANCE.reed.shaderWind.get(), new Runnable() {
            @Override
            public void run() {
                modelRenderer().render(
                    renderer, reedModels.get(ctx.random(0)), Geometry.Rotation.identity, ctx.blockCenter(), true,
                    AbstractRenderer.alwaysQuad(),
                    new ModelRenderer.QuadIconResolver() {
                        @Override
                        public TextureAtlasSprite apply(ModelRenderer.ShadingContext shading, int qi, Model.Quad quad) {
                            return reedIcons.get(iconVar);
                        }
                    },
                    ModelRenderer.noPost
                );
            }
        });
        return true;
    }
}
