package mods.betterfoliage.config;

import mods.betterfoliage.util.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

public final class Delegate {

    public static final int MAX_LINE_LEN = 30;

    private static final Logger LOGGER = LogManager.getLogger(Delegate.class);

    private Delegate() {
    }

    public interface LangKey {
        String apply(List<String> path);
    }

    public static final LangKey DOT = path -> String.join(".", path);

    public static final LangKey RECURRING = path -> path.get(0) + "." + path.get(path.size() - 1);

    public static LangKey fakeCategory(String name) {
        return names -> {
            List<String> parts = new ArrayList<>();
            parts.add(names.get(0));
            parts.add(name);
            for (int i = 1; i < names.size(); i++) {
                parts.add(names.get(i));
            }
            return String.join(".", parts);
        };
    }

    public static abstract class DelegatingConfigNode {
    }

    public static abstract class DelegatingConfigValue<T> extends DelegatingConfigNode {
        public final T defaultValue;
        public final LangKey langKey;
        private final Function<T, T> valueOverride;
        protected volatile T value;

        protected DelegatingConfigValue(T defaultValue, LangKey langKey, Function<T, T> valueOverride) {
            this.defaultValue = defaultValue;
            this.langKey = langKey != null ? langKey : DOT;
            this.valueOverride = valueOverride;
            this.value = defaultValue;
        }

        public T getBoxed() {
            return value;
        }

        public void set(T newValue) {
            value = valueOverride.apply(newValue);
        }

        /** @return the parsed value, or null if the text is not a valid value */
        protected abstract T parse(String text);

        protected String format(T value) {
            return String.valueOf(value);
        }

        protected String rangeComment() {
            return null;
        }
    }

    public static class BooleanValue extends DelegatingConfigValue<Boolean> {
        BooleanValue(boolean defaultValue, LangKey langKey, Function<Boolean, Boolean> valueOverride) {
            super(defaultValue, langKey, valueOverride);
        }

        public boolean get() {
            return getBoxed();
        }

        @Override
        protected Boolean parse(String text) {
            if ("true".equals(text)) return true;
            if ("false".equals(text)) return false;
            return null;
        }
    }

    public static class IntValue extends DelegatingConfigValue<Integer> {
        public final int min;
        public final int max;

        IntValue(int defaultValue, int min, int max, LangKey langKey, Function<Integer, Integer> valueOverride) {
            super(defaultValue, langKey, valueOverride);
            this.min = min;
            this.max = max;
        }

        public int get() {
            return getBoxed();
        }

        @Override
        protected Integer parse(String text) {
            try {
                int parsed = Integer.parseInt(text);
                return parsed < min || parsed > max ? null : parsed;
            } catch (NumberFormatException e) {
                return null;
            }
        }

        @Override
        protected String rangeComment() {
            return "Range: " + min + " ~ " + max;
        }
    }

    public static class DoubleValue extends DelegatingConfigValue<Double> {
        public final double min;
        public final double max;

        DoubleValue(double defaultValue, double min, double max, LangKey langKey, Function<Double, Double> valueOverride) {
            super(defaultValue, langKey, valueOverride);
            this.min = min;
            this.max = max;
        }

        public double get() {
            return getBoxed();
        }

        @Override
        protected Double parse(String text) {
            try {
                double parsed = Double.parseDouble(text);
                return parsed < min || parsed > max || Double.isNaN(parsed) ? null : parsed;
            } catch (NumberFormatException e) {
                return null;
            }
        }

        @Override
        protected String rangeComment() {
            return "Range: " + min + " ~ " + max;
        }
    }

    public static class DelegatingConfigGroup extends DelegatingConfigNode {
        public final Map<String, DelegatingConfigNode> children = new LinkedHashMap<>();

        protected BooleanValue defineBoolean(String name, boolean defaultValue, LangKey langKey) {
            BooleanValue value = new BooleanValue(defaultValue, langKey, Function.identity());
            children.put(name, value);
            return value;
        }

        protected IntValue defineInt(String name, int defaultValue, int min, int max, LangKey langKey) {
            IntValue value = new IntValue(defaultValue, min, max, langKey, Function.identity());
            children.put(name, value);
            return value;
        }

        protected DoubleValue defineDouble(String name, double defaultValue, double min, double max, LangKey langKey) {
            DoubleValue value = new DoubleValue(defaultValue, min, max, langKey, Function.identity());
            children.put(name, value);
            return value;
        }

        protected <G extends DelegatingConfigGroup> G defineGroup(String name, G child) {
            children.put(name, child);
            return child;
        }
    }

    /**
     * Loads the config from a TOML file in the layout written by {@link #saveConfig}. Missing or invalid values are
     * reset to their defaults, and the file is rewritten if anything had to be corrected.
     */
    public static void loadConfig(DelegatingConfigGroup root, Path file) {
        Map<String, String> entries = new HashMap<>();
        if (Files.exists(file)) {
            try {
                String table = "";
                for (String rawLine : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    String line = rawLine.trim();
                    if (line.isEmpty() || line.startsWith("#")) continue;
                    if (line.startsWith("[") && line.endsWith("]")) {
                        table = line.substring(1, line.length() - 1).trim() + ".";
                        continue;
                    }
                    int separator = line.indexOf('=');
                    if (separator < 0) continue;
                    String key = line.substring(0, separator).trim();
                    String value = line.substring(separator + 1).trim();
                    entries.put(table + key, value);
                }
            } catch (IOException e) {
                LOGGER.warn("Could not read config file " + file, e);
            }
        }
        boolean corrected = loadGroup(root, "", entries);
        if (corrected) {
            saveConfig(root, file);
        }
    }

    private static boolean loadGroup(DelegatingConfigGroup group, String prefix, Map<String, String> entries) {
        boolean corrected = false;
        for (Map.Entry<String, DelegatingConfigNode> entry : group.children.entrySet()) {
            String key = prefix + entry.getKey();
            DelegatingConfigNode node = entry.getValue();
            if (node instanceof DelegatingConfigGroup) {
                corrected |= loadGroup((DelegatingConfigGroup) node, key + ".", entries);
            } else if (node instanceof DelegatingConfigValue) {
                corrected |= loadValue((DelegatingConfigValue<?>) node, entries.get(key));
            }
        }
        return corrected;
    }

    private static <T> boolean loadValue(DelegatingConfigValue<T> node, String text) {
        T parsed = text == null ? null : node.parse(text);
        node.value = parsed != null ? parsed : node.defaultValue;
        return parsed == null;
    }

    public static void saveConfig(DelegatingConfigGroup root, Path file) {
        try {
            Path parent = file.getParent();
            if (parent != null) Files.createDirectories(parent);
            try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                writeGroup(writer, root, "", 0);
            }
        } catch (IOException e) {
            LOGGER.warn("Could not write config file " + file, e);
        }
    }

    private static void writeGroup(BufferedWriter writer, DelegatingConfigGroup group, String path, int depth) throws IOException {
        StringBuilder indentBuilder = new StringBuilder();
        for (int i = 0; i < depth; i++) indentBuilder.append('\t');
        String indent = indentBuilder.toString();
        for (Map.Entry<String, DelegatingConfigNode> entry : group.children.entrySet()) {
            if (!(entry.getValue() instanceof DelegatingConfigValue)) continue;
            DelegatingConfigValue<?> value = (DelegatingConfigValue<?>) entry.getValue();
            writeValue(writer, indent, entry.getKey(), value);
        }
        for (Map.Entry<String, DelegatingConfigNode> entry : group.children.entrySet()) {
            if (!(entry.getValue() instanceof DelegatingConfigGroup)) continue;
            String childPath = path.isEmpty() ? entry.getKey() : path + "." + entry.getKey();
            writer.newLine();
            writer.write(indent + "[" + childPath + "]");
            writer.newLine();
            writeGroup(writer, (DelegatingConfigGroup) entry.getValue(), childPath, depth + 1);
        }
    }

    private static <T> void writeValue(BufferedWriter writer, String indent, String key, DelegatingConfigValue<T> value) throws IOException {
        String comment = value.rangeComment();
        if (comment != null) {
            writer.write(indent + "#" + comment);
            writer.newLine();
        }
        writer.write(indent + key + " = " + value.format(value.getBoxed()));
        writer.newLine();
    }

    /** Builds the built-in config screen. */
    public static Screen configGuiRoot(
            DelegatingConfigGroup group,
            Screen parent,
            List<String> prefix,
            Identifier background,
            Runnable saveAction
    ) {
        List<String> titlePath = new ArrayList<>(prefix);
        titlePath.add("title");
        return new ConfigScreen(
                parent,
                Gui.asText(I18n.get(String.join(".", titlePath))),
                background,
                createGroupRow(group, prefix).getRows(),
                saveAction
        );
    }

    private static ConfigScreen.Row createGuiNode(DelegatingConfigNode node, List<String> path) {
        if (node instanceof DelegatingConfigGroup) {
            return createGroupRow((DelegatingConfigGroup) node, path);
        }
        if (node instanceof BooleanValue) {
            BooleanValue value = (BooleanValue) node;
            String key = value.langKey.apply(path);
            return new ConfigScreen.BooleanRow(
                    translate(key), optionalTooltip(key), value.get(), value.defaultValue, value::set);
        }
        if (node instanceof IntValue) {
            IntValue value = (IntValue) node;
            String key = value.langKey.apply(path);
            return new ConfigScreen.IntRow(
                    translate(key), optionalTooltip(key), value.get(), value.defaultValue, value.min, value.max, value::set);
        }
        if (node instanceof DoubleValue) {
            DoubleValue value = (DoubleValue) node;
            String key = value.langKey.apply(path);
            return new ConfigScreen.DoubleRow(
                    translate(key), optionalTooltip(key), value.get(), value.defaultValue, value.min, value.max, value::set);
        }
        throw new IllegalArgumentException("Unknown config node " + node);
    }

    private static ConfigScreen.CategoryRow createGroupRow(DelegatingConfigGroup group, List<String> path) {
        String pathKey = String.join(".", path);
        List<ConfigScreen.Row> rows = new ArrayList<>();
        for (Map.Entry<String, DelegatingConfigNode> entry : group.children.entrySet()) {
            List<String> childPath = new ArrayList<>(path);
            childPath.add(entry.getKey());
            rows.add(createGuiNode(entry.getValue(), childPath));
        }
        return new ConfigScreen.CategoryRow(translate(pathKey), Optional.of(translateTooltip(pathKey)), rows);
    }

    public static Optional<Component[]> optionalTooltip(String key) {
        return Language.getInstance().has(key + ".tooltip") ? Optional.of(translateTooltip(key)) : Optional.empty();
    }

    public static Component translate(String key) {
        return Gui.asText(I18n.get(key));
    }

    public static Component[] translateTooltip(String key, int lineLength) {
        String tooltipText = I18n.get(key + ".tooltip");
        String[] words = tooltipText.split(" ", -1);
        List<String> tooltips = new ArrayList<>();
        tooltips.add("");
        for (String word : words) {
            if (tooltips.get(tooltips.size() - 1).length() + word.length() < lineLength) {
                int last = tooltips.size() - 1;
                tooltips.set(last, tooltips.get(last) + word + " ");
            } else {
                tooltips.add(word + " ");
            }
        }
        Component[] result = new Component[tooltips.size()];
        for (int i = 0; i < tooltips.size(); i++) {
            result[i] = Gui.asText(tooltips.get(i).trim());
        }
        return result;
    }

    public static Component[] translateTooltip(String key) {
        return translateTooltip(key, MAX_LINE_LEN);
    }
}
