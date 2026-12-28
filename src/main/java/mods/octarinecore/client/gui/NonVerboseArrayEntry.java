package mods.octarinecore.client.gui;

import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.client.config.GuiConfig;
import net.minecraftforge.fml.client.config.GuiConfigEntries;
import net.minecraftforge.fml.client.config.IConfigElement;

import java.util.List;

public class NonVerboseArrayEntry extends GuiConfigEntries.ArrayEntry {

    public NonVerboseArrayEntry(GuiConfig owningScreen, GuiConfigEntries owningEntryList, IConfigElement configElement) {
        super(owningScreen, owningEntryList, configElement);
        @SuppressWarnings("unchecked")
        List<String> tooltip = (List<String>) toolTip;
        Utils.stripTooltipDefaultText(tooltip);
        String shortDefaults = I18n.format(configElement.getLanguageKey() + ".arrayEntry", configElement.getDefaults().length);
        toolTip.addAll(mc.fontRenderer.listFormattedStringToWidth(
            TextFormatting.AQUA + I18n.format("fml.configgui.tooltip.default", shortDefaults), 300));
    }

    @Override
    public void updateValueButtonText() {
        btnValue.displayString = I18n.format(configElement.getLanguageKey() + ".arrayEntry", currentValues.length);
    }
}
