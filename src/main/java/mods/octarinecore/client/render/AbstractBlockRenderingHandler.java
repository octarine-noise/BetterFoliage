package mods.octarinecore.client.render;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.client.registry.RenderingRegistry;
import mods.betterfoliage.client.integration.OptifineCTM;
import mods.betterfoliage.loader.Refs;
import mods.octarinecore.Utils;
import mods.octarinecore.client.resource.ResourceHandler;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.function.Predicate;

import static mods.octarinecore.client.render.Geometry.forgeDirOffsets;
import static mods.octarinecore.client.render.RenderBlocks.renderingHandlers;

public abstract class AbstractBlockRenderingHandler extends ResourceHandler implements ISimpleBlockRenderingHandler {

    public static final Utils.ThreadLocalDelegate<RenderBlocks.ExtendedRenderBlocks> renderBlocks =
        new Utils.ThreadLocalDelegate<RenderBlocks.ExtendedRenderBlocks>(RenderBlocks.ExtendedRenderBlocks::new);

    public static final Utils.ThreadLocalDelegate<BlockContext> blockContext =
        new Utils.ThreadLocalDelegate<BlockContext>(BlockContext::new);

    public static final Utils.ThreadLocalDelegate<ModelRenderer> modelRenderer =
        new Utils.ThreadLocalDelegate<ModelRenderer>(ModelRenderer::new);

    public static RenderBlocks.ExtendedRenderBlocks renderBlocks() {
        return renderBlocks.get();
    }

    public static BlockContext blockContext() {
        return blockContext.get();
    }

    public static ModelRenderer modelRenderer() {
        return modelRenderer.get();
    }

    public final int id = RenderingRegistry.getNextAvailableRenderId();

    public AbstractBlockRenderingHandler(String modId) {
        super(modId);
        RenderingRegistry.registerBlockHandler(this);
    }

    public abstract boolean isEligible(BlockContext ctx);

    public abstract boolean render(BlockContext ctx, net.minecraft.client.renderer.RenderBlocks parent);

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId, net.minecraft.client.renderer.RenderBlocks parentRenderer) {
        renderBlocks().blockAccess = world;
        blockContext().set(world, x, y, z);
        return render(blockContext(), parentRenderer);
    }

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelId, net.minecraft.client.renderer.RenderBlocks renderer) {
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return true;
    }

    @Override
    public int getRenderId() {
        return id;
    }

    public boolean renderWorldBlockBase(RenderBlocks.FaceRenderPredicate face) {
        return renderWorldBlockBase(renderBlocks(), 1, defaultBlockRender(), face);
    }

    public boolean renderWorldBlockBase(net.minecraft.client.renderer.RenderBlocks parentRenderer, RenderBlocks.FaceRenderPredicate face) {
        return renderWorldBlockBase(parentRenderer, 1, defaultBlockRender(), face);
    }

    public boolean renderWorldBlockBase(net.minecraft.client.renderer.RenderBlocks parentRenderer, int targetPass, RenderBlocks.FaceRenderPredicate face) {
        return renderWorldBlockBase(parentRenderer, targetPass, defaultBlockRender(), face);
    }

    public boolean renderWorldBlockBase(
        net.minecraft.client.renderer.RenderBlocks parentRenderer,
        int targetPass,
        Runnable block,
        RenderBlocks.FaceRenderPredicate face
    ) {
        BlockContext ctx = blockContext();
        RenderBlocks.ExtendedRenderBlocks currentRenderBlocks = renderBlocks();

        if (parentRenderer.hasOverrideBlockTexture()) {
            parentRenderer.setRenderBoundsFromBlock(ctx.block());
            parentRenderer.renderStandardBlock(ctx.block(), ctx.x, ctx.y, ctx.z);
            return true;
        }

        currentRenderBlocks.capture.reset(targetPass);
        currentRenderBlocks.capture.renderCallback = face;
        currentRenderBlocks.setRenderBoundsFromBlock(ctx.block());
        ISimpleBlockRenderingHandler handler = renderingHandlers.get(ctx.block().getRenderType());
        if (handler != null && ctx.block().getRenderType() != 0) {
            handler.renderWorldBlock(ctx.world, ctx.x, ctx.y, ctx.z, ctx.block(), ctx.block().getRenderType(), currentRenderBlocks);
        } else {
            block.run();
        }
        return false;
    }

    private static Runnable defaultBlockRender() {
        return () -> {
            BlockContext ctx = blockContext();
            renderBlocks().renderStandardBlock(ctx.block(), ctx.x, ctx.y, ctx.z);
        };
    }

    public static class BlockContext {
        public IBlockAccess world = null;
        public int x = 0;
        public int y = 0;
        public int z = 0;

        public void set(IBlockAccess world, int x, int y, int z) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public Block block() {
            return world.getBlock(x, y, z);
        }

        public Block block(Geometry.Int3 offset) {
            return world.getBlock(x + offset.x, y + offset.y, z + offset.z);
        }

        public int meta() {
            return world.getBlockMetadata(x, y, z);
        }

        public int meta(Geometry.Int3 offset) {
            return world.getBlockMetadata(x + offset.x, y + offset.y, z + offset.z);
        }

        public int blockColor() {
            return block().colorMultiplier(world, x, y, z);
        }

        public int blockColor(Geometry.Int3 offset) {
            return block(offset).colorMultiplier(world, x + offset.x, y + offset.y, z + offset.z);
        }

        public int blockBrightness() {
            return block().getMixedBrightnessForBlock(world, x, y, z);
        }

        public int blockBrightness(Geometry.Int3 offset) {
            int brightness = block(offset).getMixedBrightnessForBlock(world, x + offset.x, y + offset.y, z + offset.z);
            return mods.betterfoliage.client.Hooks.overrideRoundLogSampleBrightness(
                world, x, y, z, offset.x, offset.y, offset.z, brightness
            );
        }

        public boolean shouldRenderSide(Geometry.Int3 offset, ForgeDirection side) {
            return block().shouldSideBeRendered(world, x + offset.x, y + offset.y, z + offset.z, side.ordinal());
        }

        public int biomeId() {
            return world.getBiomeGenForCoords(x, z).biomeID;
        }

        public IIcon icon(ForgeDirection face) {
            return icon(face, Geometry.Int3.zero);
        }

        public IIcon icon(ForgeDirection face, Geometry.Int3 offset) {
            IIcon icon = block(offset).getIcon(world, x + offset.x, y + offset.y, z + offset.z, face.ordinal());
            if (!OptifineCTM.isAvailable()) return icon;
            return (IIcon) Refs.INSTANCE.getConnectedTexture.invokeStatic(world, block(offset), x + offset.x, y + offset.y, z + offset.z, face.ordinal(), icon);
        }

        public Geometry.Double3 blockCenter() {
            return new Geometry.Double3(x + 0.5, y + 0.5, z + 0.5);
        }

        public boolean isSurroundedBy(Predicate<Block> predicate) {
            for (Geometry.Int3 offset : forgeDirOffsets) {
                if (!predicate.test(block(offset))) return false;
            }
            return true;
        }

        public int random(int seed) {
            int value = (x * x + y * y + z * z + x * y + y * z + z * x + (seed * seed)) & 63;
            value = (3 * x * value + 5 * y * value + 7 * z * value + (11 * seed)) & 63;
            return value;
        }

        public Integer[] semiRandomArray(int num) {
            Integer[] result = new Integer[num];
            for (int i = 0; i < num; i++) result[i] = random(i);
            return result;
        }

        public int cameraDistance() {
            if (Minecraft.getMinecraft().renderViewEntity == null) return 0;
            net.minecraft.entity.Entity camera = Minecraft.getMinecraft().renderViewEntity;
            return Math.abs(x - MathHelper.floor_double(camera.posX))
                + Math.abs(y - MathHelper.floor_double(camera.posY))
                + Math.abs(z - MathHelper.floor_double(camera.posZ));
        }
    }
}
