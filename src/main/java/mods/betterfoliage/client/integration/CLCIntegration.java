package mods.betterfoliage.client.integration;

import mods.betterfoliage.client.Client;
import mods.betterfoliage.loader.Refs;
import org.apache.logging.log4j.Level;

import java.util.Arrays;

/**
 * Integration for Colored Lights Core.
 */
public class CLCIntegration {

    public static final CLCIntegration INSTANCE = new CLCIntegration();

    static {
        if (Refs.INSTANCE.CLCLoadingPlugin.element() != null) {
            Client.log(Level.INFO, "Colored Lights Core integration enabled");
            mods.octarinecore.client.render.PixelFormat.brightnessComponents = Arrays.asList(4, 8, 12, 16, 20);
        }
    }
}
