package mods.octarinecore.common.config;

import com.google.common.collect.LinkedListMultimap;
import mods.betterfoliage.loader.Refs;
import mods.octarinecore.Utils;
import mods.octarinecore.metaprog.Reflection;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.ConfigElement;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.fml.client.config.GuiConfigEntries;
import net.minecraftforge.fml.client.config.IConfigElement;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Supplier;

public abstract class DelegatingConfig {

    public final String modId;
    public final String langPrefix;

    public DelegatingConfig(String modId, String langPrefix) {
        this.modId = modId;
        this.langPrefix = langPrefix;
        MinecraftForge.EVENT_BUS.register(this);
    }

    /** The Configuration backing this config object. */
    public Configuration config;
    public final List<IConfigElement> rootGuiElements = new ArrayList<IConfigElement>();

    public interface PropertyVisitor {
        void visit(String category, String name, ConfigPropertyBase property);
    }

    /** Attach this config object to the given Configuration and update all properties. */
    public void attach(Configuration config) {
        this.config = config;
        LinkedListMultimap<String, String> subProperties = LinkedListMultimap.create();
        rootGuiElements.clear();

        forEachProperty(new PropertyVisitor() {
            @Override
            public void visit(String category, String name, ConfigPropertyBase property) {
                if (property.lang == null) property.lang = category + "." + name;
                property.attach(config, langPrefix, category, name);
                for (Property guiProperty : property.getGuiProperties()) {
                    if (property.guiClass != null) guiProperty.setConfigEntryClass(property.guiClass);
                    if ("global".equals(category)) rootGuiElements.add(new ConfigElement(guiProperty));
                    else subProperties.put(category, guiProperty.getName());
                }
            }
        });
        for (String category : subProperties.keySet()) {
            net.minecraftforge.common.config.ConfigCategory configCategory = config.getCategory(category);
            configCategory.setLanguageKey(langPrefix + "." + category);
            configCategory.setPropertyOrder(subProperties.get(category));
            rootGuiElements.add(new ConfigElement(configCategory));
        }
        save();

        for (String categoryName : config.getCategoryNames()) {
            config.getCategory(categoryName).setShowInGui(subProperties.keySet().contains(categoryName));
        }
    }

    public void forEachProperty(PropertyVisitor init) {
        for (Utils.Pair<String, Object> property : Reflection.reflectFieldsOfType(this, ConfigPropertyBase.class)) {
            init.visit("global", property.first.split("\\$")[0], (ConfigPropertyBase) property.second);
        }
        for (Utils.Pair<String, Object> category : Reflection.reflectNestedObjects(this)) {
            for (Utils.Pair<String, Object> property : Reflection.reflectFieldsOfType(category.second, ConfigPropertyBase.class)) {
                init.visit(category.first, property.first.split("\\$")[0], (ConfigPropertyBase) property.second);
            }
        }
    }

    /** Save changes to the Configuration. */
    public void save() {
        if (config != null && config.hasChanged()) config.save();
    }

    public boolean hasChanged(List<ConfigPropertyBase> elements) {
        for (Utils.Pair<String, Object> category : Reflection.reflectNestedObjects(this)) {
            if (elements.contains(category.second) && config != null && config.getCategory(category.first).hasChanged()) {
                return true;
            }
        }
        final boolean[] changed = new boolean[] { false };
        forEachProperty(new PropertyVisitor() {
            @Override
            public void visit(String category, String name, ConfigPropertyBase property) {
                if (elements.contains(property) && property.hasChanged()) changed[0] = true;
            }
        });
        return changed[0];
    }

    /** Called when the configuration for the mod changes. */
    public abstract void onChange(ConfigChangedEvent.PostConfigChangedEvent event);

    @SubscribeEvent
    public void handleConfigChange(ConfigChangedEvent.PostConfigChangedEvent event) {
        if (event.getModID().equals(modId)) {
            forEachProperty(new PropertyVisitor() {
                @Override
                public void visit(String category, String name, ConfigPropertyBase prop) {
                    prop.read();
                }
            });
            onChange(event);
            save();
            Refs.resetChangedState.invoke(config);
        }
    }

    /** Get a nested config property by field name. */
    public static ConfigPropertyBase get(Object self, String name) {
        ConfigPropertyBase direct = Reflection.reflectField(self, name);
        if (direct != null) return direct;
        return Reflection.reflectField(self, name + "$delegate");
    }

    public static abstract class ConfigPropertyBase {
        public String lang;
        public Class<? extends GuiConfigEntries.IConfigEntry> guiClass;

        public abstract boolean hasChanged();

        public abstract void attach(Configuration target, String langPrefix, String categoryName, String propertyName);

        public abstract List<Property> getGuiProperties();

        public void read() {}
    }

    public static class ObsoleteConfigProperty extends ConfigPropertyBase {
        @Override
        public void attach(Configuration target, String langPrefix, String categoryName, String propertyName) {
            if (target.getCategory(categoryName) != null) target.getCategory(categoryName).remove(propertyName);
        }

        @Override
        public List<Property> getGuiProperties() {
            return Collections.emptyList();
        }

        @Override
        public boolean hasChanged() {
            return false;
        }
    }

    public static abstract class ConfigPropertyDelegate<T> extends ConfigPropertyBase {
        public T cached;
        public Property property;

        @Override
        public List<Property> getGuiProperties() {
            return Collections.singletonList(property);
        }

        @Override
        public boolean hasChanged() {
            return property != null && property.hasChanged();
        }

        public ConfigPropertyDelegate<T> lang(String lang) {
            this.lang = lang;
            return this;
        }

        public abstract T read(Property property);

        public abstract void write(Property property, T value);

        public abstract Property resolve(Configuration target, String category, String name);

        public T get() {
            if (cached != null) return cached;
            cached = read(property);
            return cached;
        }

        public void set(T value) {
            cached = value;
            write(property, value);
        }

        @Override
        public void read() {
            cached = null;
        }

        @Override
        public void attach(Configuration target, String langPrefix, String categoryName, String propertyName) {
            cached = null;
            property = resolve(target, categoryName, propertyName);
            property.setLanguageKey(langPrefix + "." + lang);
        }
    }

    public static class ConfigPropertyDouble extends ConfigPropertyDelegate<Double> {
        public final double min;
        public final double max;
        public final double defaultValue;

        public ConfigPropertyDouble(double min, double max, double defaultValue) {
            this.min = min;
            this.max = max;
            this.defaultValue = defaultValue;
        }

        @Override
        public Property resolve(Configuration target, String category, String name) {
            Property prop = target.get(category, name, defaultValue, null);
            prop.setMinValue(min);
            prop.setMaxValue(max);
            return prop;
        }

        @Override
        public Double read(Property property) {
            return property.getDouble();
        }

        @Override
        public void write(Property property, Double value) {
            property.set(value);
        }

        @Override
        public ConfigPropertyDouble lang(String lang) {
            super.lang(lang);
            return this;
        }
    }

    public static class ConfigPropertyFloat extends ConfigPropertyDelegate<Float> {
        public final double min;
        public final double max;
        public final double defaultValue;

        public ConfigPropertyFloat(double min, double max, double defaultValue) {
            this.min = min;
            this.max = max;
            this.defaultValue = defaultValue;
        }

        @Override
        public Property resolve(Configuration target, String category, String name) {
            Property prop = target.get(category, name, defaultValue, null);
            prop.setMinValue(min);
            prop.setMaxValue(max);
            return prop;
        }

        @Override
        public Float read(Property property) {
            return (float) property.getDouble();
        }

        @Override
        public void write(Property property, Float value) {
            property.set(value.doubleValue());
        }

        @Override
        public ConfigPropertyFloat lang(String lang) {
            super.lang(lang);
            return this;
        }
    }

    public static class ConfigPropertyInt extends ConfigPropertyDelegate<Integer> {
        public final int min;
        public final int max;
        public final int defaultValue;

        public ConfigPropertyInt(int min, int max, int defaultValue) {
            this.min = min;
            this.max = max;
            this.defaultValue = defaultValue;
        }

        @Override
        public Property resolve(Configuration target, String category, String name) {
            Property prop = target.get(category, name, defaultValue, null);
            prop.setMinValue(min);
            prop.setMaxValue(max);
            return prop;
        }

        @Override
        public Integer read(Property property) {
            return property.getInt();
        }

        @Override
        public void write(Property property, Integer value) {
            property.set(value);
        }

        @Override
        public ConfigPropertyInt lang(String lang) {
            super.lang(lang);
            return this;
        }
    }

    public static class ConfigPropertyLong extends ConfigPropertyDelegate<Long> {
        public final int min;
        public final int max;
        public final int defaultValue;

        public ConfigPropertyLong(int min, int max, int defaultValue) {
            this.min = min;
            this.max = max;
            this.defaultValue = defaultValue;
        }

        @Override
        public Property resolve(Configuration target, String category, String name) {
            Property prop = target.get(category, name, defaultValue, null);
            prop.setMinValue(min);
            prop.setMaxValue(max);
            return prop;
        }

        @Override
        public Long read(Property property) {
            return property.getLong();
        }

        @Override
        public void write(Property property, Long value) {
            property.set(value);
        }

        @Override
        public ConfigPropertyLong lang(String lang) {
            super.lang(lang);
            return this;
        }
    }

    public static class ConfigPropertyBoolean extends ConfigPropertyDelegate<Boolean> {
        public final boolean defaultValue;

        public ConfigPropertyBoolean(boolean defaultValue) {
            this.defaultValue = defaultValue;
        }

        @Override
        public Property resolve(Configuration target, String category, String name) {
            return target.get(category, name, defaultValue, null);
        }

        @Override
        public Boolean read(Property property) {
            return property.getBoolean();
        }

        @Override
        public void write(Property property, Boolean value) {
            property.set(value);
        }

        @Override
        public ConfigPropertyBoolean lang(String lang) {
            super.lang(lang);
            return this;
        }
    }

    public static class ConfigPropertyIntList extends ConfigPropertyDelegate<Integer[]> {
        public final Supplier<Integer[]> defaults;

        public ConfigPropertyIntList(Supplier<Integer[]> defaults) {
            this.defaults = defaults;
        }

        @Override
        public Property resolve(Configuration target, String category, String name) {
            Integer[] values = defaults.get();
            int[] ints = new int[values.length];
            for (int i = 0; i < values.length; i++) ints[i] = values[i];
            return target.get(category, name, ints, null);
        }

        @Override
        public Integer[] read(Property property) {
            int[] ints = property.getIntList();
            Integer[] result = new Integer[ints.length];
            for (int i = 0; i < ints.length; i++) result[i] = ints[i];
            return result;
        }

        @Override
        public void write(Property property, Integer[] value) {
            int[] ints = new int[value.length];
            for (int i = 0; i < value.length; i++) ints[i] = value[i];
            property.set(ints);
        }
    }

    public static ConfigPropertyDouble doubleProp(double defaultValue) {
        return doubleProp(0.0, 1.0, defaultValue);
    }

    public static ConfigPropertyDouble doubleProp(double min, double max, double defaultValue) {
        return new ConfigPropertyDouble(min, max, defaultValue);
    }

    public static ConfigPropertyFloat floatProp(double defaultValue) {
        return floatProp(0.0, 1.0, defaultValue);
    }

    public static ConfigPropertyFloat floatProp(double min, double max, double defaultValue) {
        return new ConfigPropertyFloat(min, max, defaultValue);
    }

    public static ConfigPropertyInt intProp(int max, int defaultValue) {
        return intProp(0, max, defaultValue);
    }

    public static ConfigPropertyInt intProp(int min, int max, int defaultValue) {
        return new ConfigPropertyInt(min, max, defaultValue);
    }

    public static ConfigPropertyLong longProp(int max, int defaultValue) {
        return longProp(0, max, defaultValue);
    }

    public static ConfigPropertyLong longProp(int min, int max, int defaultValue) {
        return new ConfigPropertyLong(min, max, defaultValue);
    }

    public static ConfigPropertyIntList intList(Supplier<Integer[]> defaults) {
        return new ConfigPropertyIntList(defaults);
    }

    public static ConfigPropertyBoolean booleanProp(boolean defaultValue) {
        return new ConfigPropertyBoolean(defaultValue);
    }
}
