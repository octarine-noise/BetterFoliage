package mods.betterfoliage.fabric;

import mods.betterfoliage.BetterFoliageMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
public class BetterFoliageFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        BetterFoliageMod.init();

        KeyMappingHelper.registerKeyMapping(BetterFoliageMod.configKey);
        ClientTickEvents.START_CLIENT_TICK.register(BetterFoliageMod::onClientTickStart);
        ClientTickEvents.END_CLIENT_TICK.register(BetterFoliageMod::onClientTick);
    }
}
