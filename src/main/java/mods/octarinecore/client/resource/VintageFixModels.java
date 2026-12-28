package mods.octarinecore.client.resource;

import mods.octarinecore.metaprog.Reflection;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.IModel;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Optional VintageFix Dynamic Resources lookup. Missing VintageFix is a no-op. */
public final class VintageFixModels {

    private static Boolean available;
    private static Field instanceField;
    private static Method getObject;

    private VintageFixModels() {}

    public static boolean isAvailable() {
        ensureInit();
        return Boolean.TRUE.equals(available);
    }

    public static IModel get(ModelResourceLocation loc) {
        if (!isAvailable() || loc == null) return null;
        if ("forestry".equals(loc.getNamespace())) return null;
        try {
            Object provider = instanceField.get(null);
            if (provider == null) return null;
            Object model = getObject.invoke(provider, (ResourceLocation) loc);
            return model instanceof IModel ? (IModel) model : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static synchronized void ensureInit() {
        if (available != null) return;
        available = Boolean.FALSE;
        try {
            Class<?> clazz = Reflection.getJavaClass("org.embeddedt.vintagefix.dynamicresources.model.DynamicModelProvider");
            if (clazz == null) return;
            instanceField = clazz.getField("instance");
            getObject = clazz.getMethod("getObject", ResourceLocation.class);
            available = Boolean.TRUE;
        } catch (Throwable ignored) {
        }
    }
}
