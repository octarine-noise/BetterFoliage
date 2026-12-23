package mods.betterfoliage.neoforge;

import mods.betterfoliage.BetterFoliageMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(BetterFoliageMod.MOD_ID)
public class BetterFoliageNeoForge {

    public BetterFoliageNeoForge(IEventBus modBus, ModContainer container, Dist dist) {
        if (dist == Dist.CLIENT) {
            BetterFoliageNeoForgeClient.init(modBus, container);
        }
    }
}
