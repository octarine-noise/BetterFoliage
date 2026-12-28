package mods.octarinecore.common.config;

import mods.octarinecore.client.gui.NonVerboseArrayEntry;
import mods.octarinecore.client.resource.Utils;
import net.minecraft.client.resources.IResource;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class StringListConfigOption<VALUE> extends DelegatingConfig.ConfigPropertyBase {

    public final String domain;
    public final String path;
    public final List<VALUE> list = new ArrayList<VALUE>();
    public Property listProperty;

    public StringListConfigOption(String domain, String path) {
        this.domain = domain;
        this.path = path;
    }

    @Override
    public boolean hasChanged() {
        return listProperty != null && listProperty.hasChanged();
    }

    @Override
    public List<Property> getGuiProperties() {
        return Collections.singletonList(listProperty);
    }

    @Override
    public void attach(Configuration target, String langPrefix, String categoryName, String propertyName) {
        lang = null;
        String[] defaults = readDefaults(domain, path);
        listProperty = target.get(categoryName, propertyName, defaults);
        listProperty.setConfigEntryClass(NonVerboseArrayEntry.class);
        listProperty.setLanguageKey(langPrefix + "." + categoryName + "." + listProperty.getName());
        read();
    }

    public abstract VALUE convertValue(String line);

    @Override
    public void read() {
        list.clear();
        for (String line : listProperty.getStringList()) {
            VALUE value = convertValue(line);
            if (value != null) list.add(value);
        }
    }

    public String[] readDefaults(String domain, String path) {
        List<String> result = new ArrayList<String>();
        IResource resource = Utils.get(Utils.resourceManager(), domain, path);
        List<String> defaults = resource == null ? null : Utils.getLines(resource);
        if (defaults != null) {
            for (String line : defaults) {
                String trimmed = line.trim();
                if (!trimmed.startsWith("//") && !trimmed.isEmpty()) result.add(trimmed);
            }
        }
        return result.toArray(new String[result.size()]);
    }
}
