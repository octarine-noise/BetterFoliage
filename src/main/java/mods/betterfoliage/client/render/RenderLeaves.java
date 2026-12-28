package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.integration.OptifineCustomColors;
import mods.betterfoliage.client.integration.ShadersModIntegration;
import mods.betterfoliage.client.render.column.AbstractRenderer;
import mods.betterfoliage.client.texture.LeafRegistry;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Model;
import mods.octarinecore.client.render.ModelRenderer;
import mods.octarinecore.client.render.Shaders;
import mods.octarinecore.client.resource.ResourceHandler;
import mods.octarinecore.common.Geometry;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.BlockRenderLayer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

import static net.minecraft.util.EnumFacing.UP;

@SideOnly(Side.CLIENT)
public class RenderLeaves extends AbstractBlockRenderingHandler {

    public final ResourceHandler.ModelHolder leavesModel = model(new Consumer<Model>() {
        @Override
        public void accept(Model model) {
            model.addAll(Utils.toCross(
                model.verticalRectangle(-0.5, 0.5, 0.5, -0.5, -0.5 * 1.41, 0.5 * 1.41)
                    .setAoShader(mods.octarinecore.client.render.Shading.edgeOrientedAuto(null, Shaders.cornerAoMaxGreen))
                    .setFlatShader(new Shaders.FlatOffset(Geometry.Int3.zero))
                    .scale(Config.INSTANCE.leaves.size.get()),
                UP
            ));
        }
    });
    public final ResourceHandler.IconSet snowedIcon = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "blocks/better_leaves_snowed_%d");
    public final ResourceHandler.VectorSet perturbs = vectorSet(64, new Function<Integer, Geometry.Double3>() {
        @Override
        public Geometry.Double3 apply(Integer idx) {
            double angle = mods.octarinecore.Utils.PI2 * idx / 64.0;
            return new Geometry.Double3(Math.cos(angle), 0.0, Math.sin(angle)).times(Config.INSTANCE.leaves.hOffset.get())
                .plus(Geometry.times(UP, mods.octarinecore.Utils.random(-1.0, 1.0) * Config.INSTANCE.leaves.vOffset.get()));
        }
    });

    public RenderLeaves() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        return Config.INSTANCE.enabled.get()
            && Config.INSTANCE.leaves.enabled.get()
            && LeafRegistry.INSTANCE.get(ctx) != null
            && !(Config.INSTANCE.leaves.hideInternal.get() && ctx.isSurroundedBy(new Predicate<IBlockState>() {
                @Override
                public boolean test(IBlockState state) {
                    return state.isFullCube() || state.getMaterial() == Material.LEAVES;
                }
            }));
    }

    @Override
    public boolean render(final BlockContext ctx, BlockRendererDispatcher dispatcher, final BufferBuilder renderer, BlockRenderLayer layer) {
        final boolean isSnowed = ctx.blockState(Utils.up1).getMaterial() == Material.SNOW
            || ctx.blockState(Utils.up1).getMaterial() == Material.CRAFTED_SNOW;
        final LeafRegistry.LeafInfo leafInfo = LeafRegistry.INSTANCE.get(ctx);
        if (leafInfo == null) {
            Client.logRenderError(ctx.blockState(Geometry.Int3.zero), ctx.pos);
            return renderWorldBlockBase(ctx, dispatcher, renderer, layer);
        }
        final int blockColor = OptifineCustomColors.getBlockColor(ctx);

        renderWorldBlockBase(ctx, dispatcher, renderer, layer);
        if (!Utils.isCutout(layer)) return true;

        modelRenderer().updateShading(Geometry.Int3.zero, ModelRenderer.allFaces);
        ShadersModIntegration.leaves(renderer, new Runnable() {
            @Override
            public void run() {
                final int[] rand = ctx.semiRandomArray(2);
                Geometry.Rotation[] rotations = Config.INSTANCE.leaves.dense.get() ? Utils.denseLeavesRot : Utils.normalLeavesRot;
                for (Geometry.Rotation rotation : rotations) {
                    modelRenderer().render(
                        renderer, leavesModel.model, rotation, ctx.blockCenter().plus(perturbs.get(rand[0])), false,
                        AbstractRenderer.alwaysQuad(),
                        new ModelRenderer.QuadIconResolver() {
                            @Override
                            public TextureAtlasSprite apply(ModelRenderer.ShadingContext shading, int qi, Model.Quad quad) {
                                return leafInfo.roundLeafTexture;
                            }
                        },
                        new ModelRenderer.PostProcessLambda() {
                            @Override
                            public void apply(ModelRenderer.RenderVertex vertex, ModelRenderer.ShadingContext shading, int qi, Model.Quad quad, int vertIdx, Model.Vertex vert) {
                                vertex.rotateUV(rand[1]);
                                if (shading.aoEnabled) vertex.multiplyColor(blockColor);
                                else vertex.setColor(blockColor);
                            }
                        }
                    );
                }
                if (isSnowed && Config.INSTANCE.leaves.snowEnabled.get()) {
                    modelRenderer().render(
                        renderer, leavesModel.model, Geometry.Rotation.identity, ctx.blockCenter().plus(perturbs.get(rand[0])), false,
                        AbstractRenderer.alwaysQuad(),
                        new ModelRenderer.QuadIconResolver() {
                            @Override
                            public TextureAtlasSprite apply(ModelRenderer.ShadingContext shading, int qi, Model.Quad quad) {
                                return snowedIcon.get(rand[1]);
                            }
                        },
                        Utils.whitewash
                    );
                }
            }
        });
        return true;
    }
}
