package mods.betterfoliage.fabric.integration;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import mods.betterfoliage.BetterFoliageMod;

/**
 * Opens the config screen from Mod Menu.
 */
public class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return BetterFoliageMod::createConfigScreen;
    }
}
