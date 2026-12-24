package mods.betterfoliage.loader;

import cpw.mods.fml.relauncher.FMLInjectionData;
import mods.octarinecore.metaprog.Reflection.ClassRef;
import mods.octarinecore.metaprog.Reflection.FieldRef;
import mods.octarinecore.metaprog.Reflection.MethodRef;

public class Refs {
    public static final Refs INSTANCE = new Refs();

    public final String mcVersion = FMLInjectionData.data()[4].toString();

    public final ClassRef Map = new ClassRef("java.util.Map");
    public final ClassRef List = new ClassRef("java.util.List");

    public final ClassRef IBlockAccess = new ClassRef("net.minecraft.world.IBlockAccess", "ahl");

    public final ClassRef Block = new ClassRef("net.minecraft.block.Block", "aji");
    public final MethodRef getAmbientOcclusionLightValue = new MethodRef(Block, "getAmbientOcclusionLightValue", "func_149685_I", "I", ClassRef.float_);
    public final MethodRef getUseNeighborBrightness = new MethodRef(Block, "getUseNeighborBrightness", "func_149710_n", "n", ClassRef.boolean_);
    public final MethodRef shouldSideBeRendered = new MethodRef(Block, "shouldSideBeRendered", "func_149646_a", "a", ClassRef.boolean_, IBlockAccess, ClassRef.int_, ClassRef.int_, ClassRef.int_, ClassRef.int_);

    public final ClassRef RenderBlocks = new ClassRef("net.minecraft.client.renderer.RenderBlocks", "blm");
    public final FieldRef blockAccess = new FieldRef(RenderBlocks, "blockAccess", null, "a", IBlockAccess);
    public final MethodRef renderBlockByRenderType = new MethodRef(RenderBlocks, "renderBlockByRenderType", null, "b", ClassRef.boolean_, Block, ClassRef.int_, ClassRef.int_, ClassRef.int_);

    public final ClassRef WorldClient = new ClassRef("net.minecraft.client.multiplayer.WorldClient", "bjf");
    public final MethodRef doVoidFogParticles = new MethodRef(WorldClient, "doVoidFogParticles", null, "C", ClassRef.void_, ClassRef.int_, ClassRef.int_, ClassRef.int_);

    public final ClassRef World = new ClassRef("net.minecraft.world.World", "ahb");

    public final ClassRef TextureMap = new ClassRef("net.minecraft.client.renderer.texture.TextureMap", "bpr");
    public final FieldRef mapRegisteredSprites = new FieldRef(TextureMap, "mapRegisteredSprites", "field_110574_e", "bpr", Map);

    public final ClassRef IMetadataSerializer = new ClassRef("net.minecraft.client.resources.data.IMetadataSerializer", "brw");
    public final ClassRef SimpleReloadableResourceManager = new ClassRef("net.minecraft.client.resources.SimpleReloadableResourceManager", "brg");
    public final FieldRef metadataSerializer = new FieldRef(SimpleReloadableResourceManager, "rmMetadataSerializer", "field_110547_c", "f", IMetadataSerializer);

    public final ClassRef IIcon = new ClassRef("net.minecraft.util.IIcon", "rf");
    public final ClassRef TextureAtlasSprite = new ClassRef("net.minecraft.client.renderer.texture.TextureAtlasSprite", "bqd");

    public final ClassRef BetterFoliageHooks = new ClassRef("mods.betterfoliage.client.Hooks");
    public final MethodRef getAmbientOcclusionLightValueOverride = new MethodRef(BetterFoliageHooks, "getAmbientOcclusionLightValueOverride", ClassRef.float_, ClassRef.float_, Block);
    public final MethodRef getUseNeighborBrightnessOverride = new MethodRef(BetterFoliageHooks, "getUseNeighborBrightnessOverride", ClassRef.boolean_, ClassRef.boolean_, Block);
    public final MethodRef shouldRenderBlockSideOverride = new MethodRef(BetterFoliageHooks, "shouldRenderBlockSideOverride", ClassRef.boolean_, ClassRef.boolean_, IBlockAccess, ClassRef.int_, ClassRef.int_, ClassRef.int_, ClassRef.int_);
    public final MethodRef getRenderTypeOverride = new MethodRef(BetterFoliageHooks, "getRenderTypeOverride", ClassRef.int_, IBlockAccess, ClassRef.int_, ClassRef.int_, ClassRef.int_, Block, ClassRef.int_);
    public final MethodRef onRandomDisplayTick = new MethodRef(BetterFoliageHooks, "onRandomDisplayTick", ClassRef.void_, Block, World, ClassRef.int_, ClassRef.int_, ClassRef.int_);

    public final ClassRef Shaders = new ClassRef("shadersmodcore.client.Shaders");
    public final MethodRef pushEntity = new MethodRef(Shaders, "pushEntity", ClassRef.void_, RenderBlocks, Block, ClassRef.int_, ClassRef.int_, ClassRef.int_);
    public final MethodRef pushEntity_I = new MethodRef(Shaders, "pushEntity", ClassRef.void_, ClassRef.int_);
    public final MethodRef popEntity = new MethodRef(Shaders, "popEntity", ClassRef.void_);

    public final ClassRef ShadersModIntegration = new ClassRef("mods.betterfoliage.client.integration.ShadersModIntegration");
    public final MethodRef getBlockIdOverride = new MethodRef(ShadersModIntegration, "getBlockIdOverride", ClassRef.int_, ClassRef.int_, Block);

    public final ClassRef ConnectedTextures = new ClassRef("ConnectedTextures");
    public final MethodRef getConnectedTexture = new MethodRef(ConnectedTextures, "getConnectedTexture", IIcon, IBlockAccess, Block, ClassRef.int_, ClassRef.int_, ClassRef.int_, ClassRef.int_, IIcon);
    public final FieldRef CTblockProperties = new FieldRef(ConnectedTextures, "blockProperties", null);
    public final FieldRef CTtileProperties = new FieldRef(ConnectedTextures, "tileProperties", null);

    public final ClassRef ConnectedProperties = new ClassRef("ConnectedProperties");
    public final FieldRef CPmatchBlocks = new FieldRef(ConnectedProperties, "matchBlocks", null);
    public final FieldRef CPmatchTileIcons = new FieldRef(ConnectedProperties, "matchTileIcons", null);
    public final FieldRef CPtileIcons = new FieldRef(ConnectedProperties, "tileIcons", null);

    public final ClassRef CLCLoadingPlugin = new ClassRef("coloredlightscore.src.asm.ColoredLightsCoreLoadingPlugin");
}
