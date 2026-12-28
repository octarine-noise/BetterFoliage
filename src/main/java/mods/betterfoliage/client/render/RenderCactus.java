package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.render.column.RenderData;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Model;
import mods.octarinecore.client.render.ModelRenderer;
import mods.octarinecore.client.render.Shaders;
import mods.octarinecore.client.render.Shading;
import mods.octarinecore.client.resource.ModelProcessor;
import mods.octarinecore.client.resource.ResourceHandler;
import mods.octarinecore.common.Geometry;
import mods.octarinecore.common.config.Matchers;
import net.minecraft.block.BlockCactus;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;

import static net.minecraft.util.EnumFacing.DOWN;
import static net.minecraft.util.EnumFacing.EAST;
import static net.minecraft.util.EnumFacing.NORTH;
import static net.minecraft.util.EnumFacing.SOUTH;
import static net.minecraft.util.EnumFacing.UP;
import static net.minecraft.util.EnumFacing.WEST;

@SideOnly(Side.CLIENT)
public class RenderCactus extends AbstractBlockRenderingHandler {

    public static class StandardCactusRegistry extends ModelProcessor.ModelRenderRegistryConfigurable<RenderData.ColumnTextureInfo> {
        public static final StandardCactusRegistry INSTANCE = new StandardCactusRegistry();

        private StandardCactusRegistry() {
            MinecraftForge.EVENT_BUS.register(this);
        }

        @Override public Logger getLogger() { return BetterFoliageMod.logDetail; }
        @Override public Matchers.IBlockMatcher getMatchClasses() { return new Matchers.SimpleBlockMatcher(BlockCactus.class); }
        @Override public List<Matchers.ModelTextureList> getModelTextures() {
            return Arrays.asList(new Matchers.ModelTextureList("block/cactus", "top", "bottom", "side"));
        }
        @Override
        public ModelProcessor.ModelRenderKey<RenderData.ColumnTextureInfo> processModel(IBlockState state, List<String> textures) {
            return new RenderData.SimpleColumnInfo.Key(getLogger(), EnumFacing.Axis.Y, textures);
        }
    }

    public final double cactusStemRadius = 0.4375;
    public final List<Geometry.Rotation> cactusArmRotation;

    public final ResourceHandler.IconHolder iconCross = iconStatic(BetterFoliageMod.LEGACY_DOMAIN, "blocks/better_cactus");
    public final ResourceHandler.IconSet iconArm = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "blocks/better_cactus_arm_%d");

    public final ResourceHandler.ModelHolder modelStem;
    public final ResourceHandler.ModelSet modelCross;
    public final ResourceHandler.ModelSet modelArm;

    public RenderCactus() {
        super(BetterFoliageMod.MOD_ID);
        List<Geometry.Rotation> rotations = new ArrayList<Geometry.Rotation>();
        for (EnumFacing facing : Arrays.asList(NORTH, SOUTH, EAST, WEST)) {
            rotations.add(Geometry.Rotation.rot90[facing.ordinal()]);
        }
        cactusArmRotation = rotations;

        modelStem = model(new Consumer<Model>() {
            @Override
            public void accept(Model model) {
                Model.Quad top = model.horizontalRectangle(-cactusStemRadius, -cactusStemRadius, cactusStemRadius, cactusStemRadius, 0.5)
                    .scaleUV(cactusStemRadius * 2.0);
                for (Model.Quad quad : Arrays.asList(top.flipped().move(mods.octarinecore.Utils.Pair.of(1.0, DOWN)), top)) {
                    model.add(quad
                        .setAoShader(Shading.faceOrientedAuto(null, Shaders.cornerAo(EnumFacing.Axis.Y), null))
                        .setFlatShader(Shading.faceOrientedAuto(null, Shaders.cornerFlat, null)));
                }
                model.addAll(Utils.toCross(
                    model.verticalRectangle(-0.5, cactusStemRadius, 0.5, cactusStemRadius, -0.5, 0.5)
                        .setAoShader(Shading.faceOrientedAuto(null, Shaders.cornerAo(EnumFacing.Axis.Y), null))
                        .setFlatShader(Shading.faceOrientedAuto(null, Shaders.cornerFlat, null)),
                    UP
                ));
            }
        });

        modelCross = modelSet(64, new ResourceHandler.ModelSetInit() {
            @Override
            public void init(Model model, final int modelIdx) {
                model.addAll(Utils.toCross(
                    model.verticalRectangle(-0.5, 0.5, 0.5, -0.5, -0.5 * 1.41, 0.5 * 1.41)
                        .setAoShader(Shading.edgeOrientedAuto(null, Shaders.cornerAoMaxGreen))
                        .setFlatShader(Shading.faceOrientedAuto(null, Shaders.cornerFlat, null))
                        .scale(1.4)
                        .transformV(new java.util.function.Function<Model.Vertex, Model.Vertex>() {
                            @Override
                            public Model.Vertex apply(Model.Vertex v) {
                                Geometry.Double3 perturb = Utils.xzDisk(modelIdx).times(Config.INSTANCE.cactus.sizeVariation.get());
                                Geometry.Double3 offset = v.uv.u < 0.0 ? perturb : perturb.unaryMinus();
                                return new Model.Vertex(v.xyz.plus(offset), v.uv, v.aoShader, v.flatShader);
                            }
                        }),
                    UP
                ));
            }
        });

        modelArm = modelSet(64, new ResourceHandler.ModelSetInit() {
            @Override
            public void init(Model model, final int modelIdx) {
                model.addAll(Utils.toCross(
                    model.verticalRectangle(-0.5, 0.5, 0.5, -0.5, 0.0, 1.0)
                        .scale(Config.INSTANCE.cactus.size.get())
                        .move(mods.octarinecore.Utils.Pair.of(0.5, UP))
                        .setAoShader(Shading.faceOrientedAuto(UP, Shaders.cornerAo(EnumFacing.Axis.Y), null))
                        .setFlatShader(Shading.faceOrientedAuto(UP, Shaders.cornerFlat, null)),
                    UP,
                    new java.util.function.Function<Model.Quad, Model.Quad>() {
                        @Override
                        public Model.Quad apply(Model.Quad quad) {
                            return quad.move(Utils.xzDisk(modelIdx).times(Config.INSTANCE.cactus.hOffset.get()));
                        }
                    }
                ));
            }
        });
    }

    @Override
    public void afterPreStitch() {
        Client.log(Level.INFO, "Registered " + iconArm.num + " cactus arm textures");
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        return Config.INSTANCE.enabled.get() && Config.INSTANCE.cactus.enabled.get()
            && Config.INSTANCE.blocks.cactus.matchesClass(ctx.block());
    }

    @Override
    public boolean render(final BlockContext ctx, BlockRendererDispatcher dispatcher, BufferBuilder renderer, BlockRenderLayer layer) {
        if (!Utils.isCutout(layer)) return false;

        modelRenderer().updateShading(Geometry.Int3.zero, ModelRenderer.allFaces);
        final RenderData.ColumnTextureInfo icons = StandardCactusRegistry.INSTANCE.get(ctx);
        if (icons == null) return renderWorldBlockBase(ctx, dispatcher, renderer, null);

        modelRenderer().render(renderer, modelStem.model, Geometry.Rotation.identity, ctx.blockCenter(), false,
            mods.betterfoliage.client.render.column.AbstractRenderer.alwaysQuad(),
            new ModelRenderer.QuadIconResolver() {
                @Override
                public TextureAtlasSprite apply(ModelRenderer.ShadingContext shading, int qi, Model.Quad q) {
                    if (qi == 0) return icons.getBottom().apply(shading, qi, q);
                    if (qi == 1) return icons.getTop().apply(shading, qi, q);
                    return icons.getSide().apply(shading, qi, q);
                }
            },
            cactusPost
        );
        modelRenderer().render(renderer, modelCross.get(ctx.random(0)), Geometry.Rotation.identity, ctx.blockCenter(), false,
            mods.betterfoliage.client.render.column.AbstractRenderer.alwaysQuad(),
            new ModelRenderer.QuadIconResolver() {
                @Override
                public TextureAtlasSprite apply(ModelRenderer.ShadingContext shading, int qi, Model.Quad q) {
                    return iconCross.icon;
                }
            },
            cactusPost
        );
        modelRenderer().render(renderer, modelArm.get(ctx.random(1)), cactusArmRotation.get(ctx.random(2) % 4), ctx.blockCenter(), false,
            mods.betterfoliage.client.render.column.AbstractRenderer.alwaysQuad(),
            new ModelRenderer.QuadIconResolver() {
                @Override
                public TextureAtlasSprite apply(ModelRenderer.ShadingContext shading, int qi, Model.Quad q) {
                    return iconArm.get(ctx.random(3));
                }
            },
            cactusPost
        );
        return true;
    }

    private static final ModelRenderer.PostProcessLambda cactusPost = new ModelRenderer.PostProcessLambda() {
        @Override
        public void apply(ModelRenderer.RenderVertex vertex, ModelRenderer.ShadingContext ctx, int quadIdx, Model.Quad quad, int vertIdx, Model.Vertex vert) {
            if (vertex.red + vertex.green + vertex.blue <= 0.001f) {
                vertex.red = 1.0f;
                vertex.green = 1.0f;
                vertex.blue = 1.0f;
            }
        }
    };
}
