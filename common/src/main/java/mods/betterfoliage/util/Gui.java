package mods.betterfoliage.util;

import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.ChatFormatting;

public final class Gui {

    private Gui() {}

    public static final Style styleGray = Style.EMPTY.applyFormats(ChatFormatting.GRAY);

    public static MutableComponent asText(String str) {
        return Component.literal(str).setStyle(styleGray);
    }
}