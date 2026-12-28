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
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Level;

import java.util.function.Function;

import static net.minecraft.util.EnumFacing.DOWN;
import static net.minecraft.util.EnumFacing.UP;

@SideOnly(Side.CLIENT)
public class RenderNetherrack extends AbstractBlockRenderingHandler {

    public final ResourceHandler.IconSet netherrackIcon = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "blocks/better_netherrack_%d");
    public final ResourceHandler.ModelSet netherrackModel = modelSet(64, new ResourceHandler.ModelSetInit() {
        @Override
        public void init(Model model, final int modelIdx) {
            model.addAll(Utils.toCross(
                model.verticalRectangle(-0.5, 0.5, 0.5, -0.5,
                    -0.5 - mods.octarinecore.Utils.random(Config.INSTANCE.netherrack.heightMin.get(), Config.INSTANCE.netherrack.heightMax.get()),
                    -0.5)
                    .setAoShader(Shading.faceOrientedAuto(DOWN, Shaders.cornerAo(EnumFacing.Axis.Y), null))
                    .setFlatShader(Shading.faceOrientedAuto(DOWN, Shaders.cornerFlat, null)),
                UP,
                new Function<Model.Quad, Model.Quad>() {
                    @Override
                    public Model.Quad apply(Model.Quad quad) {
                        return quad.move(Utils.xzDisk(modelIdx).times(Config.INSTANCE.shortGrass.hOffset.get()));
                    }
                }
            ));
        }
    });

    public RenderNetherrack() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public void afterPreStitch() {
        Client.log(Level.INFO, "Registered " + netherrackIcon.num + " netherrack textures");
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        if (!Config.INSTANCE.enabled.get() || !Config.INSTANCE.netherrack.enabled.get()) return false;
        return Config.INSTANCE.blocks.netherrack.matchesClass(ctx.block());
    }

    @Override
    public boolean render(final BlockContext ctx, BlockRendererDispatcher dispatcher, BufferBuilder renderer, BlockRenderLayer layer) {
        boolean baseRender = renderWorldBlockBase(ctx, dispatcher, renderer, layer);
        if (!Utils.isCutout(layer)) return baseRender;
        if (ctx.blockState(Utils.down1).isOpaqueCube()) return baseRender;

        modelRenderer().updateShading(Geometry.Int3.zero, ModelRenderer.allFaces);
        final int[] rand = ctx.semiRandomArray(2);
        modelRenderer().render(
            renderer, netherrackModel.get(rand[0]), Geometry.Rotation.identity, ctx.blockCenter(), false,
            AbstractRenderer.alwaysQuad(),
            new ModelRenderer.QuadIconResolver() {
                @Override
                public TextureAtlasSprite apply(ModelRenderer.ShadingContext shading, int qi, Model.Quad quad) {
                    return netherrackIcon.get(rand[qi & 1]);
                }
            },
            ModelRenderer.noPost
        );
        return true;
    }
}
