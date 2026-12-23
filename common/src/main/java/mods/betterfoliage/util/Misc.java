package mods.betterfoliage.util;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.model.Quads;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Logger;

import java.util.function.Supplier;

public final class Misc {

    private Misc() {}

    public static final double PI2 = 2.0 * Math.PI;

    public static String stripStart(String self, String str, boolean ignoreCase) {
        if (startsWith(self, str, ignoreCase)) {
            return self.substring(str.length());
        }
        return self;
    }

    public static String stripStart(String self, String str) {
        return stripStart(self, str, true);
    }

    public static String stripEnd(String self, String str, boolean ignoreCase) {
        if (endsWith(self, str, ignoreCase)) {
            return self.substring(0, self.length() - str.length());
        }
        return self;
    }

    public static String stripEnd(String self, String str) {
        return stripEnd(self, str, true);
    }

    private static boolean startsWith(String self, String prefix, boolean ignoreCase) {
        if (self.length() < prefix.length()) {
            return false;
        }
        return self.regionMatches(ignoreCase, 0, prefix, 0, prefix.length());
    }

    private static boolean endsWith(String self, String suffix, boolean ignoreCase) {
        if (self.length() < suffix.length()) {
            return false;
        }
        return self.regionMatches(ignoreCase, self.length() - suffix.length(), suffix, 0, suffix.length());
    }

    public static ResourceLocation stripStart(ResourceLocation location, String str) {
        return ResourceLocation.fromNamespaceAndPath(location.getNamespace(), stripStart(location.getPath(), str));
    }

    public static ResourceLocation stripEnd(ResourceLocation location, String str) {
        return ResourceLocation.fromNamespaceAndPath(location.getNamespace(), stripEnd(location.getPath(), str));
    }

    public static String quoted(String self) {
        return "\"" + self + "\"";
    }

    public static final class ThreadLocalDelegate<T> {
        private final ThreadLocal<T> tlVal;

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

    public static <T> T getWithDefault(ThreadLocal<T> tl, Supplier<T> factory) {
        T existing = tl.get();
        if (existing != null) {
            return existing;
        }
        T created = factory.get();
        tl.set(created);
        return created;
    }

    public static <T> T tryDefault(T defaultValue, java.util.concurrent.Callable<T> work) {
        try {
            return work.call();
        } catch (Throwable e) {
            return defaultValue;
        }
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

    public static abstract class HasLogger {
        public final Logger logger = BetterFoliageMod.logger(this);
        public final Logger detailLogger = BetterFoliageMod.detailLogger(this);
    }

    public static void logTextureColor(Logger logger, Level level, String description, Quads.HSB avgColor) {
        Quads.Color rgb = avgColor.asColor();
        logger.log(level, description + " average color RGB[" + rgb.red + "," + rgb.green + "," + rgb.blue
                + "], HSB[" + avgColor.hue + "," + avgColor.saturation + "," + avgColor.brightness + "]");
    }

    public static net.minecraft.client.resources.model.BakedModel getBlockModel(BlockState state) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getBlockModel(state);
    }
}