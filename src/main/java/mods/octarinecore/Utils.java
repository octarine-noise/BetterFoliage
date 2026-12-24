package mods.octarinecore;

import net.minecraft.util.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

public final class Utils {
    private Utils() {}

    public static final double PI2 = 2.0 * Math.PI;

    public static String stripStart(String self, String str) {
        return self.startsWith(str) ? self.substring(str.length()) : self;
    }

    public static ResourceLocation stripStart(ResourceLocation self, String str) {
        return new ResourceLocation(self.getResourceDomain(), stripStart(self.getResourcePath(), str));
    }

    public static <T> void replace(List<T> self, Function<T, T> transform) {
        for (int idx = 0; idx < self.size(); idx++) {
            self.set(idx, transform.apply(self.get(idx)));
        }
    }

    public static <T> void exchange(List<T> self, int idx1, int idx2) {
        T e = self.get(idx1);
        self.set(idx1, self.get(idx2));
        self.set(idx2, e);
    }

    public static <A, B> List<Pair<A, B>> cross(Iterable<A> self, Iterable<B> other) {
        List<Pair<A, B>> result = new ArrayList<Pair<A, B>>();
        for (A a : self) {
            for (B b : other) {
                result.add(new Pair<A, B>(a, b));
            }
        }
        return result;
    }

    public static class ThreadLocalDelegate<T> {
        public ThreadLocal<T> tlVal;

        public ThreadLocalDelegate(Supplier<T> init) {
            this.tlVal = ThreadLocal.withInitial(init::get);
        }

        public T get() {
            return tlVal.get();
        }

        public void set(T value) {
            tlVal.set(value);
        }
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

    public interface PairIndexedConsumer<T> {
        void accept(int idx, T current, T previous);
    }

    public static <T> T tryDefault(T defaultValue, Supplier<T> work) {
        try {
            return work.get();
        } catch (Throwable e) {
            return defaultValue;
        }
    }

    public static double random(double min, double max) {
        return min + (max - min) * Math.random();
    }

    public static double minmax(double self, double minVal, double maxVal) {
        return Math.min(Math.max(self, minVal), maxVal);
    }

    public static int minmax(int self, int minVal, int maxVal) {
        return Math.min(Math.max(self, minVal), maxVal);
    }

    public static int nextPowerOf2(int x) {
        return 1 << (x == 0 ? 0 : 32 - Integer.numberOfLeadingZeros(x - 1));
    }

    public static boolean contains(int[] array, int value) {
        if (array == null) return false;
        for (int item : array) {
            if (item == value) return true;
        }
        return false;
    }

    public static <T> boolean contains(T[] array, T value) {
        if (array == null) return false;
        for (T item : array) {
            if (item == value || (item != null && item.equals(value))) return true;
        }
        return false;
    }

    public static class Pair<A, B> {
        public final A first;
        public final B second;

        public Pair(A first, B second) {
            this.first = first;
            this.second = second;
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

    public static <A, B> Pair<A, B> pair(A first, B second) {
        return new Pair<A, B>(first, second);
    }
}
