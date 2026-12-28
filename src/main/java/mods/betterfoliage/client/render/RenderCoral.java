package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.render.column.AbstractRenderer;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Model;
import mods.octarinecore.client.render.ModelRenderer;
import mods.octarinecore.client.render.Shaders;
import mods.octarinecore.client.render.Shading;
import mods.octarinecore.client.resource.ResourceHandler;
import mods.octarinecore.common.Geometry;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Level;

import java.util.function.Function;

import static net.minecraft.util.EnumFacing.UP;

@SideOnly(Side.CLIENT)
public class RenderCoral extends AbstractBlockRenderingHandler {

    public final ResourceHandler.SimplexNoise noise = simplexNoise();
    public final ResourceHandler.IconSet coralIcons = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "blocks/better_coral_%d");
    public final ResourceHandler.IconSet crustIcons = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "blocks/better_crust_%d");
    public final ResourceHandler.ModelSet coralModels = modelSet(64, new ResourceHandler.ModelSetInit() {
        @Override
        public void init(Model model, final int modelIdx) {
            model.addAll(Utils.toCross(
                model.verticalRectangle(-0.5, 0.5, 0.5, -0.5, 0.0, 1.0)
                    .scale(Config.INSTANCE.coral.size.get())
                    .move(mods.octarinecore.Utils.Pair.of(0.5, UP)),
                UP,
                new Function<Model.Quad, Model.Quad>() {
                    @Override
                    public Model.Quad apply(Model.Quad quad) {
                        return quad.move(Utils.xzDisk(modelIdx).times(Config.INSTANCE.coral.hOffset.get()));
                    }
                }
            ));
            double separation = mods.octarinecore.Utils.random(0.01, Config.INSTANCE.coral.vOffset.get());
            model.add(model.horizontalRectangle(-0.5, -0.5, 0.5, 0.5, 0.0)
                .scale(Config.INSTANCE.coral.crustSize.get())
                .move(mods.octarinecore.Utils.Pair.of(0.5 + separation, UP)));
            model.transformQ(new Function<Model.Quad, Model.Quad>() {
                @Override
                public Model.Quad apply(Model.Quad quad) {
                    return quad
                        .setAoShader(Shading.faceOrientedAuto(UP, Shaders.cornerAo(EnumFacing.Axis.Y), null))
                        .setFlatShader(Shading.faceOrientedAuto(UP, Shaders.cornerFlat, null));
                }
            });
        }
    });

    public RenderCoral() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public void afterPreStitch() {
        Client.log(Level.INFO, "Registered " + coralIcons.num + " coral textures");
        Client.log(Level.INFO, "Registered " + crustIcons.num + " coral crust textures");
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        return Config.INSTANCE.enabled.get() && Config.INSTANCE.coral.enabled.get()
            && (ctx.blockState(Utils.up2).getMaterial() == Material.WATER || Config.INSTANCE.coral.shallowWater.get())
            && ctx.blockState(Utils.up1).getMaterial() == Material.WATER
            && Config.INSTANCE.blocks.sand.matchesClass(ctx.block())
            && RenderReeds.contains(Config.INSTANCE.coral.biomes.get(), ctx.biomeId())
            && noise.get(ctx.pos) < Config.INSTANCE.coral.population.get();
    }

    @Override
    public boolean render(BlockContext ctx, BlockRendererDispatcher dispatcher, BufferBuilder renderer, BlockRenderLayer layer) {
        boolean baseRender = renderWorldBlockBase(ctx, dispatcher, renderer, layer);
        if (!Utils.isCutout(layer)) return baseRender;

        modelRenderer().updateShading(Geometry.Int3.zero, ModelRenderer.allFaces);

        for (int idx = 0; idx < Geometry.forgeDirs.length; idx++) {
            EnumFacing face = Geometry.forgeDirs[idx];
            if (!ctx.blockState(Geometry.forgeDirOffsets.get(idx)).isOpaqueCube()
                && AbstractBlockRenderingHandler.blockContext().random(idx) < Config.INSTANCE.coral.chance.get()) {
                final int variationStart = AbstractBlockRenderingHandler.blockContext().random(6);
                final int[] variation = new int[] { variationStart };
                modelRenderer().render(
                    renderer, coralModels.get(variation[0]++), Utils.rotationFromUp[idx], ctx.blockCenter(), false,
                    AbstractRenderer.alwaysQuad(),
                    new ModelRenderer.QuadIconResolver() {
                        @Override
                        public TextureAtlasSprite apply(ModelRenderer.ShadingContext shading, int qi, Model.Quad quad) {
                            return qi == 4 ? crustIcons.get(variation[0]) : coralIcons.get(variation[0] + (qi & 1));
                        }
                    },
                    ModelRenderer.noPost
                );
            }
        }
        return true;
    }
}
