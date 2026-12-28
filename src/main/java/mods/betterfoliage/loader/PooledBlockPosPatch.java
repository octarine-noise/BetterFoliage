package mods.betterfoliage.loader;

import net.minecraft.util.math.BlockPos;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayDeque;

/**
 * Thread-local replacement for vanilla's synchronized PooledMutableBlockPos pool.
 * Called from ASM-overwritten retain/release methods.
 */
public final class PooledBlockPosPatch {

    private static final ThreadLocal<ArrayDeque<BlockPos.PooledMutableBlockPos>> POOL =
        new ThreadLocal<ArrayDeque<BlockPos.PooledMutableBlockPos>>() {
            @Override
            protected ArrayDeque<BlockPos.PooledMutableBlockPos> initialValue() {
                return new ArrayDeque<BlockPos.PooledMutableBlockPos>();
            }
        };

    private static final Constructor<BlockPos.PooledMutableBlockPos> CONSTRUCTOR;
    private static final Field RELEASED;

    static {
        Constructor<BlockPos.PooledMutableBlockPos> constructor = null;
        Field released = null;
        try {
            constructor = BlockPos.PooledMutableBlockPos.class.getDeclaredConstructor(int.class, int.class, int.class);
            constructor.setAccessible(true);
        } catch (Throwable ignored) {
        }
        released = findReleasedField();
        CONSTRUCTOR = constructor;
        RELEASED = released;
    }

    private PooledBlockPosPatch() {}

    private static Field findReleasedField() {
        String[] names = new String[] { "released", "field_185350_f" };
        for (String name : names) {
            try {
                Field field = BlockPos.PooledMutableBlockPos.class.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    public static BlockPos.PooledMutableBlockPos retain(int x, int y, int z) {
        ArrayDeque<BlockPos.PooledMutableBlockPos> pool = POOL.get();
        if (!pool.isEmpty()) {
            BlockPos.PooledMutableBlockPos pos = pool.removeLast();
            if (isReleased(pos)) {
                setReleased(pos, false);
                pos.setPos(x, y, z);
                return pos;
            }
        }
        return create(x, y, z);
    }

    public static void release(BlockPos.PooledMutableBlockPos pos) {
        ArrayDeque<BlockPos.PooledMutableBlockPos> pool = POOL.get();
        if (pool.size() < 100) {
            pool.addLast(pos);
        }
        setReleased(pos, true);
    }

    private static BlockPos.PooledMutableBlockPos create(int x, int y, int z) {
        if (CONSTRUCTOR == null) {
            throw new IllegalStateException("Unable to construct PooledMutableBlockPos");
        }
        try {
            return CONSTRUCTOR.newInstance(x, y, z);
        } catch (Throwable t) {
            throw new RuntimeException("Unable to construct PooledMutableBlockPos", t);
        }
    }

    private static boolean isReleased(BlockPos.PooledMutableBlockPos pos) {
        if (RELEASED == null) return true;
        try {
            return RELEASED.getBoolean(pos);
        } catch (Throwable t) {
            return true;
        }
    }

    private static void setReleased(BlockPos.PooledMutableBlockPos pos, boolean value) {
        if (RELEASED == null) return;
        try {
            RELEASED.setBoolean(pos, value);
        } catch (Throwable ignored) {
        }
    }
}
