package mods.betterfoliage.config;

import me.shedaniel.clothconfig2.api.AbstractConfigListEntry;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.gui.entries.SubCategoryListEntry;
import me.shedaniel.clothconfig2.impl.builders.SubCategoryBuilder;
import mods.betterfoliage.config.Delegate.BooleanValue;
import mods.betterfoliage.config.Delegate.DelegatingConfigGroup;
import mods.betterfoliage.config.Delegate.DelegatingConfigNode;
import mods.betterfoliage.config.Delegate.DoubleValue;
import mods.betterfoliage.config.Delegate.IntValue;
import mods.betterfoliage.util.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Builds the config screen with Cloth Config. Only loaded when Cloth Config is present.
 */
public final class ClothGui {

    private ClothGui() {
    }

    public static Screen clothGuiRoot(
            DelegatingConfigGroup group,
            Screen parentScreen,
            List<String> prefix,
            ResourceLocation background,
            Runnable saveAction
    ) {
        List<String> titlePath = new ArrayList<>(prefix);
        titlePath.add("title");
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parentScreen)
                .setTitle(Gui.asText(I18n.get(String.join(".", titlePath))))
                .setDefaultBackgroundTexture(background)
                .setSavingRunnable(saveAction);
        for (AbstractConfigListEntry<?> rootCategory : createGroupNode(group, prefix).getValue()) {
            builder.getOrCreateCategory(Gui.asText("main")).addEntry(rootCategory);
        }
        return builder.build();
    }

    private static AbstractConfigListEntry<?> createClothNode(DelegatingConfigNode node, List<String> path) {
        if (node instanceof DelegatingConfigGroup) {
            return createGroupNode((DelegatingConfigGroup) node, path);
        }
        if (node instanceof BooleanValue) {
            BooleanValue value = (BooleanValue) node;
            String key = value.langKey.apply(path);
            return ConfigEntryBuilder.create()
                    .startBooleanToggle(Delegate.translate(key), value.get())
                    .setTooltip(Delegate.optionalTooltip(key))
                    .setSaveConsumer(value::set)
                    .build();
        }
        if (node instanceof IntValue) {
            IntValue value = (IntValue) node;
            String key = value.langKey.apply(path);
            return ConfigEntryBuilder.create()
                    .startIntField(Delegate.translate(key), value.get())
                    .setTooltip(Delegate.optionalTooltip(key))
                    .setMin(value.min).setMax(value.max)
                    .setSaveConsumer(value::set)
                    .build();
        }
        if (node instanceof DoubleValue) {
            DoubleValue value = (DoubleValue) node;
            String key = value.langKey.apply(path);
            return ConfigEntryBuilder.create()
                    .startDoubleField(Delegate.translate(key), value.get())
                    .setTooltip(Delegate.optionalTooltip(key))
                    .setMin(value.min).setMax(value.max)
                    .setSaveConsumer(value::set)
                    .build();
        }
        throw new IllegalArgumentException("Unknown config node " + node);
    }

    private static SubCategoryListEntry createGroupNode(DelegatingConfigGroup group, List<String> path) {
        String pathKey = String.join(".", path);
        SubCategoryBuilder builder = ConfigEntryBuilder.create()
                .startSubCategory(Delegate.translate(pathKey))
                .setTooltip(Delegate.translateTooltip(pathKey))
                .setExpanded(false);
        for (Map.Entry<String, DelegatingConfigNode> entry : group.children.entrySet()) {
            List<String> childPath = new ArrayList<>(path);
            childPath.add(entry.getKey());
            builder.add(createClothNode(entry.getValue(), childPath));
        }
        return builder.build();
    }
}
