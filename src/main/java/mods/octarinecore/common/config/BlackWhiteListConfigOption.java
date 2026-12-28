package mods.octarinecore.common.config;

import mods.octarinecore.Utils;
import mods.octarinecore.client.gui.NonVerboseArrayEntry;
import net.minecraft.client.resources.IResource;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public abstract class BlackWhiteListConfigOption<VALUE> extends DelegatingConfig.ConfigPropertyBase {

    public final String domain;
    public final String path;
    public final List<VALUE> blackList = new ArrayList<VALUE>();
    public final List<VALUE> whiteList = new ArrayList<VALUE>();
    public Property blacklistProperty;
    public Property whitelistProperty;

    public BlackWhiteListConfigOption(String domain, String path) {
        this.domain = domain;
        this.path = path;
    }

    @Override
    public boolean hasChanged() {
        return (blacklistProperty != null && blacklistProperty.hasChanged())
            || (whitelistProperty != null && whitelistProperty.hasChanged());
    }

    @Override
    public List<Property> getGuiProperties() {
        return Arrays.asList(whitelistProperty, blacklistProperty);
    }

    @Override
    public void attach(Configuration target, String langPrefix, String categoryName, String propertyName) {
        lang = null;
        Utils.Pair<String[], String[]> defaults = readDefaults(domain, path);
        blacklistProperty = target.get(categoryName, propertyName + "Blacklist", defaults.first);
        whitelistProperty = target.get(categoryName, propertyName + "Whitelist", defaults.second);
        for (Property property : Arrays.asList(blacklistProperty, whitelistProperty)) {
            property.setConfigEntryClass(NonVerboseArrayEntry.class);
            property.setLanguageKey(langPrefix + "." + categoryName + "." + property.getName());
        }
        read();
    }

    public abstract VALUE convertValue(String line);

    @Override
    public void read() {
        readList(blackList, blacklistProperty);
        readList(whiteList, whitelistProperty);
    }

    private void readList(List<VALUE> target, Property property) {
        target.clear();
        for (String line : property.getStringList()) {
            VALUE value = convertValue(line);
            if (value != null) target.add(value);
        }
    }

    public Utils.Pair<String[], String[]> readDefaults(String domain, String path) {
        List<String> black = new ArrayList<String>();
        List<String> white = new ArrayList<String>();
        IResource resource = mods.octarinecore.client.resource.Utils.get(
            mods.octarinecore.client.resource.Utils.resourceManager(), domain, path);
        List<String> defaults = resource == null ? null : mods.octarinecore.client.resource.Utils.getLines(resource);
        if (defaults != null) {
            for (String line : defaults) {
                String trimmed = line.trim();
                if (trimmed.startsWith("//") || trimmed.isEmpty()) continue;
                if (trimmed.startsWith("-")) black.add(trimmed.substring(1));
                else white.add(trimmed);
            }
        }
        return Utils.Pair.of(black.toArray(new String[black.size()]), white.toArray(new String[white.size()]));
    }
}
