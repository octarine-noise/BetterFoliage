package mods.betterfoliage;

import mods.betterfoliage.util.Reflection.ClassRef;
import mods.betterfoliage.util.Reflection.FieldRef;
import mods.betterfoliage.util.Reflection.MethodRef;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.BlockModelRenderer;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.ChunkRenderCache;
import net.minecraft.client.renderer.model.BakedQuad;
import net.minecraft.client.renderer.model.IUnbakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraft.world.IBlockReader;
import net.minecraftforge.client.model.pipeline.BlockInfo;
import net.minecraftforge.client.model.pipeline.VertexLighterFlat;
import net.minecraftforge.registries.IRegistryDelegate;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;

public final class CommonRefs {

    private CommonRefs() {
    }

    public static final ClassRef<String> String = new ClassRef<>("java.lang.String");
    public static final ClassRef<List<?>> List = new ClassRef<>("java.util.List");
    public static final ClassRef<Random> Random = new ClassRef<>("java.util.Random");

    public static <K, V> ClassRef<Map<K, V>> mapRef() {
        return new ClassRef<>("java.util.Map");
    }

    public static <K, V> ClassRef<Map<K, V>> mapRefMutable() {
        return new ClassRef<>("java.util.Map");
    }

    public static final ClassRef<IBlockReader> IBlockReader = new ClassRef<>("net.minecraft.world.IBlockReader");
    public static final ClassRef<IBlockDisplayReader> ILightReader =
            new ClassRef<>("net.minecraft.world.IBlockDisplayReader");
    public static final ClassRef<BlockState> BlockState = new ClassRef<>("net.minecraft.block.BlockState");
    public static final ClassRef<BlockPos> BlockPos = new ClassRef<>("net.minecraft.util.math.BlockPos");
    public static final ClassRef<Block> Block = new ClassRef<>("net.minecraft.block.Block");

    public static final ClassRef<TextureAtlasSprite> TextureAtlasSprite =
            new ClassRef<>("net.minecraft.client.renderer.texture.TextureAtlasSprite");
    public static final ClassRef<BufferBuilder> BufferBuilder =
            new ClassRef<>("net.minecraft.client.renderer.BufferBuilder");
    public static final MethodRef<Void> BufferBuilder_setSprite = new MethodRef<>(
            BufferBuilder,
            "setSprite",
            ClassRef.VOID,
            TextureAtlasSprite
    );
    public static final FieldRef<Object> BufferBuilder_sVertexBuilder =
            new FieldRef<>(BufferBuilder, "sVertexBuilder", SVertexBuilder.INSTANCE);
    public static final ClassRef<BlockRendererDispatcher> BlockRendererDispatcher =
            new ClassRef<>("net.minecraft.client.renderer.BlockRendererDispatcher");
    public static final ClassRef<ChunkRenderCache> ChunkRenderCache =
            new ClassRef<>("net.minecraft.client.renderer.chunk.ChunkRenderCache");
    public static final ClassRef<ResourceLocation> ResourceLocation =
            new ClassRef<>("net.minecraft.util.ResourceLocation");
    public static final ClassRef<BakedQuad> BakedQuad =
            new ClassRef<>("net.minecraft.client.renderer.model.BakedQuad");
    public static final ClassRef<BlockModelRenderer> BlockModelRenderer =
            new ClassRef<>("net.minecraft.client.renderer.BlockModelRenderer");

    public static final ClassRef<VertexLighterFlat> VertexLighterFlat =
            new ClassRef<>("net.minecraftforge.client.model.pipeline.VertexLighterFlat");
    public static final ClassRef<BlockInfo> BlockInfo =
            new ClassRef<>("net.minecraftforge.client.model.pipeline.BlockInfo");
    public static final FieldRef<BlockInfo> VertexLighterFlat_blockInfo =
            new FieldRef<>(VertexLighterFlat, "blockInfo", BlockInfo);
    public static final FieldRef<Float> BlockInfo_shx =
            new FieldRef<>(BlockInfo, "shx", ClassRef.FLOAT);
    public static final FieldRef<Float> BlockInfo_shy =
            new FieldRef<>(BlockInfo, "shy", ClassRef.FLOAT);
    public static final FieldRef<Float> BlockInfo_shz =
            new FieldRef<>(BlockInfo, "shz", ClassRef.FLOAT);

    public static final class ModelBakery extends ClassRef<net.minecraft.client.renderer.model.ModelBakery> {
        public static final ModelBakery INSTANCE = new ModelBakery();

        public final FieldRef<Map<ResourceLocation, IUnbakedModel>> unbakedModels =
                new FieldRef<>(this, "unbakedModels", mapRefMutable());
        public final FieldRef<Map<ResourceLocation, IUnbakedModel>> topUnbakedModels =
                new FieldRef<>(this, "topUnbakedModels", mapRefMutable());

        private ModelBakery() {
            super("net.minecraft.client.renderer.model.ModelBakery");
        }
    }

    public static final class RenderTypeLookup extends ClassRef<net.minecraft.client.renderer.RenderTypeLookup> {
        public static final RenderTypeLookup INSTANCE = new RenderTypeLookup();

        public final FieldRef<Map<IRegistryDelegate<Block>, Predicate<RenderType>>> blockRenderChecks =
                new FieldRef<>(this, "blockRenderChecks", mapRefMutable());

        public FieldRef<Map<IRegistryDelegate<Block>, Predicate<RenderType>>> getBlockRenderChecks() {
            return blockRenderChecks;
        }

        private RenderTypeLookup() {
            super("net.minecraft.client.renderer.RenderTypeLookup");
        }
    }

    public static final ClassRef<Object> OptifineClassTransformer =
            new ClassRef<>("optifine.OptiFineClassTransformer");
    public static final ClassRef<Object> BlockPosM = new ClassRef<>("net.optifine.BlockPosM");

    public static final class ChunkCacheOF extends ClassRef<Object> {
        public static final ChunkCacheOF INSTANCE = new ChunkCacheOF();

        public static final FieldRef<ChunkRenderCache> chunkCache =
                new FieldRef<>(INSTANCE, "chunkCache", ChunkRenderCache);

        private ChunkCacheOF() {
            super("net.optifine.override.ChunkCacheOF");
        }
    }

    public static final class Shaders extends ClassRef<Object> {
        public static final Shaders INSTANCE = new Shaders();

        public final FieldRef<Boolean> shaderPackLoaded =
                new FieldRef<>(this, "shaderPackLoaded", ClassRef.BOOLEAN);
        public final FieldRef<Float> blockLightLevel05 =
                new FieldRef<>(this, "blockLightLevel05", ClassRef.FLOAT);
        public final FieldRef<Float> blockLightLevel06 =
                new FieldRef<>(this, "blockLightLevel06", ClassRef.FLOAT);
        public final FieldRef<Float> blockLightLevel08 =
                new FieldRef<>(this, "blockLightLevel08", ClassRef.FLOAT);

        private Shaders() {
            super("net.optifine.shaders.Shaders");
        }
    }

    public static final class SVertexBuilder extends ClassRef<Object> {
        public static final SVertexBuilder INSTANCE = new SVertexBuilder();

        public final MethodRef<Void> pushState = new MethodRef<>(
                this,
                "pushEntity",
                ClassRef.VOID,
                ClassRef.LONG
        );
        public final MethodRef<Void> popState =
                new MethodRef<>(this, "popEntity", ClassRef.VOID);

        private SVertexBuilder() {
            super("net.optifine.shaders.SVertexBuilder");
        }
    }

    public static final class BlockAliases extends ClassRef<Object> {
        public static final BlockAliases INSTANCE = new BlockAliases();

        public final MethodRef<Integer> getAliasBlockId =
                new MethodRef<>(this, "getAliasBlockId", ClassRef.INT, BlockState);

        private BlockAliases() {
            super("net.optifine.shaders.BlockAliases");
        }
    }
}