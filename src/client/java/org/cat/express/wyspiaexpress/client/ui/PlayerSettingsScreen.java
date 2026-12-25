package org.cat.express.wyspiaexpress.client.ui;

import dev.doctor4t.wathe.client.WatheClient;
import dev.doctor4t.wathe.client.gui.screen.ingame.LimitedInventoryScreen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.ingame.ScreenHandlerProvider;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.cat.express.wyspiaexpress.client.mixin.ui.HandledScreenAccessor;
import org.cat.express.wyspiaexpress.client.util.PlayerProfileUtil;
import org.cat.express.wyspiaexpress.components.PlayerConfigComponent;
import org.cat.express.wyspiaexpress.components.PlayerConfigComponent.Option;
import org.cat.express.wyspiaexpress.components.PlayerConfigComponent.Pronouns;
import org.cat.express.wyspiaexpress.packets.LiveSettingsC2SPacket;
import org.cat.express.wyspiaexpress.packets.PlayerConfigC2SPacket;
import org.cat.express.wyspiaexpress.packets.PronounsS2CPacket;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class PlayerSettingsScreen extends Screen {
    private static final String KEY = "gui.wyspiaexpress.player_config.";
    private static final int ROW_HEIGHT = 20;
    private static final int GOLD = 0xFFF1CC8A;
    private static final int CREAM = 0xFFF4E6D2;
    private static final int MUTED = 0xFFC5AE98;
    private static final int BRASS = 0xFF795A3E;
    private static final int SEPARATOR = 0xFF4E3B2E;
    private final Screen inventory;
    private final List<OptionButton> options = new ArrayList<>();
    private final List<PronounButton> presets = new ArrayList<>();
    private ButtonWidget done;
    private int panelX, panelY, panelWidth, panelHeight, displayX;

    private PlayerSettingsScreen(Screen inventory) {
        super(Text.translatable(KEY + "title"));
        this.inventory = inventory;
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (client.player == null || !(screen instanceof LimitedInventoryScreen
                    || screen instanceof InventoryScreen || screen instanceof CreativeInventoryScreen)) return;
            var settings = new SettingsButton(client, screen);
            Screens.getButtons(screen).add(settings);
            ScreenEvents.afterTick(screen).register(settings::position);
        });
    }

    @Override
    protected void init() {
        options.clear();
        presets.clear();
        panelWidth = Math.min(334, width - 20);
        boolean liveSettings = client.player.hasPermissionLevel(LiveSettingsC2SPacket.PERMISSION_LEVEL);
        panelHeight = PlayerConfigComponent.canEdit(client.player, Option.HIGHLIGHT_VENTS) ? liveSettings ? 226 : 206 : 186;
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;
        displayX = panelX + panelWidth / 2 + 10;
        int columnWidth = panelWidth / 2 - 23;
        int rowY = panelY + 48;
        int adminY = panelY + 128;
        for (Option option : Option.values()) {
            if (option == Option.SPECTATOR_INFO) {
                options.add(addDrawableChild(new OptionButton(displayX, panelY + 48, columnWidth, option)));
            } else if (option == Option.PRONOUN_LABELS) {
                options.add(addDrawableChild(new OptionButton(displayX, panelY + 132, columnWidth, option)));
            } else if (option.isAdmin()) {
                options.add(addDrawableChild(new OptionButton(panelX + 13, adminY, columnWidth, option)));
                adminY += ROW_HEIGHT;
            } else {
                options.add(addDrawableChild(new OptionButton(panelX + 13, rowY, columnWidth, option)));
                rowY += ROW_HEIGHT;
            }
        }
        if (liveSettings) addDrawableChild(new LiveSettingsButton(panelX + 13, adminY, columnWidth));
        int presetWidth = (columnWidth - 4) / 2;
        for (Pronouns preset : Pronouns.values()) {
            int index = presets.size();
            presets.add(addDrawableChild(new PronounButton(displayX + (index % 2) * (presetWidth + 4),
                    panelY + 81 + (index / 2) * 17, presetWidth, preset)));
        }
        done = addDrawableChild(new ButtonWidget(panelX + panelWidth - 65, panelY + panelHeight - 24, 52, 15,
                Text.translatable("gui.done"), button -> close(), java.util.function.Supplier::get) {
            @Override
            protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
                context.drawCenteredTextWithShadow(textRenderer, getMessage(), getX() + width / 2, getY() + 4, CREAM);
            }
        });
    }

    @Override
    public void tick() {
        for (OptionButton button : options) button.update();
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x9C100C09);
        int right = panelX + panelWidth;
        int bottom = panelY + panelHeight;
        context.fill(panelX + 3, panelY + 4, right + 3, bottom + 4, 0x88000000);
        context.fillGradient(panelX, panelY, right, bottom, 0xFF302519, 0xFF1C1613);
        context.drawBorder(panelX, panelY, panelWidth, panelHeight, BRASS);
        context.fill(panelX + 1, panelY + 1, right - 1, panelY + 3, 0xFFB48952);
        context.fill(panelX + 13, panelY + 29, right - 13, panelY + 30, BRASS);
        context.fill(displayX - 10, panelY + 38, displayX - 9, bottom - 36, SEPARATOR);
        context.fill(panelX + 13, bottom - 30, right - 13, bottom - 29, SEPARATOR);
        for (OptionButton button : options) button.drawBackground(context, mouseX, mouseY);
        Pronouns pronouns = PlayerProfileUtil.getPronouns(client.player.getUuid());
        for (PronounButton button : presets) button.drawBackground(context, mouseX, mouseY, pronouns);
        boolean doneHovered = done.isMouseOver(mouseX, mouseY) || done.isFocused();
        context.fill(done.getX(), done.getY(), done.getRight(), done.getBottom(), doneHovered ? 0xFF694B30 : 0xFF463325);
        context.drawBorder(done.getX(), done.getY(), done.getWidth(), done.getHeight(), doneHovered ? GOLD : BRASS);
        context.draw();
        drawGear(context, panelX + 13, panelY + 9, GOLD, 0xFF2D2219);
        context.drawTextWithShadow(textRenderer, title, panelX + 31, panelY + 11, CREAM);
        context.drawTextWithShadow(textRenderer, Text.translatable(KEY + "round_preferences"), panelX + 13, panelY + 36, GOLD);
        if (PlayerConfigComponent.canEdit(client.player, Option.HIGHLIGHT_VENTS)) {
            context.drawTextWithShadow(textRenderer, Text.translatable(KEY + "admin"), panelX + 13, panelY + 116, GOLD);
        }
        context.drawTextWithShadow(textRenderer, Text.translatable(KEY + "display"), displayX, panelY + 36, GOLD);
        context.drawTextWithShadow(textRenderer, Text.translatable(KEY + "pronouns"), displayX, panelY + 70, CREAM);
        Text preview = PlayerProfileUtil.withPronouns(client.player.getName(), client.player.getUuid());
        context.drawTextWithShadow(textRenderer, Text.translatable(KEY + "preview", preview),
                panelX + 13, bottom - 20, MUTED);
    }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void close() {
        client.setScreen(WatheClient.isPlayerAliveAndInSurvival()
                ? new LimitedInventoryScreen(client.player) : new InventoryScreen(client.player));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (client.options.inventoryKey.matchesKey(keyCode, scanCode)) {
            inventory.close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private static final class SettingsButton extends ButtonWidget {
        private SettingsButton(MinecraftClient client, Screen inventory) {
            super(0, 0, 20, 20, Text.translatable(KEY + "title"), button -> {
                if (((ScreenHandlerProvider<?>) inventory).getScreenHandler().getCursorStack().isEmpty()) {
                    client.setScreen(new PlayerSettingsScreen(inventory));
                }
            }, DEFAULT_NARRATION_SUPPLIER);
            setTooltip(Tooltip.of(getMessage()));
            position(inventory);
        }

        private void position(Screen screen) {
            if (screen instanceof LimitedInventoryScreen) {
                setX((screen.width - 176) / 2 - 24);
                setY((screen.height - 32) / 2 + 6);
            } else {
                var inventory = (HandledScreenAccessor) screen;
                setX(inventory.wyspiaexpress$getX() - 24);
                setY(inventory.wyspiaexpress$getY() + inventory.wyspiaexpress$getBackgroundHeight() - 26);
            }
        }

        @Override
        protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
            int x = getX();
            int y = getY();
            int background = isSelected() ? 0xFF60452D : 0xFF2B2019;
            context.fill(x, y, getRight(), getBottom(), background);
            context.drawBorder(x, y, width, height, isSelected() ? GOLD : BRASS);
            drawGear(context, x + 4, y + 4, GOLD, background);
        }
    }

    private static void drawGear(DrawContext context, int x, int y, int color, int background) {
        context.fill(x + 2, y + 2, x + 10, y + 10, color);
        context.fill(x + 5, y, x + 7, y + 12, color);
        context.fill(x, y + 5, x + 12, y + 7, color);
        context.fill(x + 4, y + 4, x + 8, y + 8, background);
    }

    private static final class OptionButton extends ButtonWidget {
        private final Option option;
        private final Text label;
        private final Tooltip description;
        private final Tooltip lockedDescription;
        private boolean enabled;

        private OptionButton(int x, int y, int width, Option option) {
            super(x, y, width, 19, Text.empty(), button ->
                    ClientPlayNetworking.send(new PlayerConfigC2SPacket(option.ordinal())), DEFAULT_NARRATION_SUPPLIER);
            this.option = option;
            String key = KEY + option.name().toLowerCase(Locale.ROOT);
            label = Text.translatable(key);
            Text help = Text.translatable(key + ".tooltip");
            description = Tooltip.of(help);
            lockedDescription = Tooltip.of(help.copy().append("\n").append(Text.translatable(KEY + "locked")));
            update();
        }

        private void update() {
            var player = MinecraftClient.getInstance().player;
            active = player != null && PlayerConfigComponent.canEdit(player, option);
            visible = !option.isAdmin() || active;
            enabled = player != null && PlayerConfigComponent.KEY.get(player).isEnabled(option);
            setMessage(Text.translatable("options.generic_value", label, state()));
            setTooltip(active ? description : lockedDescription);
        }

        private Text state() { return Text.translatable(enabled ? "options.on" : "options.off"); }

        private void drawBackground(DrawContext context, int mouseX, int mouseY) {
            if (!visible) return;
            boolean selected = active && (isMouseOver(mouseX, mouseY) || isFocused());
            if (selected) context.fill(getX(), getY(), getRight(), getBottom(), 0xFF473628);
            context.fill(getX(), getBottom() - 1, getRight(), getBottom(), SEPARATOR);

            int x = getRight() - 27;
            int y = getY() + 5;
            int track = enabled ? (active ? 0xFF51674D : 0xFF495043) : 0xFF44372C;
            context.fill(x + 1, y, x + 23, y + 9, track);
            context.fill(x, y + 1, x + 24, y + 8, track);
            int thumb = x + (enabled ? 15 : 2);
            context.fill(thumb, y + 2, thumb + 7, y + 7, active ? (enabled ? 0xFFD8E5B5 : MUTED) : 0xFF928474);
        }

        @Override
        protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
            var font = MinecraftClient.getInstance().textRenderer;
            int textY = getY() + (height - font.fontHeight) / 2;
            context.drawTextWithShadow(font, label, getX() + 4, textY, active ? CREAM : 0xFF938471);
        }
    }

    private static final class LiveSettingsButton extends ButtonWidget {
        private LiveSettingsButton(int x, int y, int width) {
            super(x, y, width, 19, Text.translatable("gui.wyspiaexpress.live_settings.title"),
                    button -> LiveSettingsScreen.requestOpen(), DEFAULT_NARRATION_SUPPLIER);
            setTooltip(Tooltip.of(Text.translatable("gui.wyspiaexpress.live_settings.tooltip")));
        }

        @Override
        protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
            var font = MinecraftClient.getInstance().textRenderer;
            if (isSelected()) context.fill(getX(), getY(), getRight(), getBottom(), 0xFF473628);
            context.fill(getX(), getBottom() - 1, getRight(), getBottom(), SEPARATOR);
            context.drawTextWithShadow(font, getMessage(), getX() + 4, getY() + 5, CREAM);
            context.drawTextWithShadow(font, "›", getRight() - 9, getY() + 5, GOLD);
        }
    }

    private static final class PronounButton extends ButtonWidget {
        private final Pronouns preset;
        private final Text label;
        private boolean selected;

        private PronounButton(int x, int y, int width, Pronouns preset) {
            super(x, y, width, 14, preset.label(), button ->
                    ClientPlayNetworking.send(new PronounsS2CPacket.Select(preset)), DEFAULT_NARRATION_SUPPLIER);
            this.preset = preset;
            label = preset.withBadge(getMessage(), false);
        }

        private void drawBackground(DrawContext context, int mouseX, int mouseY, Pronouns pronouns) {
            selected = preset == pronouns;
            boolean hovered = isMouseOver(mouseX, mouseY) || isFocused();
            context.fill(getX(), getY(), getRight(), getBottom(), selected ? 0xFF60452D : hovered ? 0xFF483628 : 0xFF32271F);
            if (selected || hovered) context.drawBorder(getX(), getY(), width, height, selected ? GOLD : BRASS);
        }

        @Override
        protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
            var font = MinecraftClient.getInstance().textRenderer;
            float scale = Math.min(1, (width - 4f) / font.getWidth(label));
            var matrices = context.getMatrices();
            matrices.push();
            matrices.translate(getX() + width / 2f, getY() + (height - font.fontHeight * scale) / 2f, 0);
            matrices.scale(scale, scale, 1);
            context.drawCenteredTextWithShadow(font, label, 0, 0, selected ? GOLD : CREAM);
            matrices.pop();
        }
    }
}
