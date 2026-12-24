package mods.betterfoliage.client.render;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.integration.ShadersModIntegration;
import mods.betterfoliage.client.texture.LeafRegistry;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Geometry;
import mods.octarinecore.client.render.RenderBlocks;
import mods.octarinecore.client.render.Shaders;
import mods.octarinecore.client.resource.ResourceHandler.IconSet;
import mods.octarinecore.client.resource.ResourceHandler.ModelHolder;
import mods.octarinecore.client.resource.ResourceHandler.VectorSet;
import net.minecraft.block.material.Material;

import static mods.betterfoliage.client.render.Utils.denseLeavesRot;
import static mods.betterfoliage.client.render.Utils.normalLeavesRot;
import static mods.betterfoliage.client.render.Utils.toCross;
import static mods.betterfoliage.client.render.Utils.up1;
import static mods.betterfoliage.client.render.Utils.whitewash;
import static mods.octarinecore.Utils.PI2;
import static mods.octarinecore.Utils.random;
import static mods.octarinecore.client.render.AbstractBlockRenderingHandler.modelRenderer;
import static mods.octarinecore.client.render.Geometry.vec;
import static mods.octarinecore.client.render.ModelRenderer.noPost;
import static mods.octarinecore.client.render.Shaders.cornerAoMaxGreen;
import static mods.octarinecore.client.render.Shading.edgeOrientedAuto;
import static net.minecraftforge.common.util.ForgeDirection.DOWN;
import static net.minecraftforge.common.util.ForgeDirection.UP;

public class RenderLeaves extends AbstractBlockRenderingHandler {

    public final ModelHolder leavesModel = model(m -> {
        toCross(
            m.verticalRectangle(-0.5, 0.5, 0.5, -0.5, -0.5 * 1.41, 0.5 * 1.41)
                .setAoShader(edgeOrientedAuto(cornerAoMaxGreen))
                .setFlatShader(new Shaders.FlatOffset(Geometry.Int3.zero))
                .scale(Config.leaves.size.get()),
            UP
        ).forEach(quad -> quad.addTo(m));
    });
    public final IconSet snowedIcon = iconSet(BetterFoliageMod.LEGACY_DOMAIN, "better_leaves_snowed_%d");

    public final VectorSet perturbs = vectorSet(64, idx -> {
        double angle = PI2 * idx / 64.0;
        return new Geometry.Double3(Math.cos(angle), 0.0, Math.sin(angle)).times(Config.leaves.hOffset.get())
            .plus(vec(UP).times(random(-1.0, 1.0) * Config.leaves.vOffset.get()));
    });

    public RenderLeaves() {
        super(BetterFoliageMod.MOD_ID);
    }

    @Override
    public boolean isEligible(BlockContext ctx) {
        return Config.enabled.get() &&
            Config.leaves.enabled.get() &&
            ctx.cameraDistance() < Config.leaves.distance.get() &&
            Config.blocks.leaves.matchesID(ctx.block());
    }

    @Override
    public boolean render(BlockContext ctx, net.minecraft.client.renderer.RenderBlocks parent) {
        Material material = ctx.block(up1).getMaterial();
        boolean isSnowed = material == Material.snow || material == Material.craftedSnow;

        if (renderWorldBlockBase(parent, RenderBlocks.alwaysRender)) return true;

        final LeafRegistry.LeafInfo leafInfo = LeafRegistry.leaves.get(ctx.icon(DOWN));
        if (leafInfo != null) {
            ShadersModIntegration.leaves(() -> {
                Integer[] rand = ctx.semiRandomArray(2);
                Geometry.Rotation[] rotations = Config.leaves.dense.get() ? denseLeavesRot : normalLeavesRot;
                for (Geometry.Rotation rotation : rotations) {
                    modelRenderer().render(
                        leavesModel.model,
                        rotation,
                        ctx.blockCenter().plus(perturbs.get(rand[0])),
                        (sctx, qi, q) -> leafInfo.roundLeafTexture,
                        q -> rand[1],
                        noPost
                    );
                }
                if (isSnowed && Config.leaves.snowEnabled.get()) {
                    modelRenderer().render(
                        leavesModel.model,
                        Geometry.Rotation.identity,
                        ctx.blockCenter().plus(perturbs.get(rand[0])),
                        (sctx, qi, q) -> snowedIcon.get(rand[1]),
                        q -> 0,
                        whitewash
                    );
                }
            });
        }

        return true;
    }
}
