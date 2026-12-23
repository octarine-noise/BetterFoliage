package mods.betterfoliage.forge;

import mods.betterfoliage.BetterFoliageMod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(BetterFoliageMod.MOD_ID)
public class BetterFoliageForge {

    public BetterFoliageForge() {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            BetterFoliageForgeClient.init(FMLJavaModLoadingContext.get().getModEventBus());
        }
    }
}
