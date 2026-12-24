package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.integration.ShadersModIntegration;
import mods.betterfoliage.client.integration.TFCIntegration;
import mods.betterfoliage.client.texture.GrassRegistry;
import mods.octarinecore.Utils;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Geometry;
import mods.octarinecore.client.render.Model;
import mods.octarinecore.client.render.RenderBlocks;
import mods.octarinecore.client.resource.ResourceHandler.IconHolder;
import mods.octarinecore.client.resource.ResourceHandler.IconSet;
import mods.octarinecore.client.resource.ResourceHandler.ModelSet;
import net.minecraft.util.IIcon;
import org.apache.logging.log4j.Level;

import static mods.betterfoliage.client.render.Utils.down1;
import static mods.betterfoliage.client.render.Utils.isSnow;
import static mods.betterfoliage.client.render.Utils.snowOffset;
import static mods.betterfoliage.client.render.Utils.toCross;
import static mods.betterfoliage.client.render.Utils.up1;
import static mods.betterfoliage.client.render.Utils.whitewash;
import static mods.betterfoliage.client.render.Utils.xzDisk;
import static mods.octarinecore.Utils.random;
import static mods.octarinecore.client.render.AbstractBlockRenderingHandler.modelRenderer;
import static mods.octarinecore.client.render.Geometry.forgeDirs;
import static mods.octarinecore.client.render.Geometry.offset;
import static mods.octarinecore.client.render.Model.fullCube;
import static mods.octarinecore.client.render.ModelRenderer.noPost;
import static mods.octarinecore.client.render.Shaders.cornerAo;
import static mods.octarinecore.client.render.Shaders.cornerFlat;
import static mods.octarinecore.client.render.Shading.faceOrientedAuto;
import static net.minecraftforge.common.util.ForgeDirection.UP;

public class RenderGrass extends AbstractBlockRenderingHandler {

    public static void grassTopQuads(Model model, int modelIdx) {
        toCross(
            model.verticalRectangle(-0.5, 0.5, 0.5, -0.5, 0.5, 0.5 + random(Config.shortGrass.heightMin.get(), Config.shortGrass.heightMax.get()))
                .setAoShader(faceOrientedAuto(UP, cornerAo(Geometry.Axis.Y)))
                .setFlatShader(faceOrientedAuto(UP, cornerFlat)),
            UP,
            it -> it.move(xzDisk(modelIdx).times(Config.shortGrass.hOffset.get()))
        ).forEach(quad -> quad.addTo(model));
    }

    public final IconSet normalIcons = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "better_grass_long_%d");
    public final IconSet snowedIcons = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "better_grass_snowed_%d");
    public final IconHolder normalGenIcon = iconStatic(Client.genGrass.generatedResource("minecraft:tallgrass", Utils.pair("snowed", false)));
    public final IconHolder snowedGenIcon = iconStatic(Client.genGrass.generatedResource("minecraft:tallgrass", Utils.pair("snowed", true)));

    public final ModelSet grassModels = modelSet(64, RenderGrass::grassTopQuads);

    public RenderGrass() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public void afterStitch() {
        Client.log(Level.INFO, "Registered " + normalIcons.num + " grass textures");
        Client.log(Level.INFO, "Registered " + snowedIcons.num + " snowed grass textures");
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        return Config.enabled.get() &&
            ctx.cameraDistance() < Config.shortGrass.distance.get() &&
            (Config.shortGrass.grassEnabled.get() || Config.connectedGrass.enabled.get()) &&
            Config.blocks.grass.matchesID(ctx.block());
    }

    @Override
    public boolean render(BlockContext ctx, net.minecraft.client.renderer.RenderBlocks parent) {
        boolean isConnected = Config.blocks.dirt.matchesID(ctx.block(down1)) || Config.blocks.grass.matchesID(ctx.block(down1));
        boolean isSnowed = isSnow(ctx.block(up1));
        boolean connectedGrass = isConnected && Config.connectedGrass.enabled.get() && (!isSnowed || Config.connectedGrass.snowEnabled.get());

        GrassRegistry.GrassInfo grassInfo = GrassRegistry.grass.get(ctx.icon(UP));
        if (grassInfo == null) {
            renderWorldBlockBase(parent, RenderBlocks.alwaysRender);
            return true;
        }
        IIcon cubeTexture = isSnowed ? ctx.icon(UP, up1) : grassInfo.grassTopTexture;
        final int blockColor = ctx.blockColor();

        if (connectedGrass) {
            if (renderWorldBlockBase(parent, RenderBlocks.neverRender)) return true;

            final boolean[] isHidden = new boolean[forgeDirs.length];
            for (int i = 0; i < forgeDirs.length; i++) {
                isHidden[i] = !ctx.shouldRenderSide(offset(forgeDirs[i]), forgeDirs[i].getOpposite());
            }

            ShadersModIntegration.renderAs(ctx.block(), () -> {
                modelRenderer().render(
                    fullCube,
                    Geometry.Rotation.identity,
                    ctx.blockCenter(),
                    false,
                    (qi, q) -> !isHidden[qi],
                    (sctx, qi, q) -> cubeTexture,
                    q -> 2,
                    (vertex, sctx, qi, q, vi, v) -> {
                        if (isSnowed) {
                            if (!sctx.aoEnabled) vertex.setGrey(1.4f);
                        } else if (qi != UP.ordinal() && sctx.aoEnabled) {
                            vertex.multiplyColor(blockColor);
                        }
                    }
                );
            });
        } else {
            if (renderWorldBlockBase(parent, RenderBlocks.alwaysRender)) return true;
        }

        if (!Config.shortGrass.grassEnabled.get()) return true;
        if (isSnowed && !Config.shortGrass.snowEnabled.get()) return true;
        if (ctx.block(up1).isOpaqueCube()) return true;

        final IconSet iconset = isSnowed ? snowedIcons : normalIcons;
        final IconHolder iconGen = isSnowed ? snowedGenIcon : normalGenIcon;
        final Integer[] rand = ctx.semiRandomArray(2);

        ShadersModIntegration.grass(Config.shortGrass.shaderWind.get(), () -> {
            modelRenderer().render(
                grassModels.get(rand[0]),
                Geometry.Rotation.identity,
                ctx.blockCenter().plus(isSnowed ? snowOffset : Geometry.Double3.zero()),
                Config.shortGrass.useGenerated.get()
                    ? (sctx, qi, q) -> iconGen.icon
                    : (sctx, qi, q) -> iconset.get(rand[qi & 1]),
                q -> 0,
                isSnowed ? whitewash
                    : grassInfo.overrideColor != null ? (vertex, sctx, qi, q, vi, v) -> vertex.multiplyColor(grassInfo.overrideColor)
                    : TFCIntegration.grass.matchesID(ctx.block()) ? (vertex, sctx, qi, q, vi, v) -> vertex.multiplyColor(blockColor)
                    : noPost
            );
        });

        return true;
    }
}
