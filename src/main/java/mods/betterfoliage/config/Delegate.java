package mods.betterfoliage.config;

import mods.betterfoliage.util.Gui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

public final class Delegate {

    public static final int MAX_LINE_LEN = 30;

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
        public abstract ConfigScreen.Row createGuiNode(List<String> path);
    }

    public static abstract class DelegatingConfigValue<T> extends DelegatingConfigNode {
        public ForgeConfigSpec.ConfigValue<T> forgeValue;
        protected T value;

        public abstract void createForgeNode(ForgeConfigSpec.Builder builder, String name);

        public T getBoxed() {
            if (value == null) {
                value = forgeValue.get();
            }
            return value;
        }

        public void invalidate() {
            value = null;
        }

        protected void save(T newValue) {
            forgeValue.set(newValue);
            invalidate();
        }
    }

    public static class BooleanValue extends DelegatingConfigValue<Boolean> {
        private final boolean defaultValue;
        private final LangKey langKey;
        private final Function<Boolean, Boolean> valueOverride;

        BooleanValue(boolean defaultValue, LangKey langKey, Function<Boolean, Boolean> valueOverride) {
            this.defaultValue = defaultValue;
            this.langKey = langKey != null ? langKey : DOT;
            this.valueOverride = valueOverride;
        }

        @Override
        public void createForgeNode(ForgeConfigSpec.Builder builder, String name) {
            forgeValue = builder.define(name, defaultValue);
        }

        public boolean get() {
            return getBoxed();
        }

        @Override
        public ConfigScreen.Row createGuiNode(List<String> path) {
            String key = langKey.apply(path);
            return new ConfigScreen.BooleanRow(
                    translate(key), optionalTooltip(key), forgeValue.get(), defaultValue,
                    it -> save(valueOverride.apply(it))
            );
        }
    }

    public static class IntValue extends DelegatingConfigValue<Integer> {
        private final int defaultValue;
        private final int min;
        private final int max;
        private final LangKey langKey;
        private final Function<Integer, Integer> valueOverride;

        IntValue(int defaultValue, int min, int max, LangKey langKey, Function<Integer, Integer> valueOverride) {
            this.defaultValue = defaultValue;
            this.min = min;
            this.max = max;
            this.langKey = langKey != null ? langKey : DOT;
            this.valueOverride = valueOverride;
        }

        @Override
        public void createForgeNode(ForgeConfigSpec.Builder builder, String name) {
            forgeValue = builder.defineInRange(name, defaultValue, min, max);
        }

        public int get() {
            return getBoxed();
        }

        @Override
        public ConfigScreen.Row createGuiNode(List<String> path) {
            String key = langKey.apply(path);
            return new ConfigScreen.IntRow(
                    translate(key), optionalTooltip(key), forgeValue.get(), defaultValue, min, max,
                    it -> save(valueOverride.apply(it))
            );
        }
    }

    public static class DoubleValue extends DelegatingConfigValue<Double> {
        private final double defaultValue;
        private final double min;
        private final double max;
        private final LangKey langKey;
        private final Function<Double, Double> valueOverride;

        DoubleValue(double defaultValue, double min, double max, LangKey langKey, Function<Double, Double> valueOverride) {
            this.defaultValue = defaultValue;
            this.min = min;
            this.max = max;
            this.langKey = langKey != null ? langKey : DOT;
            this.valueOverride = valueOverride;
        }

        @Override
        public void createForgeNode(ForgeConfigSpec.Builder builder, String name) {
            forgeValue = builder.defineInRange(name, defaultValue, min, max);
        }

        public double get() {
            return getBoxed();
        }

        @Override
        public ConfigScreen.Row createGuiNode(List<String> path) {
            String key = langKey.apply(path);
            return new ConfigScreen.DoubleRow(
                    translate(key), optionalTooltip(key), forgeValue.get(), defaultValue, min, max,
                    it -> save(valueOverride.apply(it))
            );
        }
    }

    public static class DelegatingConfigGroup extends DelegatingConfigNode {
        public final Map<String, DelegatingConfigNode> children = new LinkedHashMap<>();

        public void createForgeNode(ForgeConfigSpec.Builder builder) {
            for (Map.Entry<String, DelegatingConfigNode> entry : children.entrySet()) {
                String name = entry.getKey();
                DelegatingConfigNode node = entry.getValue();
                if (node instanceof DelegatingConfigGroup) {
                    builder.push(name);
                    ((DelegatingConfigGroup) node).createForgeNode(builder);
                    builder.pop();
                } else if (node instanceof DelegatingConfigValue) {
                    ((DelegatingConfigValue<?>) node).createForgeNode(builder, name);
                }
            }
        }

        @Override
        public ConfigScreen.CategoryRow createGuiNode(List<String> path) {
            String pathKey = String.join(".", path);
            List<ConfigScreen.Row> rows = new ArrayList<>();
            for (Map.Entry<String, DelegatingConfigNode> entry : children.entrySet()) {
                List<String> childPath = new ArrayList<>(path);
                childPath.add(entry.getKey());
                rows.add(entry.getValue().createGuiNode(childPath));
            }
            return new ConfigScreen.CategoryRow(translate(pathKey), Optional.of(translateTooltip(pathKey)), rows);
        }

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

    public static ForgeConfigSpec forgeSpecRoot(DelegatingConfigGroup group) {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        group.createForgeNode(builder);
        return builder.build();
    }

    public static Screen configGuiRoot(
            DelegatingConfigGroup group,
            Screen parent,
            List<String> prefix,
            ResourceLocation background,
            Runnable saveAction
    ) {
        return new ConfigScreen(
                parent,
                Gui.asText(I18n.get(String.join(".", concatSingle(prefix, "title")))),
                background,
                group.createGuiNode(prefix).getRows(),
                saveAction
        );
    }

    private static List<String> concatSingle(List<String> prefix, String extra) {
        List<String> result = new ArrayList<>(prefix);
        result.add(extra);
        return result;
    }

    private static Optional<ITextComponent[]> optionalTooltip(String key) {
        return I18n.exists(key + ".tooltip") ? Optional.of(translateTooltip(key)) : Optional.empty();
    }

    public static ITextComponent translate(String key) {
        return Gui.asText(I18n.get(key));
    }

    public static ITextComponent[] translateTooltip(String key, int lineLength) {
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
        ITextComponent[] result = new ITextComponent[tooltips.size()];
        for (int i = 0; i < tooltips.size(); i++) {
            result[i] = Gui.asText(tooltips.get(i).trim());
        }
        return result;
    }

    public static ITextComponent[] translateTooltip(String key) {
        return translateTooltip(key, MAX_LINE_LEN);
    }
}
