package mods.betterfoliage.chunk;

import mods.betterfoliage.CommonRefs;
import mods.betterfoliage.chunk.BlockContext.BlockCtx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.ChunkRenderCache;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.DimensionType;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraft.world.IWorldReader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public final class Overlay {

    private Overlay() {
    }

    public static DimensionType dimType(IBlockDisplayReader world) {
        if (world instanceof IWorldReader) {
            return ((IWorldReader) world).dimensionType();
        }
        if (world instanceof ChunkRenderCache) {
            return ((ChunkRenderCache) world).level.dimensionType();
        }
        if (CommonRefs.ChunkCacheOF.INSTANCE.isInstance(world)) {
            return CommonRefs.ChunkCacheOF.chunkCache.get(world).level.dimensionType();
        }
        // chunk render caches of other renderers (e.g. Embeddium's WorldSlice) always belong to the current level
        ClientWorld level = Minecraft.getInstance().level;
        if (level != null) {
            return level.dimensionType();
        }
        throw new IllegalArgumentException(
                "DimensionType of world with class " + world.getClass().getName() + " cannot be determined!"
        );
    }

    public abstract static class ChunkOverlayLayer<T> {
        public final IdentityHashMap<DimensionType, SparseChunkedMap<T>> dimData = new IdentityHashMap<>();

        public abstract T calculate(BlockCtx ctx);

        public abstract void onBlockUpdate(IBlockDisplayReader world, BlockPos pos);

        public T get(BlockCtx ctx) {
            SparseChunkedMap<T> map = dimData.computeIfAbsent(dimType(ctx.getWorld()), key -> new SparseChunkedMap<>());
            return map.getOrPut(ctx.getPos(), () -> calculate(ctx));
        }

        public void remove(IBlockDisplayReader world, BlockPos pos) {
            SparseChunkedMap<T> map = dimData.get(dimType(world));
            if (map != null) {
                map.remove(pos);
            }
        }
    }

    public static final class ChunkOverlayManager {
        public static final ChunkOverlayManager INSTANCE = new ChunkOverlayManager();

        public final ArrayList<ChunkOverlayLayer<?>> layers = new ArrayList<>();

        private ChunkOverlayManager() {
            MinecraftForge.EVENT_BUS.register(this);
        }

        public void clear() {
            for (ChunkOverlayLayer<?> layer : layers) {
                layer.dimData.clear();
            }
        }

        public void onBlockChange(ClientWorld world, BlockPos pos) {
            for (ChunkOverlayLayer<?> layer : layers) {
                layer.onBlockUpdate(world, pos);
            }
        }

        @SubscribeEvent
        public void handleUnloadWorld(WorldEvent.Unload event) {
            if (!(event.getWorld() instanceof ClientWorld)) {
                return;
            }
            ClientWorld world = (ClientWorld) event.getWorld();
            DimensionType type = dimType(world);
            for (ChunkOverlayLayer<?> layer : layers) {
                layer.dimData.remove(type);
            }
        }

        @SubscribeEvent
        public void handleUnloadChunk(ChunkEvent.Unload event) {
            if (!(event.getWorld() instanceof ClientWorld)) {
                return;
            }
            ClientWorld world = (ClientWorld) event.getWorld();
            DimensionType type = dimType(world);
            for (ChunkOverlayLayer<?> layer : layers) {
                SparseChunkedMap<?> map = layer.dimData.get(type);
                if (map != null) {
                    map.removeChunk(event.getChunk().getPos());
                }
            }
        }
    }

    public interface DoubleMap<K1, K2, V> {
        Map<K1, Map<K2, V>> getMap1();

        Map<K2, V> createMap2();

        default void remove(K1 key1) {
            getMap1().remove(key1);
        }

        default void remove(K1 key1, K2 key2) {
            Map<K2, V> subMap = getMap1().get(key1);
            if (subMap != null) {
                subMap.remove(key2);
            }
        }

        default boolean contains(K1 key1) {
            return getMap1().containsKey(key1);
        }

        default V getOrSet(K1 key1, K2 key2, Supplier<V> factory) {
            Map<K2, V> subMap = getMap1().get(key1);
            if (subMap == null) {
                subMap = createMap2();
                getMap1().put(key1, subMap);
            }
            V value = subMap.get(key2);
            if (value == null) {
                value = factory.get();
                subMap.put(key2, value);
            }
            return value;
        }
    }

    public static final class SparseChunkedMap<V> {
        private final DoubleMap<ChunkPos, BlockPos, V> map = new DoubleMap<ChunkPos, BlockPos, V>() {
            private final Map<ChunkPos, Map<BlockPos, V>> map1 = new LinkedHashMap<>();

            @Override
            public Map<ChunkPos, Map<BlockPos, V>> getMap1() {
                return map1;
            }

            @Override
            public Map<BlockPos, V> createMap2() {
                return new LinkedHashMap<>();
            }
        };

        public V getOrPut(BlockPos pos, Supplier<V> factory) {
            return map.getOrSet(new ChunkPos(pos), pos, factory);
        }

        public void remove(BlockPos pos) {
            map.remove(new ChunkPos(pos), pos);
        }

        public void removeChunk(ChunkPos pos) {
            map.getMap1().remove(pos);
        }
    }
}