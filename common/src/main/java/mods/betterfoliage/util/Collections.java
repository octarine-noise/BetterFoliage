package mods.betterfoliage.util;

import com.google.common.collect.ImmutableList;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.IntFunction;

public final class Collections {

    private Collections() {}

    public interface TriConsumer<T> {
        void accept(int index, T current, T previous);
    }

    public static final class Pair<A, B> {
        public final A first;
        public final B second;

        public Pair(A first, B second) {
            this.first = first;
            this.second = second;
        }

        public static <A, B> Pair<A, B> of(A first, B second) {
            return new Pair<>(first, second);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Pair)) return false;
            Pair<?, ?> pair = (Pair<?, ?>) o;
            return Objects.equals(first, pair.first) && Objects.equals(second, pair.second);
        }

        @Override
        public int hashCode() {
            return Objects.hash(first, second);
        }

        @Override
        public String toString() {
            return "(" + first + ", " + second + ")";
        }
    }

    public static final class Triple<A, B, C> {
        public final A first;
        public final B second;
        public final C third;

        public Triple(A first, B second, C third) {
            this.first = first;
            this.second = second;
            this.third = third;
        }

        public static <A, B, C> Triple<A, B, C> of(A first, B second, C third) {
            return new Triple<>(first, second, third);
        }

        public boolean contains(Object o) {
            if (!(o instanceof Triple)) {
                return false;
            }
            Triple<?, ?, ?> other = (Triple<?, ?, ?>) o;
            return Objects.equals(first, other.first)
                    && Objects.equals(second, other.second)
                    && Objects.equals(third, other.third);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Triple)) return false;
            Triple<?, ?, ?> triple = (Triple<?, ?, ?>) o;
            return Objects.equals(first, triple.first)
                    && Objects.equals(second, triple.second)
                    && Objects.equals(third, triple.third);
        }

        @Override
        public int hashCode() {
            return Objects.hash(first, second, third);
        }

        @Override
        public String toString() {
            return "(" + first + ", " + second + ", " + third + ")";
        }
    }

    public static <T> void forEachPairIndexed(Iterable<T> iterable, TriConsumer<T> func) {
        T previous = null;
        int idx = 0;
        for (T current : iterable) {
            if (previous != null) {
                func.accept(idx, current, previous);
            }
            previous = current;
            idx++;
        }
    }

    public static <T, C extends Comparable<C>> T minBy(Pair<T, T> pair, Function<T, C> func) {
        return func.apply(pair.first).compareTo(func.apply(pair.second)) < 0 ? pair.first : pair.second;
    }

    public static <T, C extends Comparable<C>> T maxBy(Pair<T, T> pair, Function<T, C> func) {
        return func.apply(pair.first).compareTo(func.apply(pair.second)) > 0 ? pair.first : pair.second;
    }

    public static <T, C extends Comparable<C>> C maxValueBy(Triple<T, T, T> triple, Function<T, C> func) {
        C result = func.apply(triple.first);
        C second = func.apply(triple.second);
        if (second.compareTo(result) > 0) {
            result = second;
        }
        C third = func.apply(triple.third);
        if (third.compareTo(result) > 0) {
            result = third;
        }
        return result;
    }

    public static <T, R> R[] mapArray(T[] array, IntFunction<R[]> generator, Function<T, R> func) {
        R[] result = generator.apply(array.length);
        for (int idx = 0; idx < array.length; idx++) {
            result[idx] = func.apply(array[idx]);
        }
        return result;
    }

    public static <K, V> java.util.Map<K, V> filterValuesNotNull(java.util.Map<K, V> map) {
        java.util.LinkedHashMap<K, V> result = new java.util.LinkedHashMap<>();
        for (java.util.Map.Entry<K, V> entry : map.entrySet()) {
            if (entry.getValue() != null) {
                result.put(entry.getKey(), entry.getValue());
            }
        }
        return result;
    }

    public static <T, R> R findFirst(Iterable<T> iterable, Function<T, R> func) {
        for (T it : iterable) {
            R value = func.apply(it);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    public static <A1, A2, B> java.util.List<Pair<A2, B>> filterIsInstanceFirst(
            java.util.List<Pair<A1, B>> list, Class<A2> cls) {
        java.util.ArrayList<Pair<A2, B>> result = new java.util.ArrayList<>();
        for (Pair<A1, B> pair : list) {
            if (cls.isInstance(pair.first)) {
                result.add(Pair.of(cls.cast(pair.first), pair.second));
            }
        }
        return result;
    }

    public static <A, B> java.util.List<Pair<A, B>> cross(Iterable<A> first, Iterable<B> other) {
        java.util.ArrayList<Pair<A, B>> result = new java.util.ArrayList<>();
        for (A a : first) {
            for (B b : other) {
                result.add(Pair.of(a, b));
            }
        }
        return result;
    }

    public static <C, R, T> java.util.List<R> mapAs(Iterable<T> iterable, Function<C, R> transform) {
        java.util.ArrayList<R> result = new java.util.ArrayList<>();
        for (T it : iterable) {
            result.add(transform.apply((C) it));
        }
        return result;
    }

    public static <T1, T2> void forEachNested(Iterable<T1> list1, Iterable<T2> list2, java.util.function.BiConsumer<T1, T2> func) {
        for (T1 e1 : list1) {
            for (T2 e2 : list2) {
                func.accept(e1, e2);
            }
        }
    }

    public static <T> void replace(java.util.List<T> list, Function<T, T> transform) {
        for (int idx = 0; idx < list.size(); idx++) {
            list.set(idx, transform.apply(list.get(idx)));
        }
    }

    public static <T> void exchange(java.util.List<T> list, int idx1, int idx2) {
        T e = list.get(idx1);
        list.set(idx1, list.get(idx2));
        list.set(idx2, e);
    }

    public static <T> T randomElement(T[] array, net.minecraft.util.RandomSource random) {
        return array[random.nextInt(Integer.MAX_VALUE) % array.length];
    }

    public static int idx(net.minecraft.util.RandomSource random, Object[] array) {
        return random.nextInt(Integer.MAX_VALUE) % array.length;
    }

    public static Integer idxOrNull(net.minecraft.util.RandomSource random, Object[] array, java.util.function.BooleanSupplier predicate) {
        if (predicate.getAsBoolean()) {
            return idx(random, array);
        }
        return null;
    }

    public static <T> ImmutableList<T> toImmutableList(Iterable<T> iterable) {
        ImmutableList.Builder<T> builder = ImmutableList.builder();
        for (T it : iterable) {
            builder.add(it);
        }
        return builder.build();
    }
}