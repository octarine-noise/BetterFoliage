package mods.betterfoliage.util;

import net.minecraft.util.text.IFormattableTextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextFormatting;

public final class Gui {

    private Gui() {}

    public static final Style styleGray = Style.EMPTY.applyFormats(TextFormatting.GRAY);

    public static IFormattableTextComponent asText(String str) {
        return new StringTextComponent(str).setStyle(styleGray);
    }
}