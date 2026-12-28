package mods.betterfoliage.loader;

import mods.octarinecore.metaprog.Reflection;
import net.minecraftforge.fml.relauncher.FMLInjectionData;

/** Singleton object holding references to foreign code elements. */
public final class Refs {

    private Refs() {}

    public static final String mcVersion = FMLInjectionData.data()[4].toString();

    public static final Reflection.ClassRef Object = new Reflection.ClassRef("java.lang.Object");
    public static final Reflection.ClassRef String = new Reflection.ClassRef("java.lang.String");
    public static final Reflection.ClassRef Map = new Reflection.ClassRef("java.util.Map");
    public static final Reflection.ClassRef List = new Reflection.ClassRef("java.util.List");
    public static final Reflection.ClassRef Random = new Reflection.ClassRef("java.util.Random");

    public static final Reflection.ClassRef IBlockAccess = new Reflection.ClassRef("net.minecraft.world.IBlockAccess");
    public static final Reflection.ClassRef IBlockState = new Reflection.ClassRef("net.minecraft.block.state.IBlockState");
    public static final Reflection.ClassRef BlockStateBase = new Reflection.ClassRef("net.minecraft.block.state.BlockStateBase");
    public static final Reflection.ClassRef BlockPos = new Reflection.ClassRef("net.minecraft.util.math.BlockPos");
    public static final Reflection.ClassRef MutableBlockPos = new Reflection.ClassRef("net.minecraft.util.math.BlockPos$MutableBlockPos");
    public static final Reflection.ClassRef PooledMutableBlockPos = new Reflection.ClassRef("net.minecraft.util.math.BlockPos$PooledMutableBlockPos");
    public static final Reflection.MethodRef pooledRetain = new Reflection.MethodRef(PooledMutableBlockPos, "retain", "func_185339_c", PooledMutableBlockPos, Reflection.ClassRef.int_, Reflection.ClassRef.int_, Reflection.ClassRef.int_);
    public static final Reflection.MethodRef pooledRelease = new Reflection.MethodRef(PooledMutableBlockPos, "release", "func_185344_t", Reflection.ClassRef.void_);

    public static final Reflection.ClassRef TextureUtil = new Reflection.ClassRef("net.minecraft.client.renderer.texture.TextureUtil");
    public static final Reflection.ClassRef intArray2 = new Reflection.ClassRefPrimitive("[[I", int[][].class);
    public static final Reflection.MethodRef generateMipmapData = new Reflection.MethodRef(TextureUtil, "generateMipmapData", "func_147949_a", intArray2, Reflection.ClassRef.int_, Reflection.ClassRef.int_, intArray2);
    public static final Reflection.MethodRef blendColors = new Reflection.MethodRef(TextureUtil, "blendColors", "func_147943_a", Reflection.ClassRef.int_, Reflection.ClassRef.int_, Reflection.ClassRef.int_, Reflection.ClassRef.int_, Reflection.ClassRef.int_, Reflection.ClassRef.boolean_);

    public static final Reflection.ClassRef ModelManager = new Reflection.ClassRef("net.minecraft.client.renderer.block.model.ModelManager");
    public static final Reflection.ClassRef IResourceManager = new Reflection.ClassRef("net.minecraft.client.resources.IResourceManager");
    public static final Reflection.MethodRef modelManagerReload = new Reflection.MethodRef(ModelManager, "onResourceManagerReload", "func_110549_a", Reflection.ClassRef.void_, IResourceManager);
    public static final Reflection.ClassRef Minecraft = new Reflection.ClassRef("net.minecraft.client.Minecraft");
    public static final Reflection.FieldRef minecraftModelManager = new Reflection.FieldRef(Minecraft, "modelManager", "field_175617_aL", ModelManager);

    public static final Reflection.ClassRef NothiriumVisibilityGraph = new Reflection.ClassRef("meldexun.nothirium.util.VisibilityGraph");
    public static final Reflection.ClassRef RegionRenderCacheBuilder = new Reflection.ClassRef("net.minecraft.client.renderer.RegionRenderCacheBuilder");
    public static final Reflection.ClassRef NothiriumRenderChunkTaskCompile = new Reflection.ClassRef("meldexun.nothirium.mc.renderer.chunk.RenderChunkTaskCompile");
    public static final Reflection.MethodRef nothiriumRenderBlockState = new Reflection.MethodRef(NothiriumRenderChunkTaskCompile, "renderBlockState", Reflection.ClassRef.void_, IBlockState, BlockPos, NothiriumVisibilityGraph, RegionRenderCacheBuilder);
    public static final Reflection.ClassRef BlockRenderLayer = new Reflection.ClassRef("net.minecraft.util.BlockRenderLayer");
    public static final Reflection.ClassRef EnumFacing = new Reflection.ClassRef("net.minecraft.util.EnumFacing");

    public static final Reflection.ClassRef World = new Reflection.ClassRef("net.minecraft.world.World");
    public static final Reflection.ClassRef WorldClient = new Reflection.ClassRef("net.minecraft.client.multiplayer.WorldClient");
    public static final Reflection.ClassRef ChunkCache = new Reflection.ClassRef("net.minecraft.world.ChunkCache");
    public static final Reflection.MethodRef worldCombinedLight = new Reflection.MethodRef(World, "getCombinedLight", "func_175626_b", Reflection.ClassRef.int_, BlockPos, Reflection.ClassRef.int_);
    public static final Reflection.MethodRef chunkCacheCombinedLight = new Reflection.MethodRef(ChunkCache, "getCombinedLight", "func_175626_b", Reflection.ClassRef.int_, BlockPos, Reflection.ClassRef.int_);
    public static final Reflection.MethodRef showBarrierParticles = new Reflection.MethodRef(WorldClient, "showBarrierParticles", "func_184153_a", Reflection.ClassRef.void_, Reflection.ClassRef.int_, Reflection.ClassRef.int_, Reflection.ClassRef.int_, Reflection.ClassRef.int_, Random, Reflection.ClassRef.boolean_, MutableBlockPos);

    public static final Reflection.ClassRef Block = new Reflection.ClassRef("net.minecraft.block.Block");
    public static final Reflection.ClassRef StateImplementation = new Reflection.ClassRef("net.minecraft.block.state.BlockStateContainer$StateImplementation");
    public static final Reflection.MethodRef canRenderInLayer = new Reflection.MethodRef(Block, "canRenderInLayer", Reflection.ClassRef.boolean_, IBlockState, BlockRenderLayer);
    public static final Reflection.MethodRef getAmbientOcclusionLightValue = new Reflection.MethodRef(StateImplementation, "getAmbientOcclusionLightValue", "func_185892_j", Reflection.ClassRef.float_);
    public static final Reflection.MethodRef useNeighborBrightness = new Reflection.MethodRef(StateImplementation, "useNeighborBrightness", "func_185916_f", Reflection.ClassRef.boolean_);
    public static final Reflection.MethodRef doesSideBlockRendering = new Reflection.MethodRef(StateImplementation, "doesSideBlockRendering", Reflection.ClassRef.boolean_, IBlockAccess, BlockPos, EnumFacing);
    public static final Reflection.MethodRef isOpaqueCube = new Reflection.MethodRef(StateImplementation, "isOpaqueCube", "func_185914_p", Reflection.ClassRef.boolean_);
    public static final Reflection.MethodRef randomDisplayTick = new Reflection.MethodRef(Block, "randomDisplayTick", "func_180655_c", Reflection.ClassRef.void_, IBlockState, World, BlockPos, Random);

    public static final Reflection.ClassRef BlockModelRenderer = new Reflection.ClassRef("net.minecraft.client.renderer.BlockModelRenderer");
    public static final Reflection.ClassRef AmbientOcclusionFace = new Reflection.ClassRef("net.minecraft.client.renderer.BlockModelRenderer$AmbientOcclusionFace");
    public static final Reflection.ClassRef ChunkCompileTaskGenerator = new Reflection.ClassRef("net.minecraft.client.renderer.chunk.ChunkCompileTaskGenerator");
    public static final Reflection.ClassRef BufferBuilder = new Reflection.ClassRef("net.minecraft.client.renderer.BufferBuilder");
    public static final Reflection.MethodRef AOF_constructor = new Reflection.MethodRef(AmbientOcclusionFace, "<init>", Reflection.ClassRef.void_, BlockModelRenderer);

    public static final Reflection.ClassRef RenderChunk = new Reflection.ClassRef("net.minecraft.client.renderer.chunk.RenderChunk");
    public static final Reflection.MethodRef rebuildChunk = new Reflection.MethodRef(RenderChunk, "rebuildChunk", "func_178581_b", Reflection.ClassRef.void_, Reflection.ClassRef.float_, Reflection.ClassRef.float_, Reflection.ClassRef.float_, ChunkCompileTaskGenerator);

    public static final Reflection.ClassRef BlockRendererDispatcher = new Reflection.ClassRef("net.minecraft.client.renderer.BlockRendererDispatcher");
    public static final Reflection.MethodRef renderBlock = new Reflection.MethodRef(BlockRendererDispatcher, "renderBlock", "func_175018_a", Reflection.ClassRef.boolean_, IBlockState, BlockPos, IBlockAccess, BufferBuilder);

    public static final Reflection.ClassRef TextureAtlasSprite = new Reflection.ClassRef("net.minecraft.client.renderer.texture.TextureAtlasSprite");

    public static final Reflection.ClassRef IRegistry = new Reflection.ClassRef("net.minecraft.util.registry.IRegistry");
    public static final Reflection.ClassRef ModelLoader = new Reflection.ClassRef("net.minecraftforge.client.model.ModelLoader");
    public static final Reflection.FieldRef stateModels = new Reflection.FieldRef(ModelLoader, "stateModels", Map);
    public static final Reflection.MethodRef setupModelRegistry = new Reflection.MethodRef(ModelLoader, "setupModelRegistry", "func_177570_a", IRegistry);

    public static final Reflection.ClassRef IModel = new Reflection.ClassRef("net.minecraftforge.client.model.IModel");
    public static final Reflection.ClassRef ModelBlock = new Reflection.ClassRef("net.minecraft.client.renderer.block.model.ModelBlock");
    public static final Reflection.ClassRef ResourceLocation = new Reflection.ClassRef("net.minecraft.util.ResourceLocation");
    public static final Reflection.ClassRef ModelResourceLocation = new Reflection.ClassRef("net.minecraft.client.renderer.block.model.ModelResourceLocation");
    public static final Reflection.ClassRef VanillaModelWrapper = new Reflection.ClassRef("net.minecraftforge.client.model.ModelLoader$VanillaModelWrapper");
    public static final Reflection.FieldRef model_VMW = new Reflection.FieldRef(VanillaModelWrapper, "model", ModelBlock);
    public static final Reflection.FieldRef location_VMW = new Reflection.FieldRef(VanillaModelWrapper, "location", ResourceLocation);
    public static final Reflection.ClassRef WeightedRandomModel = new Reflection.ClassRef("net.minecraftforge.client.model.ModelLoader$WeightedRandomModel");
    public static final Reflection.FieldRef models_WRM = new Reflection.FieldRef(WeightedRandomModel, "models", List);
    public static final Reflection.ClassRef MultiModel = new Reflection.ClassRef("net.minecraftforge.client.model.MultiModel");
    public static final Reflection.FieldRef base_MM = new Reflection.FieldRef(MultiModel, "base", IModel);
    public static final Reflection.ClassRef MultipartModel = new Reflection.ClassRef("net.minecraftforge.client.model.ModelLoader$MultipartModel");
    public static final Reflection.FieldRef partModels_MPM = new Reflection.FieldRef(MultipartModel, "partModels", List);

    public static final Reflection.ClassRef BakedQuad = new Reflection.ClassRef("net.minecraft.client.renderer.block.model.BakedQuad");

    public static final Reflection.MethodRef resetChangedState = new Reflection.MethodRef(new Reflection.ClassRef("net.minecraftforge.common.config.Configuration"), "resetChangedState", Reflection.ClassRef.void_);

    public static final Reflection.ClassRef BetterFoliageHooks = new Reflection.ClassRef("mods.betterfoliage.client.Hooks");
    public static final Reflection.MethodRef getAmbientOcclusionLightValueOverride = new Reflection.MethodRef(BetterFoliageHooks, "getAmbientOcclusionLightValueOverride", Reflection.ClassRef.float_, Reflection.ClassRef.float_, IBlockState);
    public static final Reflection.MethodRef useNeighborBrightnessOverride = new Reflection.MethodRef(BetterFoliageHooks, "getUseNeighborBrightnessOverride", Reflection.ClassRef.boolean_, Reflection.ClassRef.boolean_, IBlockState);
    public static final Reflection.MethodRef doesSideBlockRenderingOverride = new Reflection.MethodRef(BetterFoliageHooks, "doesSideBlockRenderingOverride", Reflection.ClassRef.boolean_, Reflection.ClassRef.boolean_, IBlockAccess, BlockPos, EnumFacing);
    public static final Reflection.MethodRef isOpaqueCubeOverride = new Reflection.MethodRef(BetterFoliageHooks, "isOpaqueCubeOverride", Reflection.ClassRef.boolean_, Reflection.ClassRef.boolean_, IBlockState);
    public static final Reflection.MethodRef onRandomDisplayTick = new Reflection.MethodRef(BetterFoliageHooks, "onRandomDisplayTick", Reflection.ClassRef.void_, World, IBlockState, BlockPos);
    public static final Reflection.MethodRef onAfterLoadModelDefinitions = new Reflection.MethodRef(BetterFoliageHooks, "onAfterLoadModelDefinitions", Reflection.ClassRef.void_, ModelLoader);
    public static final Reflection.MethodRef onAfterBakeModels = new Reflection.MethodRef(BetterFoliageHooks, "onAfterBakeModels", Reflection.ClassRef.void_, Map);
    public static final Reflection.MethodRef renderWorldBlock = new Reflection.MethodRef(BetterFoliageHooks, "renderWorldBlock", Reflection.ClassRef.boolean_, BlockRendererDispatcher, IBlockState, BlockPos, IBlockAccess, BufferBuilder, BlockRenderLayer);
    public static final Reflection.MethodRef canRenderBlockInLayer = new Reflection.MethodRef(BetterFoliageHooks, "canRenderBlockInLayer", Reflection.ClassRef.boolean_, Block, IBlockState, BlockRenderLayer);
    public static final Reflection.MethodRef chooseRoundLogLightBrightness = new Reflection.MethodRef(BetterFoliageHooks, "chooseRoundLogLightBrightness", Reflection.ClassRef.int_, Reflection.ClassRef.int_, IBlockAccess, BlockPos, Reflection.ClassRef.int_);
    public static final Reflection.MethodRef currentRenderLayer = new Reflection.MethodRef(BetterFoliageHooks, "currentRenderLayer", BlockRenderLayer);
    public static final Reflection.MethodRef onAfterModelManagerReload = new Reflection.MethodRef(BetterFoliageHooks, "onAfterModelManagerReload", Reflection.ClassRef.void_);

    public static final Reflection.ClassRef MipmapUtil = new Reflection.ClassRef("mods.betterfoliage.loader.MipmapUtil");
    public static final Reflection.MethodRef mipmapAverage = new Reflection.MethodRef(MipmapUtil, "average", Reflection.ClassRef.int_, Reflection.ClassRef.int_, Reflection.ClassRef.int_, Reflection.ClassRef.int_, Reflection.ClassRef.int_);
    public static final Reflection.ClassRef PooledBlockPosPatch = new Reflection.ClassRef("mods.betterfoliage.loader.PooledBlockPosPatch");
    public static final Reflection.MethodRef pooledRetainPatch = new Reflection.MethodRef(PooledBlockPosPatch, "retain", PooledMutableBlockPos, Reflection.ClassRef.int_, Reflection.ClassRef.int_, Reflection.ClassRef.int_);
    public static final Reflection.MethodRef pooledReleasePatch = new Reflection.MethodRef(PooledBlockPosPatch, "release", Reflection.ClassRef.void_, PooledMutableBlockPos);

    public static final Reflection.ClassRef OptifineClassTransformer = new Reflection.ClassRef("optifine.OptiFineClassTransformer");
    public static final Reflection.ClassRef OptifineChunkCache = new Reflection.ClassRef("net.optifine.override.ChunkCacheOF");
    public static final Reflection.FieldRef CCOFChunkCache = new Reflection.FieldRef(OptifineChunkCache, "chunkCache", ChunkCache);

    public static final Reflection.MethodRef getBlockId = new Reflection.MethodRef(BlockStateBase, "getBlockId", Reflection.ClassRef.int_);
    public static final Reflection.MethodRef getMetadata = new Reflection.MethodRef(BlockStateBase, "getMetadata", Reflection.ClassRef.int_);

    public static final Reflection.ClassRef RenderEnv = new Reflection.ClassRef("net.optifine.render.RenderEnv");
    public static final Reflection.MethodRef RenderEnv_reset = new Reflection.MethodRef(RenderEnv, "reset", Reflection.ClassRef.void_, IBlockState, BlockPos);
    public static final Reflection.FieldRef quadSprite = new Reflection.FieldRef(BufferBuilder, "quadSprite", TextureAtlasSprite);

    public static final Reflection.ClassRef CustomColors = new Reflection.ClassRef("net.optifine.CustomColors");
    public static final Reflection.MethodRef getColorMultiplier = new Reflection.MethodRef(CustomColors, "getColorMultiplier", Reflection.ClassRef.int_, BakedQuad, IBlockState, IBlockAccess, BlockPos, RenderEnv);

    public static final Reflection.ClassRef SVertexBuilder = new Reflection.ClassRef("net.optifine.shaders.SVertexBuilder");
    public static final Reflection.FieldRef sVertexBuilder = new Reflection.FieldRef(BufferBuilder, "sVertexBuilder", SVertexBuilder);
    public static final Reflection.MethodRef pushEntity_state = new Reflection.MethodRef(SVertexBuilder, "pushEntity", Reflection.ClassRef.void_, IBlockState, BlockPos, IBlockAccess, BufferBuilder);
    public static final Reflection.MethodRef pushEntity_num = new Reflection.MethodRef(SVertexBuilder, "pushEntity", Reflection.ClassRef.void_, Reflection.ClassRef.long_);
    public static final Reflection.MethodRef popEntity = new Reflection.MethodRef(SVertexBuilder, "popEntity", Reflection.ClassRef.void_);
    public static final Reflection.MethodRef popEntity_buf = new Reflection.MethodRef(SVertexBuilder, "popEntity", Reflection.ClassRef.void_, BufferBuilder);

    public static final Reflection.ClassRef ShadersModIntegration = new Reflection.ClassRef("mods.betterfoliage.client.integration.ShadersModIntegration");
    public static final Reflection.MethodRef getBlockIdOverride = new Reflection.MethodRef(ShadersModIntegration, "getBlockIdOverride", Reflection.ClassRef.long_, Reflection.ClassRef.long_, IBlockState);

    public static final Reflection.ClassRef EmbeddiumChunkBuildContext = new Reflection.ClassRef("org.embeddedt.embeddium.impl.render.chunk.compile.ChunkBuildContext");
    public static final Reflection.ClassRef EmbeddiumCancellationToken = new Reflection.ClassRef("org.embeddedt.embeddium.impl.util.task.CancellationToken");
    public static final Reflection.ClassRef EmbeddiumChunkBuildOutput = new Reflection.ClassRef("org.embeddedt.embeddium.impl.render.chunk.compile.ChunkBuildOutput");
    public static final Reflection.ClassRef EmbeddiumChunkBuilderMeshingTask = new Reflection.ClassRef("org.taumc.celeritas.impl.render.terrain.compile.task.ChunkBuilderMeshingTask");
    public static final Reflection.MethodRef embeddiumExecute = new Reflection.MethodRef(EmbeddiumChunkBuilderMeshingTask, "execute", EmbeddiumChunkBuildOutput, EmbeddiumChunkBuildContext, EmbeddiumCancellationToken);

    public static final Reflection.ClassRef CeleritasBlockAccess = new Reflection.ClassRef("org.taumc.celeritas.impl.world.cloned.CeleritasBlockAccess");
    public static final Reflection.ClassRef VintageBlockRenderer = new Reflection.ClassRef("org.taumc.celeritas.impl.render.terrain.compile.pipeline.VintageBlockRenderer");
    public static final Reflection.MethodRef celeritasRenderBlock = new Reflection.MethodRef(VintageBlockRenderer, "renderBlock", Reflection.ClassRef.void_, IBlockState, BlockPos, CeleritasBlockAccess, BlockRenderLayer);
    public static final Reflection.ClassRef CeleritasIntegration = new Reflection.ClassRef("mods.betterfoliage.client.integration.CeleritasIntegration");
    public static final Reflection.MethodRef renderCeleritasBlock = new Reflection.MethodRef(CeleritasIntegration, "renderBlock", Reflection.ClassRef.void_, Object, IBlockState, BlockPos, IBlockAccess, BlockRenderLayer);
}
