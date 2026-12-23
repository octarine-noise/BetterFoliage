package mods.betterfoliage.platform;

import mods.betterfoliage.platform.services.IPlatformHelper;

import java.util.ServiceLoader;

/**
 * Loads the loader specific implementations of the service interfaces, declared in META-INF/services of each loader.
 */
public final class Services {

    public static final IPlatformHelper PLATFORM = load(IPlatformHelper.class);

    private Services() {
    }

    public static <T> T load(Class<T> clazz) {
        return ServiceLoader.load(clazz, Services.class.getClassLoader())
                .findFirst()
                .orElseThrow(() -> new NullPointerException("Failed to load service for " + clazz.getName()));
    }
}
