package mods.betterfoliage.client.render.column;

import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Model;
import mods.octarinecore.client.render.ModelRenderer;
import mods.octarinecore.client.resource.ModelProcessor;
import mods.octarinecore.client.resource.Utils;
import mods.octarinecore.common.Geometry;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

public final class RenderData {

    private RenderData() {}

    @SideOnly(Side.CLIENT)
    public interface ColumnTextureInfo {
        EnumFacing.Axis getAxis();
        ModelRenderer.QuadIconResolver getTop();
        ModelRenderer.QuadIconResolver getBottom();
        ModelRenderer.QuadIconResolver getSide();
    }

    @SideOnly(Side.CLIENT)
    public static class SimpleColumnInfo implements ColumnTextureInfo {
        public final EnumFacing.Axis axis;
        public final TextureAtlasSprite topTexture;
        public final TextureAtlasSprite bottomTexture;
        public final List<TextureAtlasSprite> sideTextures;
        public final int[] dirToIdx = new int[] { 0, 1, 2, 4, 3, 5 };

        public SimpleColumnInfo(EnumFacing.Axis axis, TextureAtlasSprite topTexture, TextureAtlasSprite bottomTexture, List<TextureAtlasSprite> sideTextures) {
            this.axis = axis;
            this.topTexture = topTexture;
            this.bottomTexture = bottomTexture;
            this.sideTextures = sideTextures;
        }

        @Override
        public EnumFacing.Axis getAxis() {
            return axis;
        }

        @Override
        public ModelRenderer.QuadIconResolver getTop() {
            return new ModelRenderer.QuadIconResolver() {
                @Override
                public TextureAtlasSprite apply(ModelRenderer.ShadingContext ctx, int idx, Model.Quad quad) {
                    return topTexture;
                }
            };
        }

        @Override
        public ModelRenderer.QuadIconResolver getBottom() {
            return new ModelRenderer.QuadIconResolver() {
                @Override
                public TextureAtlasSprite apply(ModelRenderer.ShadingContext ctx, int idx, Model.Quad quad) {
                    return bottomTexture;
                }
            };
        }

        @Override
        public ModelRenderer.QuadIconResolver getSide() {
            return new ModelRenderer.QuadIconResolver() {
                @Override
                public TextureAtlasSprite apply(ModelRenderer.ShadingContext ctx, int idx, Model.Quad quad) {
                    EnumFacing worldFace = Geometry.rotate((idx & 1) == 0 ? EnumFacing.SOUTH : EnumFacing.EAST, ctx.rotation);
                    int sideIdx = sideTextures.size() > 1
                        ? (AbstractBlockRenderingHandler.blockContext().random(1) + dirToIdx[worldFace.ordinal()]) % sideTextures.size()
                        : 0;
                    return sideTextures.get(sideIdx);
                }
            };
        }

        public static class Key implements ModelProcessor.ModelRenderKey<ColumnTextureInfo> {
            public final Logger logger;
            public final EnumFacing.Axis axis;
            public final List<String> textures;

            public Key(Logger logger, EnumFacing.Axis axis, List<String> textures) {
                this.logger = logger;
                this.axis = axis;
                this.textures = textures;
            }

            @Override
            public Logger getLogger() {
                return logger;
            }

            @Override
            public ColumnTextureInfo resolveSprites(TextureMap atlas) {
                TextureAtlasSprite top = Utils.get(atlas, textures.get(0));
                TextureAtlasSprite bottom = Utils.get(atlas, textures.get(1));
                List<TextureAtlasSprite> sides = new ArrayList<TextureAtlasSprite>();
                for (int i = 2; i < textures.size(); i++) {
                    TextureAtlasSprite sprite = Utils.get(atlas, textures.get(i));
                    sides.add(sprite != null ? sprite : atlas.getMissingSprite());
                }
                return new SimpleColumnInfo(
                    axis,
                    top != null ? top : atlas.getMissingSprite(),
                    bottom != null ? bottom : atlas.getMissingSprite(),
                    sides
                );
            }
        }
    }
}
