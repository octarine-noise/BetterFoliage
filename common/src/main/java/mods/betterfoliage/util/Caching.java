package mods.betterfoliage.util;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

public final class Caching {

    private Caching() {}

    public interface Invalidator {
        List<WeakReference<Runnable>> getCallbacks();

        default void invalidate() {
            Iterator<WeakReference<Runnable>> iterator = getCallbacks().iterator();
            while (iterator.hasNext()) {
                WeakReference<Runnable> ref = iterator.next();
                Runnable callback = ref.get();
                if (callback != null) {
                    callback.run();
                } else {
                    iterator.remove();
                }
            }
        }

        default void onInvalidate(Runnable callback) {
            getCallbacks().add(new WeakReference<>(callback));
        }

        default <V> LazyInvalidatable<V> lazy(Supplier<V> valueFactory) {
            return new LazyInvalidatable<>(this, valueFactory);
        }

        default <K, V> LazyMapInvalidatable<K, V> lazyMap(Function<K, V> valueFactory) {
            return new LazyMapInvalidatable<>(this, valueFactory);
        }
    }

    public static class SimpleInvalidator implements Invalidator {
        public final List<WeakReference<Runnable>> callbacks = new ArrayList<>();

        @Override
        public List<WeakReference<Runnable>> getCallbacks() {
            return callbacks;
        }
    }

    public static class LazyInvalidatable<V> {
        private final Invalidator invalidator;
        private final Supplier<V> valueFactory;
        private V value;

        public LazyInvalidatable(Invalidator invalidator, Supplier<V> valueFactory) {
            this.invalidator = invalidator;
            this.valueFactory = valueFactory;
            invalidator.onInvalidate(() -> value = null);
        }

        public V get() {
            if (value != null) {
                return value;
            }
            synchronized (this) {
                if (value != null) {
                    return value;
                }
                V created = valueFactory.get();
                value = created;
                return created;
            }
        }
    }

    public static class LazyMapInvalidatable<K, V> {
        public final Invalidator invalidator;
        public final Function<K, V> valueFactory;
        public final Map<K, V> values = new LinkedHashMap<>();

        public LazyMapInvalidatable(Invalidator invalidator, Function<K, V> valueFactory) {
            this.invalidator = invalidator;
            this.valueFactory = valueFactory;
            invalidator.onInvalidate(() -> values.clear());
        }

        public V get(K key) {
            V existing = values.get(key);
            if (existing != null) {
                return existing;
            }
            synchronized (values) {
                existing = values.get(key);
                if (existing != null) {
                    return existing;
                }
                V created = valueFactory.apply(key);
                values.put(key, created);
                return created;
            }
        }

        public void set(K key, V value) {
            values.put(key, value);
        }

        public Delegate delegate(K key) {
            return new Delegate(key);
        }

        public class Delegate {
            public final K key;
            private V cached;

            public Delegate(K key) {
                this.key = key;
                invalidator.onInvalidate(() -> cached = null);
            }

            public V get() {
                if (cached != null) {
                    return cached;
                }
                V loaded = LazyMapInvalidatable.this.get(key);
                cached = loaded;
                return loaded;
            }
        }
    }
}