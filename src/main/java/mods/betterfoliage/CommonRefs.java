package mods.betterfoliage;

import mods.betterfoliage.util.Reflection.ClassRef;
import mods.betterfoliage.util.Reflection.FieldRef;
import mods.betterfoliage.util.Reflection.MethodRef;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;

import java.util.List;
import java.util.Map;
import java.util.Random;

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

    public static final ClassRef<BlockGetter> BlockGetter = new ClassRef<>("net.minecraft.world.level.BlockGetter");
    public static final ClassRef<BlockAndTintGetter> ILightReader =
            new ClassRef<>("net.minecraft.world.level.BlockAndTintGetter");
    public static final ClassRef<BlockState> BlockState = new ClassRef<>("net.minecraft.world.level.block.state.BlockState");
    public static final ClassRef<BlockPos> BlockPos = new ClassRef<>("net.minecraft.core.BlockPos");
    public static final ClassRef<Block> Block = new ClassRef<>("net.minecraft.world.level.block.Block");

    public static final ClassRef<TextureAtlasSprite> TextureAtlasSprite =
            new ClassRef<>("net.minecraft.client.renderer.texture.TextureAtlasSprite");
    public static final ClassRef<BufferBuilder> BufferBuilder =
            new ClassRef<>("com.mojang.blaze3d.vertex.BufferBuilder");
    public static final MethodRef<Void> BufferBuilder_setSprite = new MethodRef<>(
            BufferBuilder,
            "setSprite",
            ClassRef.VOID,
            TextureAtlasSprite
    );
    public static final FieldRef<Object> BufferBuilder_sVertexBuilder =
            new FieldRef<>(BufferBuilder, "sVertexBuilder", SVertexBuilder.INSTANCE);
    public static final ClassRef<BlockRenderDispatcher> BlockRenderDispatcher =
            new ClassRef<>("net.minecraft.client.renderer.block.BlockRenderDispatcher");
    public static final ClassRef<RenderChunkRegion> RenderChunkRegion =
            new ClassRef<>("net.minecraft.client.renderer.chunk.RenderChunkRegion");
    public static final ClassRef<ResourceLocation> ResourceLocation =
            new ClassRef<>("net.minecraft.resources.ResourceLocation");
    public static final ClassRef<BakedQuad> BakedQuad =
            new ClassRef<>("net.minecraft.client.renderer.block.model.BakedQuad");
    public static final ClassRef<ModelBlockRenderer> ModelBlockRenderer =
            new ClassRef<>("net.minecraft.client.renderer.block.ModelBlockRenderer");

    public static final class ModelBakery extends ClassRef<net.minecraft.client.resources.model.ModelBakery> {
        public static final ModelBakery INSTANCE = new ModelBakery();

        public final FieldRef<Map<ResourceLocation, UnbakedModel>> unbakedModels =
                new FieldRef<>(this, "unbakedModels", mapRefMutable());
        public final FieldRef<Map<ResourceLocation, UnbakedModel>> topUnbakedModels =
                new FieldRef<>(this, "topUnbakedModels", mapRefMutable());

        private ModelBakery() {
            super("net.minecraft.client.resources.model.ModelBakery");
        }
    }

    public static final ClassRef<Object> OptifineClassTransformer =
            new ClassRef<>("optifine.OptiFineClassTransformer");
    public static final ClassRef<Object> BlockPosM = new ClassRef<>("net.optifine.BlockPosM");

    public static final class ChunkCacheOF extends ClassRef<Object> {
        public static final ChunkCacheOF INSTANCE = new ChunkCacheOF();

        public static final FieldRef<RenderChunkRegion> chunkCache =
                new FieldRef<>(INSTANCE, "chunkCache", RenderChunkRegion);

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