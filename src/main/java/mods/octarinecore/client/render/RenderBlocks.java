package mods.octarinecore.client.render;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.client.registry.RenderingRegistry;
import mods.betterfoliage.client.integration.ShadersModIntegration;
import net.minecraft.block.Block;
import net.minecraft.util.IIcon;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static mods.octarinecore.client.render.Geometry.faceCorners;
import static mods.octarinecore.metaprog.Reflection.reflectField;
import static mods.octarinecore.metaprog.Reflection.reflectStaticField;
import static net.minecraftforge.common.util.ForgeDirection.DOWN;
import static net.minecraftforge.common.util.ForgeDirection.EAST;
import static net.minecraftforge.common.util.ForgeDirection.NORTH;
import static net.minecraftforge.common.util.ForgeDirection.SOUTH;
import static net.minecraftforge.common.util.ForgeDirection.UP;
import static net.minecraftforge.common.util.ForgeDirection.WEST;

public final class RenderBlocks {
    private RenderBlocks() {}

    @SuppressWarnings("unchecked")
    public static final Map<Integer, ISimpleBlockRenderingHandler> renderingHandlers =
        (Map<Integer, ISimpleBlockRenderingHandler>) reflectField(
            (Object) reflectStaticField(RenderingRegistry.class, "INSTANCE"),
            "blockRenderers"
        );

    public interface FaceRenderPredicate {
        boolean apply(ShadingCapture ctx, ForgeDirection face, int pass, IIcon icon);
    }

    public static final FaceRenderPredicate alwaysRender = (ctx, face, pass, icon) -> true;
    public static final FaceRenderPredicate neverRender = (ctx, face, pass, icon) -> false;

    public static class ExtendedRenderBlocks extends net.minecraft.client.renderer.RenderBlocks {
        public final ShadingCapture capture = new ShadingCapture();

        @Override
        public void renderFaceXPos(Block block, double x, double y, double z, IIcon icon) {
            renderFace(EAST, block, x, y, z, icon);
        }

        @Override
        public void renderFaceXNeg(Block block, double x, double y, double z, IIcon icon) {
            renderFace(WEST, block, x, y, z, icon);
        }

        @Override
        public void renderFaceYPos(Block block, double x, double y, double z, IIcon icon) {
            renderFace(UP, block, x, y, z, icon);
        }

        @Override
        public void renderFaceYNeg(Block block, double x, double y, double z, IIcon icon) {
            renderFace(DOWN, block, x, y, z, icon);
        }

        @Override
        public void renderFaceZPos(Block block, double x, double y, double z, IIcon icon) {
            renderFace(SOUTH, block, x, y, z, icon);
        }

        @Override
        public void renderFaceZNeg(Block block, double x, double y, double z, IIcon icon) {
            renderFace(NORTH, block, x, y, z, icon);
        }

        public void renderFace(ForgeDirection face, Block block, double x, double y, double z, IIcon icon) {
            if (capture.isCorrectPass(face)) {
                // Fancy biome blending defers the foliage tint and writes it into the AO color
                // fields before this face runs. The tessellator color is still white at that point.
                if (ShadersModIntegration.shaderSeparateAo() && !enableAO) saveShaderShading(face, block, x, y, z);
                else saveAllShading(face);
                capture.icons[face.ordinal()] = icon;
            }
            if (capture.renderCallback.apply(capture, face, capture.passes[face.ordinal()], icon)) {
                switch (face) {
                    case EAST: super.renderFaceXPos(block, x, y, z, icon); break;
                    case WEST: super.renderFaceXNeg(block, x, y, z, icon); break;
                    case UP: super.renderFaceYPos(block, x, y, z, icon); break;
                    case DOWN: super.renderFaceYNeg(block, x, y, z, icon); break;
                    case SOUTH: super.renderFaceZPos(block, x, y, z, icon); break;
                    case NORTH: super.renderFaceZNeg(block, x, y, z, icon); break;
                    default: break;
                }
            }
        }

        public void saveTopLeft(ForgeDirection face, mods.octarinecore.Utils.Pair<ForgeDirection, ForgeDirection> corner) {
            capture.aoShading(face, corner.first, corner.second)
                .set(brightnessTopLeft, colorRedTopLeft, colorGreenTopLeft, colorBlueTopLeft);
        }

        public void saveTopRight(ForgeDirection face, mods.octarinecore.Utils.Pair<ForgeDirection, ForgeDirection> corner) {
            capture.aoShading(face, corner.first, corner.second)
                .set(brightnessTopRight, colorRedTopRight, colorGreenTopRight, colorBlueTopRight);
        }

        public void saveBottomLeft(ForgeDirection face, mods.octarinecore.Utils.Pair<ForgeDirection, ForgeDirection> corner) {
            capture.aoShading(face, corner.first, corner.second)
                .set(brightnessBottomLeft, colorRedBottomLeft, colorGreenBottomLeft, colorBlueBottomLeft);
        }

        public void saveBottomRight(ForgeDirection face, mods.octarinecore.Utils.Pair<ForgeDirection, ForgeDirection> corner) {
            capture.aoShading(face, corner.first, corner.second)
                .set(brightnessBottomRight, colorRedBottomRight, colorGreenBottomRight, colorBlueBottomRight);
        }

        public void saveAllShading(ForgeDirection face) {
            saveTopLeft(face, faceCorners.get(face.ordinal()).topLeft);
            saveTopRight(face, faceCorners.get(face.ordinal()).topRight);
            saveBottomLeft(face, faceCorners.get(face.ordinal()).bottomLeft);
            saveBottomRight(face, faceCorners.get(face.ordinal()).bottomRight);
        }

        public void saveShaderShading(ForgeDirection face, Block block, double x, double y, double z) {
            int[] brightness = new int[1];
            float[] rgb = new float[3];
            if (!ShadersModIntegration.readShaderFaceShading(brightness, rgb)) {
                int ix = (int) x;
                int iy = (int) y;
                int iz = (int) z;
                brightness[0] = block.getMixedBrightnessForBlock(blockAccess, ix, iy, iz);
                int color = block.colorMultiplier(blockAccess, ix, iy, iz);
                rgb[0] = ((color >> 16) & 255) / 255.0f;
                rgb[1] = ((color >> 8) & 255) / 255.0f;
                rgb[2] = (color & 255) / 255.0f;
            }
            capture.aoShading(face, faceCorners.get(face.ordinal()).topLeft.first, faceCorners.get(face.ordinal()).topLeft.second)
                .set(brightness[0], rgb[0], rgb[1], rgb[2]);
            capture.aoShading(face, faceCorners.get(face.ordinal()).topRight.first, faceCorners.get(face.ordinal()).topRight.second)
                .set(brightness[0], rgb[0], rgb[1], rgb[2]);
            capture.aoShading(face, faceCorners.get(face.ordinal()).bottomLeft.first, faceCorners.get(face.ordinal()).bottomLeft.second)
                .set(brightness[0], rgb[0], rgb[1], rgb[2]);
            capture.aoShading(face, faceCorners.get(face.ordinal()).bottomRight.first, faceCorners.get(face.ordinal()).bottomRight.second)
                .set(brightness[0], rgb[0], rgb[1], rgb[2]);
        }
    }

    public static class ShadingCapture {
        public final Shading.AoData[] aoShadings = new Shading.AoData[6 * 6 * 6];
        public List<Shading.AoData> shadingsList = new ArrayList<Shading.AoData>();
        public final IIcon[] icons = new IIcon[6];
        public final int[] passes = new int[6];
        public FaceRenderPredicate renderCallback = alwaysRender;

        public ShadingCapture() {
            for (int i1 = 0; i1 <= 5; i1++) {
                for (int i2 = 0; i2 <= 5; i2++) {
                    for (int i3 = i2; i3 <= 5; i3++) {
                        aoShadings[cornerId(i1, i2, i3)] = new Shading.AoData();
                    }
                }
            }
            for (Shading.AoData data : aoShadings) {
                if (data != null) shadingsList.add(data);
            }
        }

        public Shading.AoData aoShading(ForgeDirection face, ForgeDirection corner1, ForgeDirection corner2) {
            return aoShadings[cornerId(face, corner1, corner2)];
        }

        public boolean isCorrectPass(ForgeDirection face) {
            return passes[face.ordinal()]-- > 0;
        }

        public void reset(int targetPass) {
            for (Shading.AoData data : shadingsList) data.reset();
            for (int idx = 0; idx <= 5; idx++) {
                icons[idx] = null;
                passes[idx] = targetPass;
            }
        }

        protected int cornerId(int face, int corner1, int corner2) {
            return corner2 > corner1 ? 36 * face + 6 * corner1 + corner2 : 36 * face + 6 * corner2 + corner1;
        }

        protected int cornerId(ForgeDirection face, ForgeDirection corner1, ForgeDirection corner2) {
            return cornerId(face.ordinal(), corner1.ordinal(), corner2.ordinal());
        }
    }
}
