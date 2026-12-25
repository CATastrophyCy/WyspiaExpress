package org.cat.express.wyspiaexpress.client.ui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.AlwaysSelectedEntryListWidget;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.ElementListWidget;
import net.minecraft.client.gui.widget.EntryListWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Text;
import org.cat.express.wyspiaexpress.config.ConfigSchema.LiveField;
import org.cat.express.wyspiaexpress.config.GameConfigs;
import org.cat.express.wyspiaexpress.packets.LiveSettingsC2SPacket;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Operator menu generated from the config fields marked with LiveSetting. */
public final class LiveSettingsScreen extends Screen {
    private static final String KEY = "gui.wyspiaexpress.live_settings.";
    private static final int HEADER = 24;
    private static final int FOOTER = 26;
    private static final int ROW = 20;
    private static final int INK = 0xFFE8EAF0;
    private static final int DIM = 0xFF969BAA;
    private static final int ACCENT = 0xFFE9B949;
    private static final int ERROR = 0xFFF08A80;
    private static final int GREEN = 0xFF3F8F5B;
    private static final int BACKGROUND = 0xF0141519;
    private static final int BAR = 0xFF1D1F27;
    private static final int PANEL = 0xFF22252E;
    private static final int SELECTED = 0xFF2A2D38;
    private static final int FIELD = 0xFF0E0F13;
    private static final int LINE = 0xFF30333D;
    private static final int SCROLLBAR = 0xFF5A5F70;

    private final Map<String, List<LiveField>> categories = new LinkedHashMap<>();
    /** Text of every edited value, kept while its row is hidden. */
    private final Map<String, String> edits = new HashMap<>();
    private JsonObject saved;
    private Text status = Text.empty();
    private boolean failed;
    private String category;
    private String query = "";
    private SettingList settings;
    private ButtonWidget undo;
    private ButtonWidget save;

    private LiveSettingsScreen(LiveSettingsC2SPacket.State state) {
        super(Text.translatable(KEY + "title"));
        for (LiveField field : GameConfigs.schema().liveFields()) {
            categories.computeIfAbsent(field.category(), key -> new ArrayList<>()).add(field);
        }
        category = categories.keySet().iterator().next();
        receive(state);
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(LiveSettingsC2SPacket.State.ID, (state, context) -> {
            var client = context.client();
            if (client.currentScreen instanceof LiveSettingsScreen screen) {
                screen.receive(state);
                screen.refresh();
            } else if (state.open()) client.setScreen(new LiveSettingsScreen(state));
        });
    }

    public static void requestOpen() { ClientPlayNetworking.send(new LiveSettingsC2SPacket("{}")); }

    private void receive(LiveSettingsC2SPacket.State state) {
        saved = JsonParser.parseString(state.values()).getAsJsonObject();
        failed = !state.error().isEmpty();
        if (failed) status = Text.literal(state.error());
        else {
            edits.clear();
            status = state.pending() ? Text.translatable(KEY + "pending")
                    : state.open() ? Text.empty() : Text.translatable(KEY + "saved");
        }
    }

    @Override
    protected void init() {
        int sidebar = Math.clamp(width / 4, 76, 112);
        int listHeight = height - HEADER - FOOTER;
        int searchWidth = Math.min(140, width / 2 - 10);
        var search = new TextFieldWidget(textRenderer, width - searchWidth - 6, 8, searchWidth - 8, 10, Text.translatable(KEY + "search"));
        search.setDrawsBackground(false);
        search.setPlaceholder(Text.translatable(KEY + "search").withColor(0x6C7080));
        search.setText(query);
        search.setChangedListener(text -> {
            query = text.strip().toLowerCase(Locale.ROOT);
            settings.rebuild();
        });
        addDrawableChild(search);
        addDrawableChild(new CategoryList(sidebar, listHeight));
        settings = addDrawableChild(new SettingList(sidebar, listHeight));
        undo = addDrawableChild(new FlatButton(width - 118, Text.translatable(KEY + "undo"), SELECTED, () -> {
            edits.clear();
            failed = false;
            status = Text.empty();
            refresh();
        }));
        save = addDrawableChild(new FlatButton(width - 62, Text.translatable(KEY + "save"), GREEN, this::save));
        settings.rebuild();
        updateButtons();
    }

    private void refresh() {
        settings.rebuild();
        updateButtons();
    }

    private void save() {
        var changes = new JsonObject();
        for (LiveField field : GameConfigs.schema().liveFields()) {
            if (isChanged(field)) changes.add(field.key(), parse(field, edits.get(field.key())));
        }
        ClientPlayNetworking.send(new LiveSettingsC2SPacket(changes.toString()));
    }

    private String text(LiveField field) {
        String edit = edits.get(field.key());
        return edit != null ? edit : savedText(field);
    }

    private String savedText(LiveField field) {
        var value = saved.getAsJsonPrimitive(field.key());
        if (field.toggle()) return value.getAsString();
        var number = value.getAsBigDecimal();
        if (field.percent()) number = number.movePointRight(2);
        return number.stripTrailingZeros().toPlainString() + (field.percent() ? "%" : "");
    }

    private boolean isChanged(LiveField field) {
        String edit = edits.get(field.key());
        if (edit == null) return false;
        var value = parse(field, edit);
        return value == null || !value.equals(parse(field, savedText(field)));
    }

    /** Returns null when the server would not accept the text as a value. */
    private static JsonPrimitive parse(LiveField field, String text) {
        try {
            JsonPrimitive value;
            if (field.toggle()) value = new JsonPrimitive(Boolean.parseBoolean(text));
            else {
                var number = new BigDecimal(text.replace(',', '.').replace("%", ""));
                value = new JsonPrimitive(field.percent() ? number.movePointLeft(2) : number);
            }
            GameConfigs.schema().decodeLive(field.key(), value);
            return value;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private void edit(LiveField field, String text) {
        edits.put(field.key(), text);
        failed = false;
        status = Text.empty();
        updateButtons();
    }

    private void updateButtons() {
        int changed = 0;
        boolean valid = true;
        for (LiveField field : GameConfigs.schema().liveFields()) {
            if (!isChanged(field)) continue;
            changed++;
            valid &= parse(field, edits.get(field.key())) != null;
        }
        undo.active = changed > 0;
        save.active = changed > 0 && valid;
        if (failed) return;
        if (!valid) status = Text.translatable(KEY + "invalid");
        else if (changed > 0) status = Text.translatable(KEY + "unsaved", changed);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, BACKGROUND);
        context.fill(0, 0, width, HEADER - 1, BAR);
        context.fill(0, HEADER - 1, width, HEADER, LINE);
        context.fill(0, height - FOOTER, width, height, BAR);
        context.fill(0, height - FOOTER, width, height - FOOTER + 1, LINE);
        int searchWidth = Math.min(140, width / 2 - 10);
        context.fill(width - searchWidth - 10, 5, width - 10, 19, FIELD);
        context.drawBorder(width - searchWidth - 10, 5, searchWidth, 14, LINE);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawTextWithShadow(textRenderer, title, 10, 8, INK);
        String description = failed ? "" : settings.description();
        boolean describe = !description.isEmpty();
        List<OrderedText> lines = wrap(textRenderer, describe ? Text.literal(description) : status, width - 136);
        int y = height - FOOTER / 2 - lines.size() * 5 + 1;
        for (OrderedText line : lines) {
            context.drawTextWithShadow(textRenderer, line, 10, y, failed ? ERROR : describe ? DIM : INK);
            y += 10;
        }
    }

    /** The footer fits two lines, so longer text is cut. */
    private static List<OrderedText> wrap(TextRenderer font, Text text, int width) {
        var lines = font.getTextHandler().wrapLines(text, width, net.minecraft.text.Style.EMPTY);
        if (lines.size() <= 2) return font.wrapLines(text, width);
        var second = StringVisitable.concat(font.trimToWidth(lines.get(1), width - font.getWidth("...")), StringVisitable.plain("..."));
        var language = net.minecraft.util.Language.getInstance();
        return List.of(language.reorder(lines.get(0)), language.reorder(second));
    }

    @Override public boolean shouldPause() { return false; }

    private static void drawText(DrawContext context, TextRenderer font, String text, int x, int y, int width, int color) {
        if (font.getWidth(text) > width) text = font.trimToWidth(text, width - font.getWidth("...")) + "...";
        context.drawTextWithShadow(font, text, x, y, color);
    }

    private static void drawScrollbar(DrawContext context, EntryListWidget<?> list, int x, double scroll, int maximum) {
        if (maximum <= 0) return;
        int height = list.getHeight();
        int thumb = Math.clamp((long) height * height / (height + maximum), 32, height - 8);
        int y = list.getY() + (int) (scroll * (height - thumb) / maximum);
        context.fill(x, list.getY(), x + 6, list.getBottom(), PANEL);
        context.fill(x + 1, y, x + 5, y + thumb, SCROLLBAR);
    }

    private final class CategoryList extends AlwaysSelectedEntryListWidget<CategoryList.Entry> {
        private CategoryList(int width, int height) {
            super(LiveSettingsScreen.this.client, width, height, HEADER, ROW);
            for (String name : categories.keySet()) {
                var entry = new Entry(name);
                addEntry(entry);
                if (name.equals(category)) super.setSelected(entry);
            }
        }

        @Override
        public void setSelected(Entry entry) {
            super.setSelected(entry);
            if (entry == null || entry.name.equals(category)) return;
            category = entry.name;
            settings.rebuild();
            settings.setScrollAmount(0);
        }

        @Override public int getRowWidth() { return width - 4; }
        @Override public int getRowLeft() { return getX(); }
        @Override protected int getScrollbarX() { return getRight() - 6; }
        @Override protected boolean isScrollbarVisible() { return false; }
        @Override protected void drawHeaderAndFooterSeparators(DrawContext context) {}
        @Override protected void drawSelectionHighlight(DrawContext context, int y, int entryWidth, int entryHeight, int borderColor, int fillColor) {}

        @Override
        protected void drawMenuListBackground(DrawContext context) {
            context.fill(getX(), getY(), getRight(), getBottom(), 0xFF191B22);
            context.fill(getRight() - 1, getY(), getRight(), getBottom(), LINE);
        }

        @Override
        protected void renderDecorations(DrawContext context, int mouseX, int mouseY) {
            drawScrollbar(context, this, getScrollbarX(), getScrollAmount(), getMaxScroll());
        }

        private final class Entry extends AlwaysSelectedEntryListWidget.Entry<Entry> {
            private final String name;
            private Entry(String name) { this.name = name; }

            @Override
            public void render(DrawContext context, int index, int y, int x, int entryWidth, int entryHeight,
                               int mouseX, int mouseY, boolean hovered, float delta) {
                boolean selected = query.isEmpty() && name.equals(category);
                int right = CategoryList.this.getRight() - 1;
                if (selected || hovered) context.fill(0, y - 2, right, y + ROW - 2, selected ? SELECTED : BAR);
                if (selected) context.fill(0, y - 2, 2, y + ROW - 2, ACCENT);
                String count = String.valueOf(categories.get(name).size());
                int countX = right - 8 - textRenderer.getWidth(count);
                drawText(context, textRenderer, name, 10, y + 4, countX - 14, selected ? INK : DIM);
                context.drawTextWithShadow(textRenderer, count, countX, y + 4, DIM);
            }

            @Override public Text getNarration() { return Text.translatable("narrator.select", name); }
        }
    }

    private final class SettingList extends ElementListWidget<SettingList.Row> {
        private SettingList(int sidebar, int height) {
            super(LiveSettingsScreen.this.client, LiveSettingsScreen.this.width - sidebar, height, HEADER, ROW);
            setX(sidebar);
        }

        private void rebuild() {
            double scroll = getScrollAmount();
            var groups = new LinkedHashMap<String, List<LiveField>>();
            for (LiveField field : GameConfigs.schema().liveFields()) {
                if (query.isEmpty() ? !field.category().equals(category) : !matches(field)) continue;
                String group = query.isEmpty() ? field.group() : field.category() + " > " + field.group();
                groups.computeIfAbsent(group, key -> new ArrayList<>()).add(field);
            }
            var rows = new ArrayList<Row>();
            groups.forEach((group, fields) -> {
                LiveField groupSwitch = fields.stream().filter(LiveField::groupSwitch).findFirst().orElse(null);
                rows.add(new Row(group, groupSwitch, true));
                if (groupSwitch != null && query.isEmpty() && !Boolean.parseBoolean(text(groupSwitch))) return;
                for (LiveField field : fields) if (field != groupSwitch) rows.add(new Row(field.name(), field, false));
            });
            setFocused(null);
            replaceEntries(rows);
            setScrollAmount(scroll);
        }

        private boolean matches(LiveField field) {
            String text = field.category() + " " + field.group() + " " + field.name() + " " + field.description();
            return text.toLowerCase(Locale.ROOT).contains(query);
        }

        /** Describes the hovered setting, or the focused one while there is no status to show. */
        private String description() {
            Row row = getHoveredEntry();
            if (row == null && status.getString().isEmpty()) row = getFocused();
            return row == null || row.field == null ? "" : row.field.description();
        }

        @Override public int getRowWidth() { return width - 20; }
        @Override public int getRowLeft() { return getX() + 7; }
        @Override protected int getScrollbarX() { return getRight() - 8; }
        @Override protected boolean isScrollbarVisible() { return false; }
        @Override protected void drawHeaderAndFooterSeparators(DrawContext context) {}
        @Override protected void drawMenuListBackground(DrawContext context) {}

        @Override
        protected void renderDecorations(DrawContext context, int mouseX, int mouseY) {
            drawScrollbar(context, this, getScrollbarX(), getScrollAmount(), getMaxScroll());
            if (children().isEmpty()) context.drawCenteredTextWithShadow(textRenderer, Text.translatable(KEY + "no_results"),
                    getX() + width / 2, getY() + 20, DIM);
        }

        private final class Row extends ElementListWidget.Entry<Row> {
            private final String label;
            private final LiveField field;
            private final boolean heading;
            private final ClickableWidget control;

            private Row(String label, LiveField field, boolean heading) {
                this.label = label;
                this.field = field;
                this.heading = heading;
                control = field == null ? null : field.toggle() ? new Toggle(field) : new NumberField(field);
            }

            @Override public List<? extends Element> children() { return control == null ? List.of() : List.of(control); }
            @Override public List<? extends Selectable> selectableChildren() { return control == null ? List.of() : List.of(control); }

            @Override
            public void render(DrawContext context, int index, int y, int x, int entryWidth, int entryHeight,
                               int mouseX, int mouseY, boolean hovered, float delta) {
                int right = x + entryWidth;
                boolean off = heading && field != null && !Boolean.parseBoolean(text(field));
                if (heading) context.fill(x, y - 1, right, y + ROW - 3, PANEL);
                else if (hovered || isFocused()) context.fill(x, y - 1, right, y + ROW - 3, 0xFF1E212A);
                int textX = x + (heading ? 7 : 15);
                drawText(context, textRenderer, label, textX, y + 4, right - 64 - textX, off ? DIM : heading ? ACCENT : INK);
                if (control == null) return;
                control.setPosition(right - 6 - control.getWidth() + (control instanceof NumberField ? 4 : 0),
                        y + (control instanceof NumberField ? 4 : 3));
                control.render(context, mouseX, mouseY, delta);
            }
        }
    }

    private final class Toggle extends ButtonWidget {
        private final LiveField field;

        private Toggle(LiveField field) {
            super(0, 0, 22, 10, Text.literal(field.group() + ": " + field.name()), button -> {}, DEFAULT_NARRATION_SUPPLIER);
            this.field = field;
        }

        private boolean enabled() { return Boolean.parseBoolean(text(field)); }

        @Override
        protected net.minecraft.text.MutableText getNarrationMessage() {
            return Text.translatable("options.generic_value", getMessage(), Text.translatable(enabled() ? "options.on" : "options.off"));
        }

        @Override
        public void onPress() {
            edit(field, String.valueOf(!enabled()));
            if (field.groupSwitch()) settings.rebuild();
        }

        @Override
        protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
            context.fill(getX(), getY(), getRight(), getBottom(), enabled() ? GREEN : 0xFF4A4D57);
            int thumb = getX() + (enabled() ? 13 : 1);
            context.fill(thumb, getY() + 1, thumb + 8, getBottom() - 1, 0xFFF2F4F8);
            if (isSelected()) context.drawBorder(getX() - 1, getY() - 1, width + 2, height + 2, ACCENT);
        }
    }

    private final class NumberField extends TextFieldWidget {
        private final LiveField field;

        private NumberField(LiveField field) {
            super(LiveSettingsScreen.this.textRenderer, 46, 10, Text.literal(field.group() + ": " + field.name()));
            this.field = field;
            setDrawsBackground(false);
            setMaxLength(12);
            setTextPredicate(text -> text.matches("-?\\d*[.,]?\\d*%?"));
            setText(LiveSettingsScreen.this.text(field));
            setCursorToStart(false);
            setChangedListener(text -> edit(field, text));
        }

        @Override
        public void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
            boolean valid = parse(field, getText()) != null;
            context.fill(getX() - 4, getY() - 3, getRight(), getBottom() + 1, FIELD);
            context.drawBorder(getX() - 4, getY() - 3, width + 4, height + 4,
                    !valid ? ERROR : isFocused() || isChanged(field) ? ACCENT : LINE);
            setEditableColor(valid ? INK : ERROR);
            super.renderWidget(context, mouseX, mouseY, delta);
        }
    }

    private final class FlatButton extends ButtonWidget {
        private final int color;

        private FlatButton(int x, Text label, int color, Runnable action) {
            super(x, LiveSettingsScreen.this.height - 21, 52, 16, label, button -> action.run(), DEFAULT_NARRATION_SUPPLIER);
            this.color = color;
        }

        @Override
        protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
            context.fill(getX(), getY(), getRight(), getBottom(), active ? color : PANEL);
            if (active && isSelected()) context.drawBorder(getX(), getY(), width, height, INK);
            context.drawCenteredTextWithShadow(textRenderer, getMessage(), getX() + width / 2, getY() + 4, active ? INK : 0xFF6C7080);
        }
    }
}
