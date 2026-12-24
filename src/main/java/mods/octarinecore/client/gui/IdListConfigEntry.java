package mods.octarinecore.client.gui;

import cpw.mods.fml.client.config.ConfigGuiType;
import cpw.mods.fml.client.config.DummyConfigElement;
import cpw.mods.fml.client.config.GuiConfig;
import cpw.mods.fml.client.config.GuiConfigEntries;
import cpw.mods.fml.client.config.IConfigElement;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static net.minecraft.util.EnumChatFormatting.GOLD;
import static net.minecraft.util.EnumChatFormatting.YELLOW;

public abstract class IdListConfigEntry<T> extends GuiConfigEntries.CategoryEntry {

    public IdListConfigEntry(GuiConfig owningScreen, GuiConfigEntries owningEntryList, IConfigElement configElement) {
        super(owningScreen, owningEntryList, configElement);
        Utils.stripTooltipDefaultText((List<String>) toolTip);
    }

    public List<ItemWrapperElement> createChildren() {
        List<ItemWrapperElement> children = new ArrayList<ItemWrapperElement>();
        List<Integer> current = new ArrayList<Integer>();
        for (Object value : configElement.getList()) current.add((Integer) value);
        List<Integer> defaults = new ArrayList<Integer>();
        for (Object value : configElement.getDefaults()) defaults.add((Integer) value);
        for (T item : baseSet()) {
            children.add(new ItemWrapperElement(item, current.contains(itemId(item)), defaults.contains(itemId(item))));
        }
        return children;
    }

    @Override
    public GuiScreen buildChildScreen() {
        return new GuiConfig(this.owningScreen, new ArrayList<IConfigElement>(createChildren()), this.owningScreen.modID,
            owningScreen.allRequireWorldRestart || this.configElement.requiresWorldRestart(),
            owningScreen.allRequireMcRestart || this.configElement.requiresMcRestart(), this.owningScreen.title,
            ((this.owningScreen.titleLine2 == null ? "" : this.owningScreen.titleLine2) + " > " + this.name));
    }

    @Override
    public boolean saveConfigElement() {
        boolean requiresRestart = ((GuiConfig) childScreen).entryList.saveConfigElements();
        List<?> children = ((GuiConfig) childScreen).configElements;
        List<Integer> ids = new ArrayList<Integer>();
        for (Object child : children) {
            ItemWrapperElement element = (ItemWrapperElement) child;
            if (Boolean.TRUE.equals(element.booleanValue())) ids.add(itemId(element.item));
        }
        Collections.sort(ids);
        ((IConfigElement) configElement).set(ids.toArray(new Integer[ids.size()]));
        return requiresRestart;
    }

    public abstract List<T> baseSet();

    public abstract int itemId(T item);

    public abstract String itemName(T item);

    public class ItemWrapperElement extends DummyConfigElement<Boolean> {
        public final T item;
        public final boolean defaultValueStored;

        public ItemWrapperElement(T item, boolean value, boolean defaultValue) {
            super(IdListConfigEntry.this.itemName(item), defaultValue, ConfigGuiType.BOOLEAN, IdListConfigEntry.this.itemName(item));
            this.item = item;
            this.defaultValueStored = defaultValue;
            set(value);
        }

        @Override
        public String getComment() {
            return I18n.format(configElement.getLanguageKey() + ".tooltip.element", GOLD + itemName(item) + YELLOW);
        }

        @Override
        public void set(Boolean value) {
            this.value = value;
        }

        public void setDefault(boolean value) {
            this.defaultValue = value;
        }

        public Boolean booleanValue() {
            return (Boolean) value;
        }
    }
}
