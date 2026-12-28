package mods.betterfoliage.client.integration;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.betterfoliage.client.render.RenderLog;
import mods.betterfoliage.client.render.column.RenderData;
import mods.betterfoliage.client.texture.LeafRegistry;
import mods.betterfoliage.loader.Refs;
import mods.octarinecore.Utils;
import mods.octarinecore.client.resource.ModelProcessor;
import mods.octarinecore.metaprog.Reflection;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Logger;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@SideOnly(Side.CLIENT)
public final class ForestryIntegration {

    public static final Reflection.ClassRef TextureLeaves = new Reflection.ClassRef("forestry.arboriculture.models.TextureLeaves");
    public static final Reflection.FieldRef TeLleafTextures = new Reflection.FieldRef(TextureLeaves, "leafTextures", Refs.Map);
    public static final Reflection.FieldRef TeLplain = new Reflection.FieldRef(TextureLeaves, "plain", Refs.ResourceLocation);
    public static final Reflection.FieldRef TeLfancy = new Reflection.FieldRef(TextureLeaves, "fancy", Refs.ResourceLocation);
    public static final Reflection.FieldRef TeLpollplain = new Reflection.FieldRef(TextureLeaves, "pollinatedPlain", Refs.ResourceLocation);
    public static final Reflection.FieldRef TeLpollfancy = new Reflection.FieldRef(TextureLeaves, "pollinatedFancy", Refs.ResourceLocation);
    public static final Reflection.ClassRef TileLeaves = new Reflection.ClassRef("forestry.arboriculture.tiles.TileLeaves");
    public static final Reflection.ClassRef BlockAbstractLeaves = new Reflection.ClassRef("forestry.arboriculture.blocks.BlockAbstractLeaves");
    public static final Reflection.ClassRef BlockDecorativeLeaves = new Reflection.ClassRef("forestry.arboriculture.blocks.BlockDecorativeLeaves");
    public static final Reflection.MethodRef TiLgetLeaveSprite = new Reflection.MethodRef(TileLeaves, "getLeaveSprite", Refs.ResourceLocation, Reflection.ClassRef.boolean_);

    public static final Reflection.ClassRef PropertyWoodType = new Reflection.ClassRef("forestry.arboriculture.blocks.PropertyWoodType");
    public static final Reflection.ClassRef IWoodType = new Reflection.ClassRef("forestry.api.arboriculture.IWoodType");
    public static final Reflection.MethodRef barkTex = new Reflection.MethodRef(IWoodType, "getBarkTexture", Refs.String);
    public static final Reflection.MethodRef heartTex = new Reflection.MethodRef(IWoodType, "getHeartTexture", Refs.String);

    public static final Reflection.ClassRef PropertyTreeType = new Reflection.ClassRef("forestry.arboriculture.blocks.PropertyTreeType");
    public static final Reflection.ClassRef TreeDefinition = new Reflection.ClassRef("forestry.arboriculture.genetics.TreeDefinition");
    public static final Reflection.ClassRef IAlleleTreeSpecies = new Reflection.ClassRef("forestry.api.arboriculture.IAlleleTreeSpecies");
    public static final Reflection.ClassRef ILeafSpriteProvider = new Reflection.ClassRef("forestry.api.arboriculture.ILeafSpriteProvider");
    public static final Reflection.FieldRef TdSpecies = new Reflection.FieldRef(TreeDefinition, "species", IAlleleTreeSpecies);
    public static final Reflection.MethodRef getLeafSpriteProvider = new Reflection.MethodRef(IAlleleTreeSpecies, "getLeafSpriteProvider", ILeafSpriteProvider);
    public static final Reflection.MethodRef getSprite = new Reflection.MethodRef(ILeafSpriteProvider, "getSprite", Refs.ResourceLocation, Reflection.ClassRef.boolean_, Reflection.ClassRef.boolean_);

    public static final ForestryIntegration INSTANCE = new ForestryIntegration();

    private ForestryIntegration() {
        if (Loader.isModLoaded("forestry") && Reflection.allAvailable(TiLgetLeaveSprite, getLeafSpriteProvider, getSprite)) {
            Client.log(Level.INFO, "Forestry support initialized");
            LeafRegistry.INSTANCE.addRegistry(ForestryLeafRegistry.INSTANCE);
            RenderLog.LogRegistry.INSTANCE.addRegistry(ForestryLogRegistry.INSTANCE);
        }
    }

    public static class ForestryLeafRegistry implements ModelProcessor.ModelRenderRegistry<LeafRegistry.LeafInfo> {
        public static final ForestryLeafRegistry INSTANCE = new ForestryLeafRegistry();
        public final Logger logger = BetterFoliageMod.logDetail;
        public final Map<ResourceLocation, ModelProcessor.ModelRenderKey<LeafRegistry.LeafInfo>> textureToKey =
            new HashMap<ResourceLocation, ModelProcessor.ModelRenderKey<LeafRegistry.LeafInfo>>();
        public Map<ResourceLocation, LeafRegistry.LeafInfo> textureToValue = Collections.emptyMap();

        @Override
        public LeafRegistry.LeafInfo get(IBlockState state, IBlockAccess world, BlockPos pos) {
            // Called for every meshed block; skip anything that is not a Forestry leaf.
            if (!BlockAbstractLeaves.isInstance(state.getBlock()) && !BlockDecorativeLeaves.isInstance(state.getBlock())) {
                return null;
            }
            for (Map.Entry<IProperty<?>, Comparable<?>> entry : state.getProperties().entrySet()) {
                if (PropertyTreeType.isInstance(entry.getKey()) && TreeDefinition.isInstance(entry.getValue())) {
                    Object species = TdSpecies.get(entry.getValue());
                    Object spriteProvider = getLeafSpriteProvider.invoke(species);
                    Object textureLoc = getSprite.invoke(spriteProvider, false, Minecraft.isFancyGraphicsEnabled());
                    return textureToValue.get(textureLoc);
                }
            }

            TileEntity tile = Utils.getTileEntitySafe(world, pos);
            if (tile == null) return null;
            if (!TileLeaves.isInstance(tile)) return null;
            Object textureLoc = TiLgetLeaveSprite.invoke(tile, Minecraft.isFancyGraphicsEnabled());
            if (textureLoc == null) return null;
            return textureToValue.get(textureLoc);
        }

        @SubscribeEvent
        public void handlePreStitch(TextureStitchEvent.Pre event) {
            textureToValue = Collections.emptyMap();
            @SuppressWarnings("unchecked")
            Map<Object, Object> allLeaves = (Map<Object, Object>) TeLleafTextures.getStatic();
            if (allLeaves == null) return;
            for (Map.Entry<Object, Object> entry : allLeaves.entrySet()) {
                logger.log(Level.DEBUG, "ForestryLeavesSupport: base leaf type " + entry.getKey().toString());
                List<ResourceLocation> textures = Arrays.asList(
                    (ResourceLocation) TeLplain.get(entry.getValue()),
                    (ResourceLocation) TeLfancy.get(entry.getValue()),
                    (ResourceLocation) TeLpollplain.get(entry.getValue()),
                    (ResourceLocation) TeLpollfancy.get(entry.getValue())
                );
                for (ResourceLocation textureLocation : textures) {
                    LeafRegistry.StandardLeafKey key = new LeafRegistry.StandardLeafKey(logger, textureLocation.toString());
                    key.onPreStitch(event.getMap());
                    textureToKey.put(textureLocation, key);
                }
            }
        }

        @SubscribeEvent(priority = EventPriority.LOW)
        public void handlePostStitch(TextureStitchEvent.Post event) {
            Map<ResourceLocation, LeafRegistry.LeafInfo> next = new HashMap<ResourceLocation, LeafRegistry.LeafInfo>();
            for (Map.Entry<ResourceLocation, ModelProcessor.ModelRenderKey<LeafRegistry.LeafInfo>> entry : textureToKey.entrySet()) {
                next.put(entry.getKey(), entry.getValue().resolveSprites(event.getMap()));
            }
            textureToValue = next;
            textureToKey.clear();
        }
    }

    public static class ForestryLogRegistry extends ModelProcessor.ModelRenderRegistryBase<RenderData.ColumnTextureInfo> {
        public static final ForestryLogRegistry INSTANCE = new ForestryLogRegistry();

        @Override
        public Logger getLogger() {
            return BetterFoliageMod.logDetail;
        }

        @Override
        protected boolean shouldInspect(IBlockState state) {
            return Config.INSTANCE.blocks.logClasses.matchesClass(state.getBlock());
        }

        @Override
        public ModelProcessor.ModelRenderKey<RenderData.ColumnTextureInfo> processModel(IBlockState state, ModelResourceLocation modelLoc, IModel model) {
            if (!Config.INSTANCE.blocks.logClasses.matchesClass(state.getBlock())) return null;

            Map.Entry<IProperty<?>, Comparable<?>> woodType = null;
            for (Map.Entry<IProperty<?>, Comparable<?>> entry : state.getProperties().entrySet()) {
                if (PropertyWoodType.isInstance(entry.getKey()) && IWoodType.isInstance(entry.getValue())) {
                    woodType = entry;
                    break;
                }
            }
            if (woodType == null) return null;

            getLogger().log(Level.DEBUG, "ForestryLogRegistry: block state " + state);
            getLogger().log(Level.DEBUG, "ForestryLogRegistry:     variant " + woodType.getValue());

            String bark = (String) barkTex.invoke(woodType.getValue());
            String heart = (String) heartTex.invoke(woodType.getValue());

            getLogger().log(Level.DEBUG, "ForestryLogSupport:    textures [heart=" + heart + ", bark=" + bark + "]");
            if (bark != null && heart != null) {
                return new RenderData.SimpleColumnInfo.Key(getLogger(), RenderLog.getAxis(state), Arrays.asList(heart, heart, bark));
            }
            return null;
        }
    }
}
