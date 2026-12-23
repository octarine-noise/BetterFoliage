package mods.betterfoliage.util;

import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.ChatFormatting;

public final class Gui {

    private Gui() {}

    public static final Style styleGray = Style.EMPTY.applyFormats(ChatFormatting.GRAY);

    public static MutableComponent asText(String str) {
        return new TextComponent(str).setStyle(styleGray);
    }
}