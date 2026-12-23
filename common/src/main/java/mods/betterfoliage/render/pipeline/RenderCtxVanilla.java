package mods.betterfoliage.render.pipeline;

import com.mojang.blaze3d.vertex.QuadInstance;
import mods.betterfoliage.chunk.BlockContext;
import mods.betterfoliage.model.HalfBaked.HalfBakedQuad;
import mods.betterfoliage.model.Quads;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lights the quads of a special model and passes them to a block quad output.
 * The output picks the chunk layer of each quad from the quad itself.
 */
public class RenderCtxVanilla extends RenderCtxBase {
    private static final ThreadLocal<RandomSource> RANDOM = ThreadLocal.withInitial(RandomSource::create);

    public final BlockQuadOutput output;
    /** Position of the block in the coordinates of the output */
    public final float x, y, z;
    private final QuadInstance instance = new QuadInstance();

    private RenderCtxVanilla(
            BlockContext.BlockCtx blockCtx,
            BlockQuadOutput output,
            float x, float y, float z,
            RandomSource random) {
        super(blockCtx, true, random);
        this.output = output;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    public void renderQuad(HalfBakedQuad quad) {
        vertexLighter.updateLightmapAndColor(quad, lightingData);
        // the quad's own colour is the same on all corners
        Quads.Color color = quad.raw.verts[0].color;
        float red = lightingData.tint[0] * color.red / 255.0f;
        float green = lightingData.tint[1] * color.green / 255.0f;
        float blue = lightingData.tint[2] * color.blue / 255.0f;
        instance.setColor(ARGB.colorFromFloat(1.0f, Math.min(red, 1.0f), Math.min(green, 1.0f), Math.min(blue, 1.0f)));
        for (int vertex = 0; vertex < 4; vertex++) {
            float brightness = Math.max(0.0f, Math.min(lightingData.colorMultiplier[vertex], 1.0f));
            instance.setBrightness(vertex, (short) Math.round(brightness * 255.0f));
            instance.setLightCoords(vertex, lightingData.packedLight[vertex]);
        }
        output.put(x, y, z, quad.baked, instance);
    }

    public static boolean render(
            SpecialRenderModel model,
            BlockAndTintGetter world,
            BlockState state,
            BlockPos pos,
            BlockQuadOutput output,
            float x, float y, float z) {
        BlockPos blockPos = pos.immutable();
        long seed = state.getSeed(blockPos);
        RandomSource random = RANDOM.get();
        BlockContext.BasicBlockCtx blockCtx = new BlockContext.BasicBlockCtx(world, blockPos);

        random.setSeed(seed);
        Object data = model.prepare(blockCtx, random);
        random.setSeed(seed);
        RenderCtxVanilla ctx = new RenderCtxVanilla(blockCtx, output, x, y, z, random);
        model.render(ctx, data);
        return ctx.hasRendered;
    }
}
