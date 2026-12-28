package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.render.column.AbstractRenderer;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Model;
import mods.octarinecore.client.render.ModelRenderer;
import mods.octarinecore.client.resource.ResourceHandler;
import mods.octarinecore.common.Geometry;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.BlockRenderLayer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Level;

@SideOnly(Side.CLIENT)
public class RenderMycelium extends AbstractBlockRenderingHandler {

    public final ResourceHandler.IconSet myceliumIcon = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "blocks/better_mycel_%d");
    public final ResourceHandler.ModelSet myceliumModel = modelSet(64, RenderGrass.grassTopQuads(
        Config.INSTANCE.shortGrass.heightMin.get(), Config.INSTANCE.shortGrass.heightMax.get()));

    public RenderMycelium() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public void afterPreStitch() {
        Client.log(Level.INFO, "Registered " + myceliumIcon.num + " mycelium textures");
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        if (!Config.INSTANCE.enabled.get() || !Config.INSTANCE.shortGrass.myceliumEnabled.get()) return false;
        return Config.INSTANCE.blocks.mycelium.matchesClass(ctx.block());
    }

    @Override
    public boolean render(final BlockContext ctx, BlockRendererDispatcher dispatcher, BufferBuilder renderer, BlockRenderLayer layer) {
        if (!Utils.isCutout(layer)) return false;

        final boolean isSnowed = Utils.isSnow(ctx.blockState(Utils.up1));
        renderWorldBlockBase(ctx, dispatcher, renderer, null);

        if (isSnowed && !Config.INSTANCE.shortGrass.snowEnabled.get()) return true;
        if (ctx.blockState(Utils.up1).isOpaqueCube()) return true;

        final int[] rand = ctx.semiRandomArray(2);
        modelRenderer().render(
            renderer,
            myceliumModel.get(rand[0]),
            Geometry.Rotation.identity,
            ctx.blockCenter().plus(isSnowed ? Utils.snowOffset : Geometry.Double3.zero()),
            false,
            AbstractRenderer.alwaysQuad(),
            new ModelRenderer.QuadIconResolver() {
                @Override
                public TextureAtlasSprite apply(ModelRenderer.ShadingContext shading, int qi, Model.Quad quad) {
                    return myceliumIcon.get(rand[qi & 1]);
                }
            },
            isSnowed ? Utils.whitewash : ModelRenderer.noPost
        );
        return true;
    }
}
