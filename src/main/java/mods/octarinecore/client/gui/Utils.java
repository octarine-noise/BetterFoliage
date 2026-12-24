package mods.octarinecore.client.gui;

import net.minecraft.util.EnumChatFormatting;

import java.util.Iterator;
import java.util.List;

public final class Utils {
    private Utils() {}

    public static void stripTooltipDefaultText(List<String> tooltip) {
        boolean defaultRows = false;
        Iterator<String> iter = tooltip.iterator();
        while (iter.hasNext()) {
            if (iter.next().startsWith(EnumChatFormatting.AQUA.toString())) defaultRows = true;
            if (defaultRows) iter.remove();
        }
    }
}
