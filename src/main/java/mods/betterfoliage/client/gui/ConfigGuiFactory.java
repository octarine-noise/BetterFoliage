package mods.betterfoliage.client.gui;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.config.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.client.IModGuiFactory;
import net.minecraftforge.fml.client.config.GuiConfig;

import java.util.HashSet;
import java.util.Set;

public class ConfigGuiFactory implements IModGuiFactory {

    @Override
    public void initialize(Minecraft minecraftInstance) {}

    @Override
    public boolean hasConfigGui() {
        return true;
    }

    @Override
    public Set<RuntimeOptionCategoryElement> runtimeGuiCategories() {
        return new HashSet<RuntimeOptionCategoryElement>();
    }

    @Override
    public GuiScreen createConfigGui(GuiScreen parentScreen) {
        return createBFConfigGui(parentScreen);
    }

    public static GuiConfig createBFConfigGui(GuiScreen parentScreen) {
        return new GuiConfig(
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
