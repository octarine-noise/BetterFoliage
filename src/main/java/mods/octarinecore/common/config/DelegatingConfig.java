package mods.octarinecore.common.config;

import com.google.common.collect.LinkedListMultimap;
import cpw.mods.fml.client.config.GuiConfigEntries;
import cpw.mods.fml.client.config.IConfigElement;
import cpw.mods.fml.client.event.ConfigChangedEvent;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import mods.octarinecore.Utils;
import net.minecraftforge.common.config.ConfigElement;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static mods.octarinecore.metaprog.Reflection.reflectFieldsOfType;
import static mods.octarinecore.metaprog.Reflection.reflectNestedObjects;

public abstract class DelegatingConfig {
    public final String modId;
    public final String langPrefix;
    public Configuration config = null;
    public final List<IConfigElement> rootGuiElements = new ArrayList<IConfigElement>();

    public DelegatingConfig(String modId, String langPrefix) {
        this.modId = modId;
        this.langPrefix = langPrefix;
        FMLCommonHandler.instance().bus().register(this);
    }

    public void attach(Configuration config) {
        this.config = config;
        LinkedListMultimap<String, String> subProperties = LinkedListMultimap.create();
        rootGuiElements.clear();

        forEachProperty((category, name, property) -> {
            property.lang = property.lang != null ? property.lang : category + "." + name;
            property.attach(config, langPrefix, category, name);
            for (Property guiProperty : property.guiProperties()) {
                if (property.guiClass != null) guiProperty.setConfigEntryClass(property.guiClass);
                if (category.equals("global")) rootGuiElements.add(ConfigElement.getTypedElement(guiProperty));
                else subProperties.put(category, guiProperty.getName());
            }
        });
        for (String category : subProperties.keySet()) {
            net.minecraftforge.common.config.ConfigCategory configCategory = config.getCategory(category);
            configCategory.setLanguageKey(langPrefix + "." + category);
            configCategory.setPropertyOrder(subProperties.get(category));
            rootGuiElements.add(new ConfigElement(configCategory));
        }
        save();
    }

    public interface PropertyConsumer {
        void accept(String category, String name, ConfigPropertyBase property);
    }

    public void forEachProperty(PropertyConsumer init) {
        for (Utils.Pair<String, Object> property : reflectFieldsOfType(this, ConfigPropertyBase.class)) {
            init.accept("global", propertyName(property.first), (ConfigPropertyBase) property.second);
        }
        for (Utils.Pair<String, Object> category : reflectNestedObjects(this)) {
            for (Utils.Pair<String, Object> property : reflectFieldsOfType(category.second, ConfigPropertyBase.class)) {
                init.accept(category.first, propertyName(property.first), (ConfigPropertyBase) property.second);
            }
        }
    }

    private static String propertyName(String fieldName) {
        int dollar = fieldName.indexOf('$');
        return dollar >= 0 ? fieldName.substring(0, dollar) : fieldName;
    }

    public void save() {
        if (config != null && config.hasChanged()) config.save();
    }

    public boolean hasChanged(Object... elements) {
        for (Utils.Pair<String, Object> category : reflectNestedObjects(this)) {
            if (contains(elements, category.second) && config != null && config.getCategory(category.first).hasChanged()) return true;
        }
        final boolean[] changed = new boolean[] { false };
        forEachProperty((category, name, property) -> {
            if (contains(elements, property) && property.hasChanged()) changed[0] = true;
        });
        return changed[0];
    }

    private static boolean contains(Object[] elements, Object value) {
        for (Object element : elements) {
            if (element == value) return true;
        }
        return false;
    }

    public void onChange(ConfigChangedEvent.OnConfigChangedEvent event) {
        save();
        forEachProperty((c, n, prop) -> prop.read());
    }

    @SubscribeEvent
    public void handleConfigChange(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (event.modID.equals(modId)) onChange(event);
    }

    public static ConfigPropertyDouble double_(double defaultValue) {
        return new ConfigPropertyDouble(0.0, 1.0, defaultValue);
    }

    public static ConfigPropertyDouble double_(double min, double max, double defaultValue) {
        return new ConfigPropertyDouble(min, max, defaultValue);
    }

    public static ConfigPropertyFloat float_(double defaultValue) {
        return new ConfigPropertyFloat(0.0, 1.0, defaultValue);
    }

    public static ConfigPropertyFloat float_(double min, double max, double defaultValue) {
        return new ConfigPropertyFloat(min, max, defaultValue);
    }

    public static ConfigPropertyInt int_(int max, int defaultValue) {
        return new ConfigPropertyInt(0, max, defaultValue);
    }

    public static ConfigPropertyInt int_(int min, int max, int defaultValue) {
        return new ConfigPropertyInt(min, max, defaultValue);
    }

    public static ConfigPropertyIntList intList(Supplier<Integer[]> defaults) {
        return new ConfigPropertyIntList(defaults);
    }

    public static ConfigPropertyBoolean boolean_(boolean defaultValue) {
        return new ConfigPropertyBoolean(defaultValue);
    }

    public static abstract class ConfigPropertyBase {
        public String lang = null;
        public Class<? extends GuiConfigEntries.IConfigEntry> guiClass = null;

        public abstract boolean hasChanged();

        public abstract void attach(Configuration target, String langPrefix, String categoryName, String propertyName);

        public abstract List<Property> guiProperties();

        public void read() {}
    }

    public static abstract class ConfigPropertyDelegate<T> extends ConfigPropertyBase {
        public T cached = null;
        public Property property = null;

        @Override
        public List<Property> guiProperties() {
            List<Property> list = new ArrayList<Property>();
            list.add(property);
            return list;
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
            Property property = target.get(category, name, defaultValue, null);
            property.setMinValue(min);
            property.setMaxValue(max);
            return property;
        }

        @Override
        public Double read(Property property) {
            return property.getDouble();
        }

        @Override
        public void write(Property property, Double value) {
            property.set(value);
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
            Property property = target.get(category, name, defaultValue, null);
            property.setMinValue(min);
            property.setMaxValue(max);
            return property;
        }

        @Override
        public Float read(Property property) {
            return (float) property.getDouble();
        }

        @Override
        public void write(Property property, Float value) {
            property.set(value.doubleValue());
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
            Property property = target.get(category, name, defaultValue, null);
            property.setMinValue(min);
            property.setMaxValue(max);
            return property;
        }

        @Override
        public Integer read(Property property) {
            return property.getInt();
        }

        @Override
        public void write(Property property, Integer value) {
            property.set(value);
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
}
