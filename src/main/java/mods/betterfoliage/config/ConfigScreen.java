package mods.betterfoliage.config;

import com.google.common.collect.ImmutableList;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SimpleSound;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.IGuiEventListener;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.gui.widget.list.AbstractOptionList;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.IReorderingProcessor;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.text.IFormattableTextComponent;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.TranslationTextComponent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class ConfigScreen extends Screen {

    private static final int ROW_HEIGHT = 24;
    private static final int INDENT = 14;
    private static final int ERROR_COLOR = 0xFF5555;

    private final Screen parent;
    private final ResourceLocation background;
    private final Runnable saveAction;
    private final List<Row> rootRows;

    private EntryList list;
    private Button quitButton;
    private Button saveButton;
    private List<IReorderingProcessor> pendingTooltip;

    public ConfigScreen(Screen parent, ITextComponent title, ResourceLocation background, List<Row> rootRows, Runnable saveAction) {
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
        list = new EntryList(minecraft, width, height, 30, height - 32);
        children.add(list);

        int buttonWidth = Math.min(200, (width - 50 - 12) / 3);
        quitButton = addButton(new Button(width / 2 - buttonWidth - 3, height - 26, buttonWidth, 20,
                new TranslationTextComponent("gui.cancel"), button -> quit()));
        saveButton = addButton(new Button(width / 2 + 3, height - 26, buttonWidth, 20,
                new TranslationTextComponent("betterfoliage.gui.save_and_done"), button -> saveAndQuit()));
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        pendingTooltip = null;
        // Text is drawn slightly in front of the screen plane, so the borders painted afterwards cannot hide it
        double scale = minecraft.getWindow().getGuiScale();
        RenderSystem.enableScissor(
                0,
                (int) ((height - list.getBottom()) * scale),
                (int) (width * scale),
                (int) ((list.getBottom() - list.getTop()) * scale));
        list.render(matrixStack, mouseX, mouseY, partialTicks);
        RenderSystem.disableScissor();

        renderTiled(matrixStack, background, 0, 0, width, list.getTop(), 64, 0.0f);
        renderTiled(matrixStack, background, 0, list.getBottom(), width, height, 64, 0.0f);
        fillGradient(matrixStack, 0, list.getTop(), width, list.getTop() + 4, 0xFF000000, 0x00000000);
        fillGradient(matrixStack, 0, list.getBottom() - 4, width, list.getBottom(), 0x00000000, 0xFF000000);

        drawCenteredString(matrixStack, font, title, width / 2, 12, -1);

        List<ITextComponent> errors = errors();
        if (!errors.isEmpty()) {
            fill(matrixStack, 10, 10, 13, 18, 0xFF000000 | ERROR_COLOR);
            fill(matrixStack, 10, 19, 13, 21, 0xFF000000 | ERROR_COLOR);
            String text = errors.size() == 1 ? errors.get(0).getString() : I18n.get("betterfoliage.gui.multi_error");
            drawString(matrixStack, font, TextFormatting.RED + text, 18, 12, -1);
        }

        boolean edited = isEdited();
        quitButton.setMessage(edited
                ? new TranslationTextComponent("betterfoliage.gui.cancel_discard")
                : new TranslationTextComponent("gui.cancel"));
        saveButton.active = edited && errors.isEmpty();
        saveButton.setMessage(errors.isEmpty()
                ? new TranslationTextComponent("betterfoliage.gui.save_and_done")
                : new TranslationTextComponent("betterfoliage.gui.error_cannot_save"));

        super.render(matrixStack, mouseX, mouseY, partialTicks);

        if (pendingTooltip != null) {
            renderTooltip(matrixStack, pendingTooltip, mouseX, mouseY);
        }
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
                new TranslationTextComponent("betterfoliage.gui.quit_config"),
                new TranslationTextComponent("betterfoliage.gui.quit_config_sure"),
                new TranslationTextComponent("betterfoliage.gui.quit_discard"),
                new TranslationTextComponent("gui.cancel")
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

    private List<ITextComponent> errors() {
        List<ITextComponent> result = new ArrayList<>();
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

    private void queueTooltip(ITextComponent[] lines) {
        List<IReorderingProcessor> result = new ArrayList<>(lines.length);
        for (ITextComponent line : lines) {
            result.add(line.getVisualOrderText());
        }
        pendingTooltip = result;
    }

    private static void renderTiled(MatrixStack matrixStack, ResourceLocation texture, int x0, int y0, int x1, int y1, int shade, float vOffset) {
        Minecraft.getInstance().getTextureManager().bind(texture);
        RenderSystem.color4f(1.0f, 1.0f, 1.0f, 1.0f);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuilder();
        Matrix4f pose = matrixStack.last().pose();
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
        buffer.vertex(pose, x0, y1, 0.0f).uv(x0 / 32.0f, (y1 + vOffset) / 32.0f).color(shade, shade, shade, 255).endVertex();
        buffer.vertex(pose, x1, y1, 0.0f).uv(x1 / 32.0f, (y1 + vOffset) / 32.0f).color(shade, shade, shade, 255).endVertex();
        buffer.vertex(pose, x1, y0, 0.0f).uv(x1 / 32.0f, (y0 + vOffset) / 32.0f).color(shade, shade, shade, 255).endVertex();
        buffer.vertex(pose, x0, y0, 0.0f).uv(x0 / 32.0f, (y0 + vOffset) / 32.0f).color(shade, shade, shade, 255).endVertex();
        tessellator.end();
    }

    private static FontRenderer font() {
        return Minecraft.getInstance().font;
    }

    private static Button resetButton(Button.IPressable onPress) {
        ITextComponent text = new TranslationTextComponent("betterfoliage.gui.reset_value");
        return new Button(0, 0, font().width(text) + 6, 20, text, onPress);
    }

    private class EntryList extends AbstractOptionList<Row> {

        EntryList(Minecraft minecraft, int width, int height, int top, int bottom) {
            super(minecraft, width, height, top, bottom, ROW_HEIGHT);
            setRenderBackground(false);
            setRenderTopAndBottom(false);
            refresh();
        }

        void refresh() {
            double scroll = getScrollAmount();
            List<Row> visible = new ArrayList<>();
            for (Row row : rootRows) {
                row.collect(visible, false);
            }
            replaceEntries(visible);
            setScrollAmount(scroll);
        }

        @Override
        public int getRowWidth() {
            return width - 80;
        }

        @Override
        protected int getScrollbarPosition() {
            return x0 + width - 36;
        }

        @Override
        protected void renderBackground(MatrixStack matrixStack) {
            renderTiled(matrixStack, background, x0, y0, x1, y1, 32, (float) getScrollAmount());
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (button == 0 && isMouseOver(mouseX, mouseY)) {
                for (int i = 0; i < getItemCount(); i++) {
                    Row row = getEntry(i);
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
            return super.mouseClicked(mouseX, mouseY, button);
        }
    }

    public abstract static class Row extends AbstractOptionList.Entry<Row> {
        protected final ITextComponent label;
        protected final Optional<ITextComponent[]> tooltip;
        protected ConfigScreen screen;
        protected int depth;

        protected Row(ITextComponent label, Optional<ITextComponent[]> tooltip) {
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

        public Optional<ITextComponent> getError() {
            return Optional.empty();
        }

        public void save() {
        }

        public void tick() {
        }

        protected ITextComponent displayedLabel() {
            IFormattableTextComponent text = label.copy();
            boolean hasError = getError().isPresent();
            boolean edited = isEdited();
            if (hasError) text = text.withStyle(TextFormatting.RED);
            if (edited) text = text.withStyle(TextFormatting.ITALIC);
            if (!hasError && !edited) text = text.withStyle(TextFormatting.GRAY);
            return text;
        }

        protected int preferredTextColor() {
            return getError().isPresent() ? ERROR_COLOR : 0xFFFFFF;
        }

        @Override
        public final void render(MatrixStack matrixStack, int index, int top, int left, int width, int height,
                                 int mouseX, int mouseY, boolean hovered, float partialTicks) {
            int x = left + depth * INDENT;
            int entryWidth = width - depth * INDENT;
            renderRow(matrixStack, top, x, entryWidth, mouseX, mouseY, partialTicks);
            boolean mouseInside = mouseX >= x && mouseX <= x + entryWidth
                    && mouseY >= top && mouseY < top + ROW_HEIGHT
                    && screen.list.isMouseOver(mouseX, mouseY);
            if (mouseInside && tooltip.isPresent()) {
                screen.queueTooltip(tooltip.get());
            }
        }

        protected abstract void renderRow(MatrixStack matrixStack, int top, int x, int entryWidth,
                                          int mouseX, int mouseY, float partialTicks);

        @Override
        public List<? extends IGuiEventListener> children() {
            return Collections.emptyList();
        }
    }

    public static class CategoryRow extends Row {
        private final List<Row> rows;
        private boolean expanded = false;
        private int labelX;
        private int labelY;
        private int labelWidth;

        public CategoryRow(ITextComponent label, Optional<ITextComponent[]> tooltip, List<Row> rows) {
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
        public Optional<ITextComponent> getError() {
            for (Row row : rows) {
                Optional<ITextComponent> error = row.getError();
                if (error.isPresent()) return error;
            }
            return Optional.empty();
        }

        private boolean isOverLabel(double mouseX, double mouseY) {
            return mouseX >= labelX && mouseX < labelX + labelWidth && mouseY >= labelY && mouseY < labelY + ROW_HEIGHT;
        }

        @Override
        protected void renderRow(MatrixStack matrixStack, int top, int x, int entryWidth,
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
                    AbstractGui.fill(matrixStack, ax + i, ay + 2 + i, ax + 9 - i, ay + 3 + i, arrowColor);
                } else {
                    AbstractGui.fill(matrixStack, ax + 2 + i, ay + i, ax + 3 + i, ay + 9 - i, arrowColor);
                }
            }
            font().drawShadow(matrixStack, displayedLabel().getVisualOrderText(), x, top + 5,
                    hovered ? 0xFFE6FE16 : -1);
        }

        void toggle() {
            expanded = !expanded;
            Minecraft.getInstance().getSoundManager().play(SimpleSound.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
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

        public BooleanRow(ITextComponent label, Optional<ITextComponent[]> tooltip,
                          boolean value, boolean defaultValue, Consumer<Boolean> saveConsumer) {
            super(label, tooltip);
            this.original = value;
            this.value = value;
            this.defaultValue = defaultValue;
            this.saveConsumer = saveConsumer;
            this.toggleButton = new Button(0, 0, 150, 20, yesNo(value), button -> this.value = !this.value);
            this.resetButton = resetButton(button -> this.value = this.defaultValue);
        }

        private static ITextComponent yesNo(boolean value) {
            return value
                    ? new TranslationTextComponent("gui.yes").withStyle(TextFormatting.GREEN)
                    : new TranslationTextComponent("gui.no").withStyle(TextFormatting.RED);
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
        protected void renderRow(MatrixStack matrixStack, int top, int x, int entryWidth,
                                 int mouseX, int mouseY, float partialTicks) {
            resetButton.active = value != defaultValue;
            resetButton.y = top;
            toggleButton.y = top;
            toggleButton.setMessage(yesNo(value));
            font().drawShadow(matrixStack, displayedLabel().getVisualOrderText(), x, top + 5, preferredTextColor());
            resetButton.x = x + entryWidth - resetButton.getWidth();
            toggleButton.x = x + entryWidth - 150;
            toggleButton.setWidth(150 - resetButton.getWidth() - 2);
            resetButton.render(matrixStack, mouseX, mouseY, partialTicks);
            toggleButton.render(matrixStack, mouseX, mouseY, partialTicks);
        }

        @Override
        public List<? extends IGuiEventListener> children() {
            return ImmutableList.of(toggleButton, resetButton);
        }
    }

    public abstract static class NumberRow<T extends Number> extends Row {
        protected final T original;
        protected final T defaultValue;
        protected final T min;
        protected final T max;
        private final Consumer<T> saveConsumer;
        private final TextFieldWidget textField;
        private final Button resetButton;

        protected NumberRow(ITextComponent label, Optional<ITextComponent[]> tooltip,
                            T value, T defaultValue, T min, T max, Consumer<T> saveConsumer, String allowedChars) {
            super(label, tooltip);
            this.original = value;
            this.defaultValue = defaultValue;
            this.min = min;
            this.max = max;
            this.saveConsumer = saveConsumer;
            this.textField = new TextFieldWidget(font(), 0, 0, 148, 18, StringTextComponent.EMPTY);
            this.textField.setMaxLength(999999);
            this.textField.setFilter(text -> {
                for (int i = 0; i < text.length(); i++) {
                    if (allowedChars.indexOf(text.charAt(i)) < 0) return false;
                }
                return true;
            });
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
        public Optional<ITextComponent> getError() {
            Optional<T> parsed = parsedValue();
            if (!parsed.isPresent()) {
                return Optional.of(new TranslationTextComponent(invalidNumberKey()));
            }
            if (compare(parsed.get(), max) > 0) {
                return Optional.of(new TranslationTextComponent("betterfoliage.gui.error.too_large", max));
            }
            if (compare(parsed.get(), min) < 0) {
                return Optional.of(new TranslationTextComponent("betterfoliage.gui.error.too_small", min));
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
        public void tick() {
            textField.tick();
        }

        @Override
        protected void renderRow(MatrixStack matrixStack, int top, int x, int entryWidth,
                                 int mouseX, int mouseY, float partialTicks) {
            resetButton.active = !String.valueOf(defaultValue).equals(textField.getValue());
            resetButton.y = top;
            textField.y = top + 1;
            font().drawShadow(matrixStack, displayedLabel().getVisualOrderText(), x, top + 5, preferredTextColor());
            resetButton.x = x + entryWidth - resetButton.getWidth();
            textField.x = x + entryWidth - 148;
            textField.setWidth(148 - resetButton.getWidth() - 4);
            textField.setTextColor(getError().isPresent() ? ERROR_COLOR : 0xE0E0E0);
            if (screen.list.getFocused() != this || getFocused() != textField) {
                textField.setFocus(false);
            }
            resetButton.render(matrixStack, mouseX, mouseY, partialTicks);
            textField.render(matrixStack, mouseX, mouseY, partialTicks);
        }

        @Override
        public List<? extends IGuiEventListener> children() {
            return ImmutableList.of(textField, resetButton);
        }
    }

    public static class IntRow extends NumberRow<Integer> {
        public IntRow(ITextComponent label, Optional<ITextComponent[]> tooltip,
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
        public DoubleRow(ITextComponent label, Optional<ITextComponent[]> tooltip,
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
