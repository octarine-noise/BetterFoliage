package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.integration.OptifineCustomColors;
import mods.betterfoliage.client.integration.ShadersModIntegration;
import mods.betterfoliage.client.render.column.AbstractRenderer;
import mods.betterfoliage.client.texture.GrassRegistry;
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
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static net.minecraft.util.EnumFacing.UP;

@SideOnly(Side.CLIENT)
public class RenderGrass extends AbstractBlockRenderingHandler {

    public static ResourceHandler.ModelSetInit grassTopQuads(final double heightMin, final double heightMax) {
        return new ResourceHandler.ModelSetInit() {
            @Override
            public void init(Model model, final int modelIdx) {
                model.addAll(Utils.toCross(
                    model.verticalRectangle(-0.5, 0.5, 0.5, -0.5, 0.5, 0.5 + mods.octarinecore.Utils.random(heightMin, heightMax))
                        .setAoShader(Shading.faceOrientedAuto(UP, Shaders.cornerAo(EnumFacing.Axis.Y), null))
                        .setFlatShader(Shading.faceOrientedAuto(UP, Shaders.cornerFlat, null)),
                    UP,
                    new Function<Model.Quad, Model.Quad>() {
                        @Override
                        public Model.Quad apply(Model.Quad quad) {
                            return quad.move(Utils.xzDisk(modelIdx).times(Config.INSTANCE.shortGrass.hOffset.get()));
                        }
                    }
                ));
            }
        };
    }

    public final ResourceHandler.SimplexNoise noise = simplexNoise();
    public final ResourceHandler.IconSet normalIcons = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "blocks/better_grass_long_%d");
    public final ResourceHandler.IconSet snowedIcons = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "blocks/better_grass_snowed_%d");
    public final ResourceHandler.IconHolder normalGenIcon = iconStatic(Client.genGrass.generatedResource("minecraft:blocks/tallgrass", mods.octarinecore.Utils.Pair.of("snowed", false)));
    public final ResourceHandler.IconHolder snowedGenIcon = iconStatic(Client.genGrass.generatedResource("minecraft:blocks/tallgrass", mods.octarinecore.Utils.Pair.of("snowed", true)));
    public final ResourceHandler.IconHolder snowIcon = iconStatic("minecraft", "blocks/snow");
    public final ResourceHandler.ModelSet grassModels = modelSet(64, grassTopQuads(Config.INSTANCE.shortGrass.heightMin.get(), Config.INSTANCE.shortGrass.heightMax.get()));

    public RenderGrass() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public void afterPreStitch() {
        Client.log(Level.INFO, "Registered " + normalIcons.num + " grass textures");
        Client.log(Level.INFO, "Registered " + snowedIcons.num + " snowed grass textures");
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        return Config.INSTANCE.enabled.get()
            && (Config.INSTANCE.shortGrass.grassEnabled.get() || Config.INSTANCE.connectedGrass.enabled.get())
            && GrassRegistry.INSTANCE.get(ctx) != null;
    }

    @Override
    public boolean render(final BlockContext ctx, BlockRendererDispatcher dispatcher, final BufferBuilder renderer, BlockRenderLayer layer) {
        if (!Utils.isCutout(layer)) return false;

        boolean isConnected = Utils.isDirt(ctx.block(Utils.down1))
            || Config.INSTANCE.blocks.grassClasses.matchesClass(ctx.block(Utils.down1));
        final boolean isSnowed = Utils.isSnow(ctx.blockState(Utils.up1));
        boolean connectedGrass = isConnected && Config.INSTANCE.connectedGrass.enabled.get()
            && (!isSnowed || Config.INSTANCE.connectedGrass.snowEnabled.get());

        final GrassRegistry.GrassInfo grass = GrassRegistry.INSTANCE.get(ctx);
        if (grass == null) {
            Client.logRenderError(ctx.blockState(Geometry.Int3.zero), ctx.pos);
            return renderWorldBlockBase(ctx, dispatcher, renderer, null);
        }
        final int blockColor = OptifineCustomColors.getBlockColor(ctx, ctx.blockState(Geometry.Int3.zero), ctx.pos);

        if (connectedGrass) {
            modelRenderer().updateShading(Geometry.Int3.zero, ModelRenderer.allFaces);
            final List<Boolean> isHidden = new ArrayList<Boolean>();
            for (EnumFacing facing : Geometry.forgeDirs) {
                isHidden.add(ctx.blockState(Geometry.offset(facing)).isOpaqueCube());
            }
            ShadersModIntegration.renderAs(ctx.blockState(Geometry.Int3.zero), EnumBlockRenderType.MODEL, renderer, new Runnable() {
                @Override
                public void run() {
                    modelRenderer().render(
                        renderer, Model.fullCube, Geometry.Rotation.identity, ctx.blockCenter(), false,
                        new java.util.function.BiPredicate<Integer, Model.Quad>() {
                            @Override
                            public boolean test(Integer qi, Model.Quad quad) {
                                return !isHidden.get(qi);
                            }
                        },
                        new ModelRenderer.QuadIconResolver() {
                            @Override
                            public TextureAtlasSprite apply(ModelRenderer.ShadingContext shading, int qi, Model.Quad quad) {
                                if (isSnowed) return snowIcon.icon != null ? snowIcon.icon : grass.grassTopTexture;
                                return grass.grassTopTexture;
                            }
                        },
                        new ModelRenderer.PostProcessLambda() {
                            @Override
                            public void apply(ModelRenderer.RenderVertex vertex, ModelRenderer.ShadingContext shading, int qi, Model.Quad quad, int vertIdx, Model.Vertex vert) {
                                vertex.rotateUV(2);
                                if (isSnowed) {
                                    if (!shading.aoEnabled) vertex.setGrey(1.4f);
                                } else {
                                    applyGrassTint(vertex, shading, grass.overrideColor != null ? grass.overrideColor : blockColor);
                                }
                            }
                        }
                    );
                }
            });
        } else {
            renderWorldBlockBase(ctx, dispatcher, renderer, null);
            modelRenderer().updateShading(Geometry.Int3.zero, ModelRenderer.topOnly);
        }

        if (!Config.INSTANCE.shortGrass.grassEnabled.get()) return true;
        if (isSnowed && !Config.INSTANCE.shortGrass.snowEnabled.get()) return true;
        if (ctx.blockState(Utils.up1).isOpaqueCube()) return true;
        if (Config.INSTANCE.shortGrass.population.get() < 64 && noise.get(ctx.pos) >= Config.INSTANCE.shortGrass.population.get()) return true;

        final ResourceHandler.IconSet iconset = isSnowed ? snowedIcons : normalIcons;
        final ResourceHandler.IconHolder iconGen = isSnowed ? snowedGenIcon : normalGenIcon;
        final int[] rand = ctx.semiRandomArray(2);

        ShadersModIntegration.grass(renderer, Config.INSTANCE.shortGrass.shaderWind.get(), new Runnable() {
            @Override
            public void run() {
                modelRenderer().render(
                    renderer,
                    grassModels.get(rand[0]),
                    Geometry.Rotation.identity,
                    ctx.blockCenter().plus(isSnowed ? Utils.snowOffset : Geometry.Double3.zero()),
                    false,
                    AbstractRenderer.alwaysQuad(),
                    new ModelRenderer.QuadIconResolver() {
                        @Override
                        public TextureAtlasSprite apply(ModelRenderer.ShadingContext shading, int qi, Model.Quad quad) {
                            return Config.INSTANCE.shortGrass.useGenerated.get() ? iconGen.icon : iconset.get(rand[qi & 1]);
                        }
                    },
                    new ModelRenderer.PostProcessLambda() {
                        @Override
                        public void apply(ModelRenderer.RenderVertex vertex, ModelRenderer.ShadingContext shading, int qi, Model.Quad quad, int vertIdx, Model.Vertex vert) {
                            if (isSnowed) vertex.setGrey(1.0f);
                            else applyGrassTint(vertex, shading, grass.overrideColor != null ? grass.overrideColor : blockColor);
                        }
                    }
                );
            }
        });
        return true;
    }

    private static void applyGrassTint(ModelRenderer.RenderVertex vertex, ModelRenderer.ShadingContext shading, int tint) {
        if (shading.aoEnabled) vertex.multiplyColor(tint);
        else vertex.setColor(tint);
    }
}
