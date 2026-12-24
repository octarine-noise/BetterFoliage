package mods.betterfoliage.client.gui;

import cpw.mods.fml.client.IModGuiFactory;
import cpw.mods.fml.client.config.GuiConfig;
import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.config.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;

import java.util.HashSet;
import java.util.Set;

public class ConfigGuiFactory implements IModGuiFactory {

    @Override
    public void initialize(Minecraft minecraftInstance) {
    }

    @Override
    public Class<? extends GuiScreen> mainConfigGuiClass() {
        return ConfigGuiBetterFoliage.class;
    }

    @Override
    public Set<RuntimeOptionCategoryElement> runtimeGuiCategories() {
        return new HashSet<RuntimeOptionCategoryElement>();
    }

    @Override
    public RuntimeOptionGuiHandler getHandlerFor(RuntimeOptionCategoryElement element) {
        return null;
    }

    public static class ConfigGuiBetterFoliage extends GuiConfig {
        public ConfigGuiBetterFoliage(GuiScreen parentScreen) {
            super(
                parentScreen,
                Config.INSTANCE.rootGuiElements,
                BetterFoliageMod.MOD_ID,
                null,
                false,
                false,
                BetterFoliageMod.MOD_NAME
            );
        }
    }
}
