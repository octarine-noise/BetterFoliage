package mods.betterfoliage.config;

import com.google.common.collect.ImmutableList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class ConfigScreen extends Screen {

    private static final int ROW_HEIGHT = 24;
    private static final int INDENT = 14;
    // Text colours need an alpha byte, without it the text is invisible
    private static final int ERROR_COLOR = 0xFFFF5555;

    private final Screen parent;
    private final Identifier background;
    private final Runnable saveAction;
    private final List<Row> rootRows;

    private EntryList list;
    private Button quitButton;
    private Button saveButton;
    private List<FormattedCharSequence> pendingTooltip;

    public ConfigScreen(Screen parent, Component title, Identifier background, List<Row> rootRows, Runnable saveAction) {
        super(title);
        this.parent = parent;
        this.background = background;
        this.rootRows = rootRows;
        this.saveAction = saveAction;
        for (Row row : rootRows) {
            row.attach(this, 0);
        }
    }

    @Override
    protected void init() {
        list = new EntryList(minecraft, width, 30, height - 32);
        addWidget(list);

        int buttonWidth = Math.min(200, (width - 50 - 12) / 3);
        quitButton = addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> quit())
                .bounds(width / 2 - buttonWidth - 3, height - 26, buttonWidth, 20)
                .build());
        saveButton = addRenderableWidget(Button.builder(Component.translatable("betterfoliage.gui.save_and_done"), button -> saveAndQuit())
                .bounds(width / 2 + 3, height - 26, buttonWidth, 20)
                .build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        pendingTooltip = null;
        list.extractRenderState(graphics, mouseX, mouseY, partialTicks);

        renderTiled(graphics, background, 0, 0, width, list.listTop(), 64, 0.0f);
        renderTiled(graphics, background, 0, list.listBottom(), width, height, 64, 0.0f);
        graphics.fillGradient(0, list.listTop(), width, list.listTop() + 4, 0xFF000000, 0x00000000);
        graphics.fillGradient(0, list.listBottom() - 4, width, list.listBottom(), 0x00000000, 0xFF000000);

        graphics.centeredText(font, title, width / 2, 12, -1);

        List<Component> errors = errors();
        if (!errors.isEmpty()) {
            graphics.fill(10, 10, 13, 18, 0xFF000000 | ERROR_COLOR);
            graphics.fill(10, 19, 13, 21, 0xFF000000 | ERROR_COLOR);
            String text = errors.size() == 1 ? errors.get(0).getString() : I18n.get("betterfoliage.gui.multi_error");
            graphics.text(font, ChatFormatting.RED + text, 18, 12, -1);
        }

        boolean edited = isEdited();
        quitButton.setMessage(edited
                ? Component.translatable("betterfoliage.gui.cancel_discard")
                : Component.translatable("gui.cancel"));
        saveButton.active = edited && errors.isEmpty();
        saveButton.setMessage(errors.isEmpty()
                ? Component.translatable("betterfoliage.gui.save_and_done")
                : Component.translatable("betterfoliage.gui.error_cannot_save"));

        super.extractRenderState(graphics, mouseX, mouseY, partialTicks);

        if (pendingTooltip != null) {
            graphics.setTooltipForNextFrame(font, pendingTooltip, mouseX, mouseY);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        // Drawn in extractRenderState(), around the list
    }

    @Override
    public void tick() {
        for (Row row : allRows()) {
            row.tick();
        }
    }

    @Override
    public void onClose() {
        quit();
    }

    private void quit() {
        if (!isEdited()) {
            minecraft.setScreen(parent);
            return;
        }
        minecraft.setScreen(new ConfirmScreen(
                discard -> minecraft.setScreen(discard ? parent : this),
                Component.translatable("betterfoliage.gui.quit_config"),
                Component.translatable("betterfoliage.gui.quit_config_sure"),
                Component.translatable("betterfoliage.gui.quit_discard"),
                Component.translatable("gui.cancel")
        ));
    }

    private void saveAndQuit() {
        for (Row row : allRows()) {
            row.save();
        }
        saveAction.run();
        minecraft.setScreen(parent);
    }

    private boolean isEdited() {
        for (Row row : rootRows) {
            if (row.isEdited()) return true;
        }
        return false;
    }

    private List<Component> errors() {
        List<Component> result = new ArrayList<>();
        for (Row row : allRows()) {
            if (!(row instanceof CategoryRow)) {
                row.getError().ifPresent(result::add);
            }
        }
        return result;
    }

    private List<Row> allRows() {
        List<Row> result = new ArrayList<>();
        for (Row row : rootRows) {
            row.collect(result, true);
        }
        return result;
    }

    private void queueTooltip(Component[] lines) {
        List<FormattedCharSequence> result = new ArrayList<>(lines.length);
        for (Component line : lines) {
            result.add(line.getVisualOrderText());
        }
        pendingTooltip = result;
    }

    private static void renderTiled(GuiGraphicsExtractor graphics, Identifier texture, int x0, int y0, int x1, int y1, int shade, float vOffset) {
        int tint = 0xFF000000 | (shade << 16) | (shade << 8) | shade;
        graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, texture, x0, y0, (float) x0, y0 + vOffset, x1 - x0, y1 - y0, 32, 32, tint);
    }

    private static Font font() {
        return Minecraft.getInstance().font;
    }

    private static Button resetButton(Button.OnPress onPress) {
        Component text = Component.translatable("betterfoliage.gui.reset_value");
        return Button.builder(text, onPress).bounds(0, 0, font().width(text) + 6, 20).build();
    }

    private class EntryList extends ContainerObjectSelectionList<Row> {

        EntryList(Minecraft minecraft, int width, int top, int bottom) {
            super(minecraft, width, bottom - top, top, ROW_HEIGHT);
            refresh();
        }

        void refresh() {
            double scroll = scrollAmount();
            List<Row> visible = new ArrayList<>();
            for (Row row : rootRows) {
                row.collect(visible, false);
            }
            replaceEntries(visible);
            setScrollAmount(scroll);
        }

        int listTop() {
            return getY();
        }

        int listBottom() {
            return getBottom();
        }

        @Override
        public int getRowWidth() {
            return width - 80;
        }

        @Override
        protected int scrollBarX() {
            return getX() + width - 36;
        }

        @Override
        protected void extractListBackground(GuiGraphicsExtractor graphics) {
            renderTiled(graphics, background, getX(), getY(), getRight(), getBottom(), 32, (float) scrollAmount());
        }

        @Override
        protected void extractListSeparators(GuiGraphicsExtractor graphics) {
        }

        @Override
        public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
            double mouseX = event.x();
            double mouseY = event.y();
            if (event.button() == 0 && isMouseOver(mouseX, mouseY)) {
                for (int i = 0; i < children().size(); i++) {
                    Row row = children().get(i);
                    if (!(row instanceof CategoryRow)) continue;
                    int top = getRowTop(i);
                    int labelLeft = getRowLeft() + row.depth * INDENT - 19;
                    if (mouseX >= labelLeft && mouseX < getRowLeft() + getRowWidth()
                            && mouseY >= top && mouseY < top + ROW_HEIGHT) {
                        ((CategoryRow) row).toggle();
                        setFocused(row);
                        return true;
                    }
                }
            }
            return super.mouseClicked(event, doubleClick);
        }
    }

    public abstract static class Row extends ContainerObjectSelectionList.Entry<Row> {
        protected final Component label;
        protected final Optional<Component[]> tooltip;
        protected ConfigScreen screen;
        protected int depth;

        protected Row(Component label, Optional<Component[]> tooltip) {
            this.label = label;
            this.tooltip = tooltip;
        }

        void attach(ConfigScreen screen, int depth) {
            this.screen = screen;
            this.depth = depth;
        }

        void collect(List<Row> out, boolean includeHidden) {
            out.add(this);
        }

        public abstract boolean isEdited();

        public Optional<Component> getError() {
            return Optional.empty();
        }

        public void save() {
        }

        public void tick() {
        }

        protected Component displayedLabel() {
            MutableComponent text = label.copy();
            boolean hasError = getError().isPresent();
            boolean edited = isEdited();
            if (hasError) text = text.withStyle(ChatFormatting.RED);
            if (edited) text = text.withStyle(ChatFormatting.ITALIC);
            if (!hasError && !edited) text = text.withStyle(ChatFormatting.GRAY);
            return text;
        }

        protected int preferredTextColor() {
            return getError().isPresent() ? ERROR_COLOR : 0xFFFFFFFF;
        }

        @Override
        public final void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float partialTicks) {
            int top = getY();
            int left = getX();
            int width = getWidth();
            int x = left + depth * INDENT;
            int entryWidth = width - depth * INDENT;
            renderRow(graphics, top, x, entryWidth, mouseX, mouseY, partialTicks);
            boolean mouseInside = mouseX >= x && mouseX <= x + entryWidth
                    && mouseY >= top && mouseY < top + ROW_HEIGHT
                    && screen.list.isMouseOver(mouseX, mouseY);
            if (mouseInside && tooltip.isPresent()) {
                screen.queueTooltip(tooltip.get());
            }
        }

        protected abstract void renderRow(GuiGraphicsExtractor graphics, int top, int x, int entryWidth,
                                          int mouseX, int mouseY, float partialTicks);

        @Override
        public List<? extends GuiEventListener> children() {
            return Collections.emptyList();
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return Collections.emptyList();
        }
    }

    public static class CategoryRow extends Row {
        private final List<Row> rows;
        private boolean expanded = false;
        private int labelX;
        private int labelY;
        private int labelWidth;

        public CategoryRow(Component label, Optional<Component[]> tooltip, List<Row> rows) {
            super(label, tooltip);
            this.rows = rows;
        }

        public List<Row> getRows() {
            return rows;
        }

        @Override
        void attach(ConfigScreen screen, int depth) {
            super.attach(screen, depth);
            for (Row row : rows) {
                row.attach(screen, depth + 1);
            }
        }

        @Override
        void collect(List<Row> out, boolean includeHidden) {
            out.add(this);
            if (expanded || includeHidden) {
                for (Row row : rows) {
                    row.collect(out, includeHidden);
                }
            }
        }

        @Override
        public boolean isEdited() {
            for (Row row : rows) {
                if (row.isEdited()) return true;
            }
            return false;
        }

        @Override
        public Optional<Component> getError() {
            for (Row row : rows) {
                Optional<Component> error = row.getError();
                if (error.isPresent()) return error;
            }
            return Optional.empty();
        }

        private boolean isOverLabel(double mouseX, double mouseY) {
            return mouseX >= labelX && mouseX < labelX + labelWidth && mouseY >= labelY && mouseY < labelY + ROW_HEIGHT;
        }

        @Override
        protected void renderRow(GuiGraphicsExtractor graphics, int top, int x, int entryWidth,
                                 int mouseX, int mouseY, float partialTicks) {
            labelX = x - 19;
            labelY = top;
            labelWidth = entryWidth + 19;
            boolean hovered = isOverLabel(mouseX, mouseY);
            int arrowColor = hovered ? 0xFFE6FE16 : 0xFFE0E0E0;
            int ax = x - 15;
            int ay = top + 4;
            for (int i = 0; i < 5; i++) {
                if (expanded) {
                    graphics.fill(ax + i, ay + 2 + i, ax + 9 - i, ay + 3 + i, arrowColor);
                } else {
                    graphics.fill(ax + 2 + i, ay + i, ax + 3 + i, ay + 9 - i, arrowColor);
                }
            }
            graphics.text(font(), displayedLabel().getVisualOrderText(), x, top + 5,
                    hovered ? 0xFFE6FE16 : -1);
        }

        void toggle() {
            expanded = !expanded;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
            screen.list.refresh();
        }
    }

    public static class BooleanRow extends Row {
        private final boolean original;
        private final boolean defaultValue;
        private final Consumer<Boolean> saveConsumer;
        private boolean value;
        private final Button toggleButton;
        private final Button resetButton;

        public BooleanRow(Component label, Optional<Component[]> tooltip,
                          boolean value, boolean defaultValue, Consumer<Boolean> saveConsumer) {
            super(label, tooltip);
            this.original = value;
            this.value = value;
            this.defaultValue = defaultValue;
            this.saveConsumer = saveConsumer;
            this.toggleButton = Button.builder(yesNo(value), button -> this.value = !this.value).bounds(0, 0, 150, 20).build();
            this.resetButton = resetButton(button -> this.value = this.defaultValue);
        }

        private static Component yesNo(boolean value) {
            return value
                    ? Component.translatable("gui.yes").withStyle(ChatFormatting.GREEN)
                    : Component.translatable("gui.no").withStyle(ChatFormatting.RED);
        }

        @Override
        public boolean isEdited() {
            return value != original;
        }

        @Override
        public void save() {
            saveConsumer.accept(value);
        }

        @Override
        protected void renderRow(GuiGraphicsExtractor graphics, int top, int x, int entryWidth,
                                 int mouseX, int mouseY, float partialTicks) {
            resetButton.active = value != defaultValue;
            resetButton.setY(top);
            toggleButton.setY(top);
            toggleButton.setMessage(yesNo(value));
            graphics.text(font(), displayedLabel().getVisualOrderText(), x, top + 5, preferredTextColor());
            resetButton.setX(x + entryWidth - resetButton.getWidth());
            toggleButton.setX(x + entryWidth - 150);
            toggleButton.setWidth(150 - resetButton.getWidth() - 2);
            resetButton.extractRenderState(graphics, mouseX, mouseY, partialTicks);
            toggleButton.extractRenderState(graphics, mouseX, mouseY, partialTicks);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return ImmutableList.of(toggleButton, resetButton);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return ImmutableList.of(toggleButton, resetButton);
        }
    }

    public abstract static class NumberRow<T extends Number> extends Row {
        protected final T original;
        protected final T defaultValue;
        protected final T min;
        protected final T max;
        private final Consumer<T> saveConsumer;
        private final EditBox textField;
        private final Button resetButton;

        protected NumberRow(Component label, Optional<Component[]> tooltip,
                            T value, T defaultValue, T min, T max, Consumer<T> saveConsumer, String allowedChars) {
            super(label, tooltip);
            this.original = value;
            this.defaultValue = defaultValue;
            this.min = min;
            this.max = max;
            this.saveConsumer = saveConsumer;
            this.textField = new EditBox(font(), 0, 0, 148, 18, Component.empty()) {
                @Override
                public boolean charTyped(net.minecraft.client.input.CharacterEvent event) {
                    return allowedChars.indexOf(event.codepoint()) >= 0 && super.charTyped(event);
                }
            };
            this.textField.setMaxLength(999999);
            this.textField.setValue(String.valueOf(value));
            this.resetButton = resetButton(button -> textField.setValue(String.valueOf(this.defaultValue)));
        }

        protected abstract T parse(String text) throws NumberFormatException;

        protected abstract String invalidNumberKey();

        protected abstract int compare(T a, T b);

        private Optional<T> parsedValue() {
            try {
                return Optional.of(parse(textField.getValue()));
            } catch (NumberFormatException e) {
                return Optional.empty();
            }
        }

        @Override
        public Optional<Component> getError() {
            Optional<T> parsed = parsedValue();
            if (!parsed.isPresent()) {
                return Optional.of(Component.translatable(invalidNumberKey()));
            }
            if (compare(parsed.get(), max) > 0) {
                return Optional.of(Component.translatable("betterfoliage.gui.error.too_large", max));
            }
            if (compare(parsed.get(), min) < 0) {
                return Optional.of(Component.translatable("betterfoliage.gui.error.too_small", min));
            }
            return Optional.empty();
        }

        @Override
        public boolean isEdited() {
            return !String.valueOf(original).equals(textField.getValue());
        }

        @Override
        public void save() {
            if (!getError().isPresent()) {
                parsedValue().ifPresent(saveConsumer);
            }
        }

        @Override
        protected void renderRow(GuiGraphicsExtractor graphics, int top, int x, int entryWidth,
                                 int mouseX, int mouseY, float partialTicks) {
            resetButton.active = !String.valueOf(defaultValue).equals(textField.getValue());
            resetButton.setY(top);
            textField.setY(top + 1);
            graphics.text(font(), displayedLabel().getVisualOrderText(), x, top + 5, preferredTextColor());
            resetButton.setX(x + entryWidth - resetButton.getWidth());
            textField.setX(x + entryWidth - 148);
            textField.setWidth(148 - resetButton.getWidth() - 4);
            textField.setTextColor(getError().isPresent() ? ERROR_COLOR : 0xFFE0E0E0);
            if (screen.list.getFocused() != this || getFocused() != textField) {
                textField.setFocused(false);
            }
            resetButton.extractRenderState(graphics, mouseX, mouseY, partialTicks);
            textField.extractRenderState(graphics, mouseX, mouseY, partialTicks);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return ImmutableList.of(textField, resetButton);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return ImmutableList.of(textField, resetButton);
        }
    }

    public static class IntRow extends NumberRow<Integer> {
        public IntRow(Component label, Optional<Component[]> tooltip,
                      int value, int defaultValue, int min, int max, Consumer<Integer> saveConsumer) {
            super(label, tooltip, value, defaultValue, min, max, saveConsumer, "-0123456789");
        }

        @Override
        protected Integer parse(String text) {
            return Integer.parseInt(text);
        }

        @Override
        protected String invalidNumberKey() {
            return "betterfoliage.gui.error.not_valid_number_int";
        }

        @Override
        protected int compare(Integer a, Integer b) {
            return Integer.compare(a, b);
        }
    }

    public static class DoubleRow extends NumberRow<Double> {
        public DoubleRow(Component label, Optional<Component[]> tooltip,
                         double value, double defaultValue, double min, double max, Consumer<Double> saveConsumer) {
            super(label, tooltip, value, defaultValue, min, max, saveConsumer, "-0123456789.");
        }

        @Override
        protected Double parse(String text) {
            return Double.parseDouble(text);
        }

        @Override
        protected String invalidNumberKey() {
            return "betterfoliage.gui.error.not_valid_number_double";
        }

        @Override
        protected int compare(Double a, Double b) {
            return Double.compare(a, b);
        }
    }
}
