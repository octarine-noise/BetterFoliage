package mods.octarinecore.client.gui;

import cpw.mods.fml.client.config.GuiConfig;
import cpw.mods.fml.client.config.GuiConfigEntries;
import cpw.mods.fml.client.config.IConfigElement;
import net.minecraft.client.resources.I18n;

import java.util.List;

import static net.minecraft.util.EnumChatFormatting.AQUA;

public class NonVerboseArrayEntry extends GuiConfigEntries.ArrayEntry {

    public NonVerboseArrayEntry(GuiConfig owningScreen, GuiConfigEntries owningEntryList, IConfigElement configElement) {
        super(owningScreen, owningEntryList, configElement);
        Utils.stripTooltipDefaultText((List<String>) toolTip);
        String shortDefaults = I18n.format(configElement.getLanguageKey() + ".arrayEntry", configElement.getDefaults().length);
        toolTip.addAll(mc.fontRenderer.listFormattedStringToWidth(AQUA + I18n.format("fml.configgui.tooltip.default", shortDefaults), 300));
    }

    @Override
    public void updateValueButtonText() {
        btnValue.displayString = I18n.format(configElement.getLanguageKey() + ".arrayEntry", currentValues.length);
    }
}
