package mods.betterfoliage.neoforge;

import mods.betterfoliage.BetterFoliageMod;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

final class BetterFoliageNeoForgeClient {

    private BetterFoliageNeoForgeClient() {
    }

    static void init(IEventBus modBus, ModContainer container) {
        BetterFoliageMod.init();

        container.registerExtensionPoint(
                IConfigScreenFactory.class,
                (IConfigScreenFactory) (mod, parent) -> BetterFoliageMod.createConfigScreen(parent)
        );

        modBus.addListener(BetterFoliageNeoForgeClient::onRegisterKeyMappings);
        NeoForge.EVENT_BUS.addListener(BetterFoliageNeoForgeClient::onClientTickStart);
        NeoForge.EVENT_BUS.addListener(BetterFoliageNeoForgeClient::onClientTickEnd);
    }

    private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(BetterFoliageMod.KEY_CATEGORY);
        event.register(BetterFoliageMod.configKey);
    }

    private static void onClientTickStart(ClientTickEvent.Pre event) {
        BetterFoliageMod.onClientTickStart(Minecraft.getInstance());
    }

    private static void onClientTickEnd(ClientTickEvent.Post event) {
        BetterFoliageMod.onClientTick(Minecraft.getInstance());
    }
}
