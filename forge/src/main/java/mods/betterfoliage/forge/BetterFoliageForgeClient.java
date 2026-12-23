package mods.betterfoliage.forge;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.forge.integration.EmbeddiumIntegration;
import mods.betterfoliage.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;

final class BetterFoliageForgeClient {

    private BetterFoliageForgeClient() {
    }

    static void init(IEventBus modBus) {
        BetterFoliageMod.init();
        if (Services.PLATFORM.isModLoaded("embeddium") || Services.PLATFORM.isModLoaded("rubidium")) {
            EmbeddiumIntegration.init();
        }

        ModLoadingContext.get().registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((client, parent) -> BetterFoliageMod.createConfigScreen(parent))
        );

        modBus.addListener(BetterFoliageForgeClient::onRegisterKeyMappings);
        MinecraftForge.EVENT_BUS.addListener(BetterFoliageForgeClient::onClientTick);
    }

    private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(BetterFoliageMod.configKey);
    }

    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            BetterFoliageMod.onClientTickStart(Minecraft.getInstance());
        } else {
            BetterFoliageMod.onClientTick(Minecraft.getInstance());
        }
    }
}
