package mods.octarinecore;

import mods.betterfoliage.loader.Refs;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.BiConsumer;
import java.util.function.Function;

public final class Utils {

    public static final double PI2 = 2.0 * Math.PI;

    private Utils() {}

    /** Simple immutable pair used in place of Kotlin Pair. */
    public static final class Pair<A, B> {
        public final A first;
        public final B second;

        public Pair(A first, B second) {
            this.first = first;
            this.second = second;
        }

        public static <A, B> Pair<A, B> of(A first, B second) {
            return new Pair<A, B>(first, second);
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof Pair)) return false;
            Pair<?, ?> other = (Pair<?, ?>) obj;
            return (first == null ? other.first == null : first.equals(other.first))
                && (second == null ? other.second == null : second.equals(other.second));
        }

        @Override
        public int hashCode() {
            return (first == null ? 0 : first.hashCode()) * 31 + (second == null ? 0 : second.hashCode());
        }

        @Override
        public String toString() {
            return "(" + first + ", " + second + ")";
        }
    }

    /** Strip the given prefix off the start of the string, if present */
    public static String stripStart(String self, String str) {
        return self.startsWith(str) ? self.substring(str.length()) : self;
    }

    /** Strip the given prefix off the start of the resource path, if present */
    public static ResourceLocation stripStart(ResourceLocation self, String str) {
        return new ResourceLocation(self.getNamespace(), stripStart(self.getPath(), str));
    }

    /** Mutating version of map. Replace each element of the list with the result of the given transformation. */
    public static <T> void replace(List<T> self, Function<T, T> transform) {
        for (int idx = 0; idx < self.size(); idx++) {
            self.set(idx, transform.apply(self.get(idx)));
        }
    }

    /** Exchange the two elements of the list with the given indices */
    public static <T> void exchange(List<T> self, int idx1, int idx2) {
        T e = self.get(idx1);
        self.set(idx1, self.get(idx2));
        self.set(idx2, e);
    }

    /** Cross product of this Iterable with the parameter. */
    public static <A, B> List<Pair<A, B>> cross(Iterable<A> self, Iterable<B> other) {
        List<Pair<A, B>> result = new ArrayList<Pair<A, B>>();
        for (A a : self) {
            for (B b : other) {
                result.add(Pair.of(a, b));
            }
        }
        return result;
    }

    public static <C, R, T> List<R> mapAs(Iterable<T> self, Function<C, R> transform) {
        List<R> result = new ArrayList<R>();
        for (T it : self) {
            @SuppressWarnings("unchecked")
            C cast = (C) it;
            result.add(transform.apply(cast));
        }
        return result;
    }

    public static <T1, T2> void forEachNested(Iterable<T1> list1, Iterable<T2> list2, BiConsumer<T1, T2> func) {
        for (T1 e1 : list1) {
            for (T2 e2 : list2) {
                func.accept(e1, e2);
            }
        }
    }

    @SuppressWarnings("unchecked")
    public static <K, V> Map<K, V> filterValuesNotNull(Map<K, V> self) {
        Map<K, V> result = new HashMap<K, V>();
        for (Map.Entry<K, V> entry : self.entrySet()) {
            if (entry.getValue() != null) result.put(entry.getKey(), entry.getValue());
        }
        return result;
    }

    public static <T, R> R findFirst(Iterable<T> self, Function<T, R> func) {
        for (T it : self) {
            R value = func.apply(it);
            if (value != null) return value;
        }
        return null;
    }

    /**
     * Property-level holder backed by a ThreadLocal.
     */
    public static class ThreadLocalDelegate<T> {
        public ThreadLocal<T> tlVal;

        public ThreadLocalDelegate(final Callable<T> init) {
            tlVal = new ThreadLocal<T>() {
                @Override
                protected T initialValue() {
                    try {
                        return init.call();
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }
            };
        }

        public T get() {
            return tlVal.get();
        }

        public void set(T value) {
            tlVal.set(value);
        }
    }

    /**
     * Starting with the second element of this Iterable until the last, call the supplied lambda with
     * the parameters (index, element, previous element).
     */
    public interface PairIndexedConsumer<T> {
        void accept(int idx, T current, T previous);
    }

    public static <T> void forEachPairIndexed(Iterable<T> self, PairIndexedConsumer<T> func) {
        T previous = null;
        int idx = 0;
        for (T current : self) {
            if (previous != null) func.accept(idx, current, previous);
            previous = current;
            idx++;
        }
    }

    /** Call the supplied lambda and return its result, or the given default value if an exception is thrown. */
    public static <T> T tryDefault(T defaultValue, Callable<T> work) {
        try {
            return work.call();
        } catch (Throwable e) {
            return defaultValue;
        }
    }

    /** Return a random Double value between the given two limits (inclusive min, exclusive max). */
    public static double random(double min, double max) {
        return min + (max - min) * Math.random();
    }

    public static int semiRandom(int x, int y, int z, int seed) {
        int value = (x * x + y * y + z * z + x * y + y * z + z * x + (seed * seed)) & 63;
        value = (3 * x * value + 5 * y * value + 7 * z * value + (11 * seed)) & 63;
        return value;
    }

    /**
     * Return this Double value if it lies between the two limits. If outside, return the
     * minimum/maximum value correspondingly.
     */
    public static double minmax(double self, double minVal, double maxVal) {
        return Math.min(Math.max(self, minVal), maxVal);
    }

    /**
     * Return this Int value if it lies between the two limits. If outside, return the
     * minimum/maximum value correspondingly.
     */
    public static int minmax(int self, int minVal, int maxVal) {
        return Math.min(Math.max(self, minVal), maxVal);
    }

    public static int nextPowerOf2(int x) {
        return 1 << (x == 0 ? 0 : 32 - Integer.numberOfLeadingZeros(x - 1));
    }

    /**
     * Check if the Chunk containing the given BlockPos is loaded.
     * Works for both World and ChunkCache (vanilla and OptiFine) instances.
     */
    public static boolean isBlockLoaded(IBlockAccess self, BlockPos pos) {
        if (self instanceof World) return ((World) self).isBlockLoaded(pos, false);
        if (self instanceof ChunkCache) return ((ChunkCache) self).world.isBlockLoaded(pos, false);
        if (Refs.OptifineChunkCache.isInstance(self)) {
            return ((ChunkCache) Refs.CCOFChunkCache.get(self)).world.isBlockLoaded(pos, false);
        }
        if (mods.betterfoliage.client.integration.NothiriumIntegration.isCacheNothirium(self)) {
            return mods.betterfoliage.client.integration.NothiriumIntegration.isBlockLoadedSafe(self, pos);
        }
        return false;
    }

    /**
     * Get the TileEntity at the given position, suppressing exceptions.
     * Also returns null if the chunk is unloaded, which can happen because of multithreaded rendering.
     */
    public static TileEntity getTileEntitySafe(final IBlockAccess self, final BlockPos pos) {
        return tryDefault(null, new Callable<TileEntity>() {
            @Override
            public TileEntity call() {
                return isBlockLoaded(self, pos) ? self.getTileEntity(pos) : null;
            }
        });
    }
}
