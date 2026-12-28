package mods.betterfoliage.client.integration;

import mods.betterfoliage.client.Client;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Level;

/**
 * Detects Embeddium Legacy. Chunk meshing still goes through {@code BufferBuilder},
 * so Better Foliage only needs the meshing-task transformer hook.
 */
@SideOnly(Side.CLIENT)
public final class EmbeddiumIntegration {

    private EmbeddiumIntegration() {}

    private static boolean resolved;
    private static boolean available;

    public static boolean isAvailable() {
        resolve();
        return available;
    }

    private static void resolve() {
        if (resolved) return;
        resolved = true;
        try {
            Class.forName("org.taumc.celeritas.impl.render.terrain.compile.task.ChunkBuilderMeshingTask");
            available = true;
            Client.log(Level.INFO, "Embeddium Legacy render bridge is enabled");
        } catch (Throwable t) {
            available = false;
        }
    }
}
