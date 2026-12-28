package mods.betterfoliage.client.integration;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.render.RenderLog;
import mods.betterfoliage.client.render.column.RenderData;
import mods.betterfoliage.client.texture.LeafRegistry;
import mods.betterfoliage.loader.Refs;
import mods.octarinecore.client.render.AbstractBlockRenderingHandler;
import mods.octarinecore.client.render.Model;
import mods.octarinecore.client.render.ModelRenderer;
import mods.octarinecore.client.resource.ModelProcessor;
import mods.octarinecore.client.resource.Utils;
import mods.octarinecore.common.Geometry;
import mods.octarinecore.metaprog.Reflection;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.ModelBlock;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class RubberIntegration {

    private RubberIntegration() {}

    @SideOnly(Side.CLIENT)
    public static final class IC2RubberIntegration {
        public static final Reflection.ClassRef BlockRubWood = new Reflection.ClassRef("ic2.core.block.BlockRubWood");
        public static final Reflection.ClassRef BlockRubberWood = new Reflection.ClassRef("ic2.core.block.resources.BlockRubberWood");
        public static final Reflection.ClassRef BlockRubberLeaves = new Reflection.ClassRef("ic2.core.block.resources.BlockRubberLeaves");
        public static final Reflection.MethodRef getTextureFromState = new Reflection.MethodRef(
            BlockRubberWood, "getTextureFromState", Refs.TextureAtlasSprite, Refs.IBlockState, Refs.EnumFacing);
        public static final IC2RubberIntegration INSTANCE = new IC2RubberIntegration();

        private IC2RubberIntegration() {
            if (!Loader.isModLoaded("ic2")) return;
            boolean experimental = Reflection.allAvailable(BlockRubWood);
            boolean classicWood = Reflection.allAvailable(BlockRubberWood, getTextureFromState);
            boolean classicLeaves = Reflection.allAvailable(BlockRubberLeaves);
            if (!experimental && !classicWood && !classicLeaves) return;

            Client.log(Level.INFO, "IC2 rubber support initialized");
            if (experimental) RenderLog.LogRegistry.INSTANCE.addRegistry(IC2LogSupport.INSTANCE);
            if (classicWood) RenderLog.LogRegistry.INSTANCE.addRegistry(IC2ClassicLogSupport.INSTANCE);
            if (classicLeaves) LeafRegistry.INSTANCE.addRegistry(IC2ClassicLeafRegistry.INSTANCE);
        }
    }

    @SideOnly(Side.CLIENT)
    public static final class TechRebornRubberIntegration {
        public static final Reflection.ClassRef BlockRubberLog = new Reflection.ClassRef("techreborn.blocks.BlockRubberLog");
        public static final TechRebornRubberIntegration INSTANCE = new TechRebornRubberIntegration();

        private TechRebornRubberIntegration() {
            if (Loader.isModLoaded("techreborn") && Reflection.allAvailable(BlockRubberLog)) {
                Client.log(Level.INFO, "TechReborn rubber support initialized");
                RenderLog.LogRegistry.INSTANCE.addRegistry(TechRebornLogSupport.INSTANCE);
            }
        }
    }

    public static class RubberLogInfo extends RenderData.SimpleColumnInfo {
        public final EnumFacing spotDir;
        public final TextureAtlasSprite spotTexture;

        public RubberLogInfo(EnumFacing.Axis axis, EnumFacing spotDir, TextureAtlasSprite topTexture, TextureAtlasSprite bottomTexture, TextureAtlasSprite spotTexture, List<TextureAtlasSprite> sideTextures) {
            super(axis, topTexture, bottomTexture, sideTextures);
            this.spotDir = spotDir;
            this.spotTexture = spotTexture;
        }

        @Override
        public ModelRenderer.QuadIconResolver getSide() {
            return new ModelRenderer.QuadIconResolver() {
                @Override
                public TextureAtlasSprite apply(ModelRenderer.ShadingContext ctx, int idx, Model.Quad quad) {
                    EnumFacing worldFace = Geometry.rotate((idx & 1) == 0 ? EnumFacing.SOUTH : EnumFacing.EAST, ctx.rotation);
                    if (worldFace == spotDir) return spotTexture;
                    int sideIdx = sideTextures.size() > 1
                        ? (AbstractBlockRenderingHandler.blockContext().random(1) + dirToIdx[worldFace.ordinal()]) % sideTextures.size()
                        : 0;
                    return sideTextures.get(sideIdx);
                }
            };
        }

        public static class Key implements ModelProcessor.ModelRenderKey<RenderData.ColumnTextureInfo> {
            public final Logger logger;
            public final EnumFacing.Axis axis;
            public final EnumFacing spotDir;
            public final List<String> textures;

            public Key(Logger logger, EnumFacing.Axis axis, EnumFacing spotDir, List<String> textures) {
                this.logger = logger;
                this.axis = axis;
                this.spotDir = spotDir;
                this.textures = textures;
            }

            @Override
            public Logger getLogger() {
                return logger;
            }

            @Override
            public RenderData.ColumnTextureInfo resolveSprites(TextureMap atlas) {
                TextureAtlasSprite t0 = Utils.get(atlas, textures.get(0));
                TextureAtlasSprite t1 = Utils.get(atlas, textures.get(1));
                TextureAtlasSprite t2 = Utils.get(atlas, textures.get(2));
                List<TextureAtlasSprite> sides = new ArrayList<TextureAtlasSprite>();
                for (int i = 3; i < textures.size(); i++) {
                    TextureAtlasSprite sprite = Utils.get(atlas, textures.get(i));
                    sides.add(sprite != null ? sprite : atlas.getMissingSprite());
                }
                return new RubberLogInfo(
                    axis, spotDir,
                    t0 != null ? t0 : atlas.getMissingSprite(),
                    t1 != null ? t1 : atlas.getMissingSprite(),
                    t2 != null ? t2 : atlas.getMissingSprite(),
                    sides
                );
            }
        }
    }

    public static class IC2LogSupport extends ModelProcessor.ModelRenderRegistryBase<RenderData.ColumnTextureInfo> {
        public static final IC2LogSupport INSTANCE = new IC2LogSupport();

        @Override
        public Logger getLogger() {
            return BetterFoliageMod.logDetail;
        }

        @Override
        protected boolean shouldInspect(IBlockState state) {
            return IC2RubberIntegration.BlockRubWood.isInstance(state.getBlock());
        }

        @Override
        public ModelProcessor.ModelRenderKey<RenderData.ColumnTextureInfo> processModel(IBlockState state, ModelResourceLocation modelLoc, IModel model) {
            if (!IC2RubberIntegration.BlockRubWood.isInstance(state.getBlock())) return null;
            List<mods.octarinecore.Utils.Pair<ModelBlock, ResourceLocation>> models = Utils.modelBlockAndLoc(model);
            if (models.isEmpty()) return null;
            mods.octarinecore.Utils.Pair<ModelBlock, ResourceLocation> blockLoc = models.get(0);
            String type = null;
            for (Map.Entry<?, ?> entry : state.getProperties().entrySet()) {
                if ("state".equals(((net.minecraft.block.properties.IProperty<?>) entry.getKey()).getName())) {
                    type = entry.getValue().toString();
                    break;
                }
            }
            if (type == null) return null;

            if (Utils.derivesFrom(blockLoc, new ResourceLocation("block/cube_column"))) {
                EnumFacing.Axis axis = null;
                if ("plain_y".equals(type)) axis = EnumFacing.Axis.Y;
                else if ("plain_x".equals(type)) axis = EnumFacing.Axis.X;
                else if ("plain_z".equals(type)) axis = EnumFacing.Axis.Z;
                List<String> textureNames = Arrays.asList(
                    blockLoc.first.resolveTextureName("end"),
                    blockLoc.first.resolveTextureName("end"),
                    blockLoc.first.resolveTextureName("side")
                );
                for (String name : textureNames) if ("missingno".equals(name)) return null;
                getLogger().log(Level.DEBUG, "IC2LogSupport: block state " + state.toString());
                getLogger().log(Level.DEBUG, "IC2LogSupport:             axis=" + axis + ", end=" + textureNames.get(0) + ", side=" + textureNames.get(2));
                return new RenderData.SimpleColumnInfo.Key(getLogger(), axis, textureNames);
            }

            EnumFacing spotDir = null;
            if ("dry_north".equals(type) || "wet_north".equals(type)) spotDir = EnumFacing.NORTH;
            else if ("dry_south".equals(type) || "wet_south".equals(type)) spotDir = EnumFacing.SOUTH;
            else if ("dry_west".equals(type) || "wet_west".equals(type)) spotDir = EnumFacing.WEST;
            else if ("dry_east".equals(type) || "wet_east".equals(type)) spotDir = EnumFacing.EAST;
            List<String> textureNames = Arrays.asList(
                blockLoc.first.resolveTextureName("up"),
                blockLoc.first.resolveTextureName("down"),
                blockLoc.first.resolveTextureName("north"),
                blockLoc.first.resolveTextureName("south")
            );
            for (String name : textureNames) if ("missingno".equals(name)) return null;
            getLogger().log(Level.DEBUG, "IC2LogSupport: block state " + state.toString());
            getLogger().log(Level.DEBUG, "IC2LogSupport:             spotDir=" + spotDir + ", up=" + textureNames.get(0) + ", down=" + textureNames.get(1) + ", side=" + textureNames.get(2) + ", spot=" + textureNames.get(3));
            return spotDir != null
                ? new RubberLogInfo.Key(getLogger(), EnumFacing.Axis.Y, spotDir, textureNames)
                : new RenderData.SimpleColumnInfo.Key(getLogger(), EnumFacing.Axis.Y, textureNames);
        }
    }

    public static class IC2ClassicLogSupport extends ModelProcessor.ModelRenderRegistryBase<RenderData.ColumnTextureInfo> {
        public static final IC2ClassicLogSupport INSTANCE = new IC2ClassicLogSupport();

        @Override
        public Logger getLogger() {
            return BetterFoliageMod.logDetail;
        }

        @Override
        protected boolean shouldInspect(IBlockState state) {
            return IC2RubberIntegration.BlockRubberWood.isInstance(state.getBlock());
        }

        @Override
        public ModelProcessor.ModelRenderKey<RenderData.ColumnTextureInfo> processModel(IBlockState state, ModelResourceLocation modelLoc, IModel model) {
            if (!IC2RubberIntegration.BlockRubberWood.isInstance(state.getBlock())) return null;

            EnumFacing.Axis axis = RenderLog.getAxis(state);
            if (axis == null) axis = EnumFacing.Axis.Y;

            boolean resin = false;
            EnumFacing spotDir = null;
            for (Map.Entry<IProperty<?>, Comparable<?>> entry : state.getProperties().entrySet()) {
                String name = entry.getKey().getName();
                if ("resin".equals(name) && Boolean.TRUE.equals(entry.getValue())) resin = true;
                if ("resinfacing".equals(name) && entry.getValue() instanceof EnumFacing) {
                    spotDir = (EnumFacing) entry.getValue();
                }
            }
            if (!resin || axis != EnumFacing.Axis.Y) spotDir = null;

            getLogger().log(Level.DEBUG, "IC2ClassicLogSupport: block state " + state);
            getLogger().log(Level.DEBUG, "IC2ClassicLogSupport:             axis=" + axis + ", spotDir=" + spotDir);
            return new IC2ClassicLogKey(getLogger(), state, axis, spotDir);
        }
    }

    public static class IC2ClassicLogKey implements ModelProcessor.ModelRenderKey<RenderData.ColumnTextureInfo> {
        public final Logger logger;
        public final IBlockState state;
        public final EnumFacing.Axis axis;
        public final EnumFacing spotDir;

        public IC2ClassicLogKey(Logger logger, IBlockState state, EnumFacing.Axis axis, EnumFacing spotDir) {
            this.logger = logger;
            this.state = state;
            this.axis = axis;
            this.spotDir = spotDir;
        }

        @Override
        public Logger getLogger() {
            return logger;
        }

        @Override
        public RenderData.ColumnTextureInfo resolveSprites(TextureMap atlas) {
            TextureAtlasSprite end = sprite(state, EnumFacing.UP, atlas);
            TextureAtlasSprite bottom = sprite(state, EnumFacing.DOWN, atlas);
            EnumFacing sideFace = EnumFacing.NORTH;
            if (spotDir != null && spotDir.getAxis() != EnumFacing.Axis.Y) sideFace = spotDir.rotateY();
            TextureAtlasSprite side = sprite(state, sideFace, atlas);
            if (spotDir != null) {
                TextureAtlasSprite spot = sprite(state, spotDir, atlas);
                return new RubberLogInfo(axis, spotDir, end, bottom, spot, Arrays.asList(side));
            }
            return new RenderData.SimpleColumnInfo(axis, end, bottom, Arrays.asList(side));
        }

        private static TextureAtlasSprite sprite(IBlockState state, EnumFacing face, TextureMap atlas) {
            Object value = IC2RubberIntegration.getTextureFromState.invoke(state.getBlock(), state, face);
            return value instanceof TextureAtlasSprite ? (TextureAtlasSprite) value : atlas.getMissingSprite();
        }
    }

    public static class IC2ClassicLeafRegistry extends ModelProcessor.ModelRenderRegistryBase<LeafRegistry.LeafInfo> {
        public static final IC2ClassicLeafRegistry INSTANCE = new IC2ClassicLeafRegistry();

        @Override
        public Logger getLogger() {
            return BetterFoliageMod.logDetail;
        }

        @Override
        protected boolean shouldInspect(IBlockState state) {
            return IC2RubberIntegration.BlockRubberLeaves.isInstance(state.getBlock());
        }

        @Override
        public ModelProcessor.ModelRenderKey<LeafRegistry.LeafInfo> processModel(IBlockState state, ModelResourceLocation modelLoc, IModel model) {
            if (!IC2RubberIntegration.BlockRubberLeaves.isInstance(state.getBlock())) return null;
            getLogger().log(Level.DEBUG, "IC2ClassicLeafRegistry: block state " + state);
            getLogger().log(Level.DEBUG, "IC2ClassicLeafRegistry:             texture=minecraft:blocks/leaves_birch");
            return new LeafRegistry.StandardLeafKey(getLogger(), "minecraft:blocks/leaves_birch");
        }
    }

    public static class TechRebornLogSupport extends ModelProcessor.ModelRenderRegistryBase<RenderData.ColumnTextureInfo> {
        public static final TechRebornLogSupport INSTANCE = new TechRebornLogSupport();

        @Override
        public Logger getLogger() {
            return BetterFoliageMod.logDetail;
        }

        @Override
        protected boolean shouldInspect(IBlockState state) {
            return TechRebornRubberIntegration.BlockRubberLog.isInstance(state.getBlock());
        }

        @Override
        public ModelProcessor.ModelRenderKey<RenderData.ColumnTextureInfo> processModel(IBlockState state, ModelResourceLocation modelLoc, IModel model) {
            if (!TechRebornRubberIntegration.BlockRubberLog.isInstance(state.getBlock())) return null;
            List<mods.octarinecore.Utils.Pair<ModelBlock, ResourceLocation>> models = Utils.modelBlockAndLoc(model);
            if (models.isEmpty()) return null;
            mods.octarinecore.Utils.Pair<ModelBlock, ResourceLocation> blockLoc = models.get(0);

            Boolean hasSap = null;
            EnumFacing sapSide = null;
            for (Map.Entry<?, ?> entry : state.getProperties().entrySet()) {
                String name = ((net.minecraft.block.properties.IProperty<?>) entry.getKey()).getName();
                if ("hassap".equals(name) && entry.getValue() instanceof Boolean) hasSap = (Boolean) entry.getValue();
                if ("sapside".equals(name) && entry.getValue() instanceof EnumFacing) sapSide = (EnumFacing) entry.getValue();
            }
            if (hasSap == null || sapSide == null) return null;

            getLogger().log(Level.DEBUG, getLogName() + ": block state " + state);
            if (hasSap) {
                List<String> textureNames = Arrays.asList(
                    blockLoc.first.resolveTextureName("end"),
                    blockLoc.first.resolveTextureName("end"),
                    blockLoc.first.resolveTextureName("sapside"),
                    blockLoc.first.resolveTextureName("side")
                );
                getLogger().log(Level.DEBUG, getLogName() + ":             spotDir=" + sapSide + ", end=" + textureNames.get(0) + ", side=" + textureNames.get(2) + ", spot=" + textureNames.get(3));
                boolean allPresent = true;
                for (String name : textureNames) if ("missingno".equals(name)) allPresent = false;
                if (allPresent) return new RubberLogInfo.Key(getLogger(), EnumFacing.Axis.Y, sapSide, textureNames);
            } else {
                List<String> textureNames = Arrays.asList(
                    blockLoc.first.resolveTextureName("end"),
                    blockLoc.first.resolveTextureName("end"),
                    blockLoc.first.resolveTextureName("side")
                );
                getLogger().log(Level.DEBUG, getLogName() + ":             end=" + textureNames.get(0) + ", side=" + textureNames.get(2));
                boolean allPresent = true;
                for (String name : textureNames) if ("missingno".equals(name)) allPresent = false;
                if (allPresent) return new RenderData.SimpleColumnInfo.Key(getLogger(), EnumFacing.Axis.Y, textureNames);
            }
            return null;
        }
    }
}
