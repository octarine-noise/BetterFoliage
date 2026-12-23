package mods.betterfoliage.fabric;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.fabric.integration.SodiumIntegration;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;

public class BetterFoliageFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        BetterFoliageMod.init();
        if (FabricLoader.getInstance().isModLoaded("sodium")) {
            SodiumIntegration.init();
        }

        KeyBindingHelper.registerKeyBinding(BetterFoliageMod.configKey);
        ClientTickEvents.START_CLIENT_TICK.register(BetterFoliageMod::onClientTickStart);
        ClientTickEvents.END_CLIENT_TICK.register(BetterFoliageMod::onClientTick);
    }
}
