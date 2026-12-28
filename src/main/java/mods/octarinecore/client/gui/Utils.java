package mods.octarinecore.client.gui;

import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;

import java.util.Iterator;
import java.util.List;

public final class Utils {

    private Utils() {}

    public static void stripTooltipDefaultText(List<String> tooltip) {
        boolean defaultRows = false;
        Iterator<String> iter = tooltip.iterator();
        while (iter.hasNext()) {
            if (iter.next().startsWith(TextFormatting.AQUA.toString())) defaultRows = true;
            if (defaultRows) iter.remove();
        }
    }

    public static TextComponentString textComponent(String msg) {
        return textComponent(msg, TextFormatting.GRAY);
    }

    public static TextComponentString textComponent(String msg, TextFormatting color) {
        Style style = new Style();
        style.setColor(color);
        TextComponentString component = new TextComponentString(msg);
        component.setStyle(style);
        return component;
    }
}
