package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Geometry;
import mods.octarinecore.client.render.Model;
import mods.octarinecore.client.render.RenderBlocks;
import mods.octarinecore.client.resource.ResourceHandler.IconHolder;
import mods.octarinecore.client.resource.ResourceHandler.IconSet;
import mods.octarinecore.client.resource.ResourceHandler.ModelHolder;
import mods.octarinecore.client.resource.ResourceHandler.ModelSet;
import net.minecraftforge.common.util.ForgeDirection;
import org.apache.logging.log4j.Level;

import static mods.betterfoliage.client.render.Utils.toCross;
import static mods.betterfoliage.client.render.Utils.xzDisk;
import static mods.octarinecore.Utils.pair;
import static mods.octarinecore.client.render.AbstractBlockRenderingHandler.modelRenderer;
import static mods.octarinecore.client.render.Geometry.forgeDirs;
import static mods.octarinecore.client.render.ModelRenderer.noPost;
import static mods.octarinecore.client.render.Shaders.cornerAo;
import static mods.octarinecore.client.render.Shaders.cornerAoMaxGreen;
import static mods.octarinecore.client.render.Shading.edgeOrientedAuto;
import static mods.octarinecore.client.render.Shading.faceOrientedAuto;
import static net.minecraftforge.common.util.ForgeDirection.DOWN;
import static net.minecraftforge.common.util.ForgeDirection.EAST;
import static net.minecraftforge.common.util.ForgeDirection.NORTH;
import static net.minecraftforge.common.util.ForgeDirection.SOUTH;
import static net.minecraftforge.common.util.ForgeDirection.UP;
import static net.minecraftforge.common.util.ForgeDirection.WEST;

public class RenderCactus extends AbstractBlockRenderingHandler {

    public final double cactusStemRadius = 0.4375;
    public final Geometry.Rotation[] cactusArmRotation;

    public final IconHolder iconCross = iconStatic(BetterFoliageMod.LEGACY_DOMAIN, "better_cactus");
    public final IconSet iconArm = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "better_cactus_arm_%d");

    public final ModelHolder modelStem;
    public final ModelSet modelCross;
    public final ModelSet modelArm;

    public RenderCactus() {
        super(BetterFoliageMod.MOD_ID);
        ForgeDirection[] dirs = new ForgeDirection[] { NORTH, SOUTH, EAST, WEST };
        cactusArmRotation = new Geometry.Rotation[dirs.length];
        for (int i = 0; i < dirs.length; i++) {
            cactusArmRotation[i] = Geometry.Rotation.rot90[dirs[i].ordinal()];
        }

        modelStem = model(m -> {
            Model.Quad top = m.horizontalRectangle(-cactusStemRadius, -cactusStemRadius, cactusStemRadius, cactusStemRadius, 0.5)
                .scaleUV(cactusStemRadius * 2.0);
            top.flipped().move(pair(1.0, DOWN))
                .setAoShader(faceOrientedAuto(cornerAo(Geometry.Axis.Y), null))
                .addTo(m);
            top.setAoShader(faceOrientedAuto(cornerAo(Geometry.Axis.Y), null)).addTo(m);

            toCross(
                m.verticalRectangle(-0.5, cactusStemRadius, 0.5, cactusStemRadius, -0.5, 0.5)
                    .setAoShader(faceOrientedAuto(cornerAo(Geometry.Axis.Y), null)),
                UP
            ).forEach(quad -> quad.addTo(m));
        });
        modelCross = modelSet(64, (m, modelIdx) -> {
            toCross(
                m.verticalRectangle(-0.5, 0.5, 0.5, -0.5, -0.5 * 1.41, 0.5 * 1.41)
                    .setAoShader(edgeOrientedAuto(cornerAoMaxGreen))
                    .scale(1.4)
                    .transformV(v -> {
                        Geometry.Double3 perturb = xzDisk(modelIdx).times(Config.cactus.sizeVariation.get());
                        Geometry.Double3 offset = v.uv.u < 0.0 ? perturb : perturb.unaryMinus();
                        return new Model.Vertex(v.xyz.plus(offset), v.uv, v.aoShader);
                    }),
                UP
            ).forEach(quad -> quad.addTo(m));
        });
        modelArm = modelSet(64, (m, modelIdx) -> {
            toCross(
                m.verticalRectangle(-0.5, 0.5, 0.5, -0.5, 0.0, 1.0)
                    .scale(Config.cactus.size.get())
                    .move(pair(0.5, UP))
                    .setAoShader(faceOrientedAuto(UP, cornerAo(Geometry.Axis.Y), null)),
                UP,
                it -> it.move(xzDisk(modelIdx).times(Config.cactus.hOffset.get()))
            ).forEach(quad -> quad.addTo(m));
        });
    }

    @Override
    public void afterStitch() {
        Client.log(Level.INFO, "Registered " + iconArm.num + " cactus arm textures");
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        return Config.enabled.get() && Config.cactus.enabled.get() &&
            ctx.cameraDistance() < Config.cactus.distance.get() &&
            Config.blocks.cactus.matchesID(ctx.block());
    }

    @Override
    public boolean render(BlockContext ctx, net.minecraft.client.renderer.RenderBlocks parent) {
        if (renderWorldBlockBase(parent, RenderBlocks.neverRender)) return true;

        modelRenderer().render(
            modelStem.model,
            Geometry.Rotation.identity,
            ctx.blockCenter(),
            (sctx, qi, q) -> sctx.icon(forgeDirs[qi]),
            q -> 0,
            noPost
        );
        modelRenderer().render(
            modelCross.get(ctx.random(0)),
            Geometry.Rotation.identity,
            ctx.blockCenter(),
            (sctx, qi, q) -> iconCross.icon,
            q -> 0,
            noPost
        );
        modelRenderer().render(
            modelArm.get(ctx.random(1)),
            cactusArmRotation[ctx.random(2) % 4],
            ctx.blockCenter(),
            (sctx, qi, q) -> iconArm.get(ctx.random(3)),
            q -> 0,
            noPost
        );
        return true;
    }
}
