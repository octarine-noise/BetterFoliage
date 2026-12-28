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
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.BlockRenderLayer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Level;

import java.util.function.Consumer;
import java.util.function.Function;

import static net.minecraft.util.EnumFacing.DOWN;
import static net.minecraft.util.EnumFacing.UP;

@SideOnly(Side.CLIENT)
public class RenderLilypad extends AbstractBlockRenderingHandler {

    public final ResourceHandler.ModelHolder rootModel = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            model.addAll(Utils.toCross(
                model.verticalRectangle(-0.5, 0.5, 0.5, -0.5, -1.5, -0.5)
                    .setFlatShader(new Shaders.FlatOffsetNoColor(Geometry.Int3.zero)),
                UP
            ));
        }
    });
    public final ResourceHandler.ModelHolder flowerModel = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            model.addAll(Utils.toCross(
                model.verticalRectangle(-0.5, 0.5, 0.5, -0.5, 0.0, 1.0)
                    .scale(0.5)
                    .move(mods.octarinecore.Utils.Pair.of(0.5, DOWN))
                    .setFlatShader(new Shaders.FlatOffsetNoColor(Geometry.Int3.zero)),
                UP
            ));
        }
    });
    public final ResourceHandler.IconSet rootIcon = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "blocks/better_lilypad_roots_%d");
    public final ResourceHandler.IconSet flowerIcon = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "blocks/better_lilypad_flower_%d");
    public final ResourceHandler.VectorSet perturbs = vectorSet(64, new Function<Integer, Geometry.Double3>() {
        @Override
        public Geometry.Double3 apply(Integer modelIdx) {
            return Utils.xzDisk(modelIdx).times(Config.INSTANCE.lilypad.hOffset.get());
        }
    });

    public RenderLilypad() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public void afterPreStitch() {
        Client.log(Level.INFO, "Registered " + rootIcon.num + " lilypad root textures");
        Client.log(Level.INFO, "Registered " + flowerIcon.num + " lilypad flower textures");
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        return Config.INSTANCE.enabled.get() && Config.INSTANCE.lilypad.enabled.get()
            && Config.INSTANCE.blocks.lilypad.matchesClass(ctx.block());
    }

    @Override
    public boolean render(final BlockContext ctx, BlockRendererDispatcher dispatcher, final BufferBuilder renderer, BlockRenderLayer layer) {
        if (!Utils.isCutout(layer)) return false;

        renderWorldBlockBase(ctx, dispatcher, renderer, null);
        modelRenderer().updateShading(Geometry.Int3.zero, ModelRenderer.allFaces);

        final int[] rand = ctx.semiRandomArray(5);

        ShadersModIntegration.renderAs(ctx.blockState(Geometry.Int3.zero), renderer, true, new Runnable() {
            @Override
            public void run() {
                modelRenderer().render(
                    renderer, rootModel.model, Geometry.Rotation.identity, ctx.blockCenter().add(perturbs.get(rand[2])), true,
                    AbstractRenderer.alwaysQuad(),
                    new ModelRenderer.QuadIconResolver() {
                        @Override
                        public TextureAtlasSprite apply(ModelRenderer.ShadingContext shading, int qi, Model.Quad q) {
                            return rootIcon.get(rand[qi & 1]);
                        }
                    },
                    ModelRenderer.noPost
                );
            }
        });

        if (rand[3] < Config.INSTANCE.lilypad.flowerChance.get()) {
            modelRenderer().render(
                renderer, flowerModel.model, Geometry.Rotation.identity, ctx.blockCenter().add(perturbs.get(rand[4])), true,
                AbstractRenderer.alwaysQuad(),
                new ModelRenderer.QuadIconResolver() {
                    @Override
                    public TextureAtlasSprite apply(ModelRenderer.ShadingContext shading, int qi, Model.Quad q) {
                        return flowerIcon.get(rand[0]);
                    }
                },
                ModelRenderer.noPost
            );
        }
        return true;
    }
}
