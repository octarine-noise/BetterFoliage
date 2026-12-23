package mods.betterfoliage;

import net.minecraftforge.fml.loading.FMLLoader;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.connect.IMixinConnector;

public class MixinConnector implements IMixinConnector {
    @Override
    public void connect() {
        Mixins.addConfiguration("betterfoliage.common.mixins.json");

        try {
            Class.forName("optifine.OptiFineTransformationService");
            Mixins.addConfiguration("betterfoliage.optifine.mixins.json");
        } catch (ClassNotFoundException e) {
            // Embeddium also registers a "rubidium" stub mod, so it has to be checked first
            if (isModPresent("embeddium")) {
                Mixins.addConfiguration("betterfoliage.embeddium.mixins.json");
            } else if (isModPresent("rubidium")) {
                Mixins.addConfiguration("betterfoliage.rubidium.mixins.json");
            } else {
                Mixins.addConfiguration("betterfoliage.vanilla.mixins.json");
            }
        }
    }

    private static boolean isModPresent(String modId) {
        try {
            return FMLLoader.getLoadingModList().getModFileById(modId) != null;
        } catch (Throwable e) {
            return false;
        }
    }
}
