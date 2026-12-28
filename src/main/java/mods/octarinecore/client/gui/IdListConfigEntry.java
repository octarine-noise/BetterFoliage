package mods.octarinecore.client.gui;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.client.config.ConfigGuiType;
import net.minecraftforge.fml.client.config.DummyConfigElement;
import net.minecraftforge.fml.client.config.GuiConfig;
import net.minecraftforge.fml.client.config.GuiConfigEntries;
import net.minecraftforge.fml.client.config.IConfigElement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Base class for a config GUI element.
 * The GUI representation is a list of toggleable objects.
 * The config representation is an integer list of the selected objects' IDs.
 */
public abstract class IdListConfigEntry<T> extends GuiConfigEntries.CategoryEntry {

    public IdListConfigEntry(GuiConfig owningScreen, GuiConfigEntries owningEntryList, IConfigElement configElement) {
        super(owningScreen, owningEntryList, configElement);
        @SuppressWarnings("unchecked")
        List<String> tooltip = (List<String>) toolTip;
        Utils.stripTooltipDefaultText(tooltip);
    }

    /** Create the child GUI elements. */
    public List<ItemWrapperElement> createChildren() {
        List<ItemWrapperElement> children = new ArrayList<ItemWrapperElement>();
        List<Integer> current = toIntList(configElement.getList());
        List<Integer> defaults = toIntList(configElement.getDefaults());

        for (T item : getBaseSet()) {
            children.add(new ItemWrapperElement(item, current.contains(itemId(item)), defaults.contains(itemId(item))));
        }
        return children;
    }

    private static List<Integer> toIntList(Object[] values) {
        List<Integer> result = new ArrayList<Integer>();
        if (values == null) return result;
        for (Object value : values) {
            try {
                result.add(Integer.parseInt(String.valueOf(value)));
            } catch (NumberFormatException ignored) {
            }
        }
        return result;
    }

    @Override
    public GuiScreen buildChildScreen() {
        List<IConfigElement> children = new ArrayList<IConfigElement>();
        children.addAll(createChildren());
        return new GuiConfig(
            this.owningScreen,
            children,
            this.owningScreen.modID,
            owningScreen.allRequireWorldRestart || this.configElement.requiresWorldRestart(),
            owningScreen.allRequireMcRestart || this.configElement.requiresMcRestart(),
            this.owningScreen.title,
            (this.owningScreen.titleLine2 == null ? "" : this.owningScreen.titleLine2) + " > " + this.name
        );
    }

    @Override
    public boolean saveConfigElement() {
        boolean requiresRestart = ((GuiConfig) childScreen).entryList.saveConfigElements();
        @SuppressWarnings("unchecked")
        List<IConfigElement> rawChildren = ((GuiConfig) childScreen).configElements;
        List<Integer> ids = new ArrayList<Integer>();
        for (IConfigElement child : rawChildren) {
            ItemWrapperElement wrapper = (ItemWrapperElement) child;
            if (Boolean.TRUE.equals(wrapper.getBooleanValue())) ids.add(itemId(wrapper.item));
        }
        Collections.sort(ids);
        Integer[] values = ids.toArray(new Integer[ids.size()]);
        configElement.set(values);
        return requiresRestart;
    }

    public abstract List<T> getBaseSet();
    public abstract int itemId(T item);
    public abstract String itemName(T item);

    /** Child config GUI element of a single toggleable object. */
    public class ItemWrapperElement extends DummyConfigElement {
        public final T item;

        @SuppressWarnings("unchecked")
        public ItemWrapperElement(T item, boolean value, boolean defaultValue) {
            super(itemName(item), defaultValue, ConfigGuiType.BOOLEAN, itemName(item));
            this.item = item;
            this.value = value;
            this.defaultValue = defaultValue;
        }

        @Override
        public String getComment() {
            return I18n.format(configElement.getLanguageKey() + ".tooltip.element",
                TextFormatting.GOLD + itemName(item) + TextFormatting.YELLOW);
        }

        public Boolean getBooleanValue() {
            Object current = get();
            if (current instanceof Boolean) return (Boolean) current;
            return Boolean.valueOf(String.valueOf(current));
        }
    }
}
