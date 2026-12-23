package mods.betterfoliage.fabric;

import mods.betterfoliage.BetterFoliageMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
public class BetterFoliageFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        BetterFoliageMod.init();

        KeyBindingHelper.registerKeyBinding(BetterFoliageMod.configKey);
        ClientTickEvents.START_CLIENT_TICK.register(BetterFoliageMod::onClientTickStart);
        ClientTickEvents.END_CLIENT_TICK.register(BetterFoliageMod::onClientTick);
    }
}
