package org.cat.express.wyspiaexpress.client.ui;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.packets.RoundCapS2CPacket;
import org.cat.express.wyspiaexpress.util.GameUtil;

public final class RoundCapHud {
    private static final Text LABEL = Text.translatable("hud.wyspiaexpress.until_round_cap");
    private static final Text NO_MORE_TIME = Text.translatable("hud.wyspiaexpress.no_more_time");
    private static String time;
    private static int color;
    private static boolean capped;

    private RoundCapHud() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(RoundCapS2CPacket.ID, (packet, context) -> {
            int seconds = packet.secondsLeft();
            time = seconds < 0 ? null : GameUtil.formatRoundTime(seconds * 20L);
            capped = seconds == 0;
            float urgency = MathHelper.clamp((180 - seconds) / 120f, 0, 1);
            int red = Math.round(MathHelper.lerp(urgency, 179f, 255f));
            int green = Math.round(MathHelper.lerp(urgency, 179f, 113f));
            int blue = Math.round(MathHelper.lerp(urgency, 179f, 113f));
            color = 0xFF000000 | red << 16 | green << 8 | blue;
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> time = null);
    }

    public static void render(TextRenderer renderer, DrawContext context) {
        if (time == null || WyspiaExpress.RULES_CONFIG.maxRoundMinute() < 0) return;
        int x = 16 + renderer.getWidth("0") + 12;
        if (capped) {
            drawSmall(renderer, context, NO_MORE_TIME, x, 1, color);
            return;
        }
        context.drawText(renderer, time, x - 1, 0, 0xFF171717, false);
        context.drawText(renderer, time, x + 1, 0, 0xFF171717, false);
        context.drawText(renderer, time, x, -1, 0xFF171717, false);
        context.drawText(renderer, time, x, 1, 0xFF171717, false);
        context.drawText(renderer, time, x, 0, color, false);
        drawSmall(renderer, context, LABEL, x, renderer.fontHeight + 1, 0xFFB3B3B3);
    }

    private static void drawSmall(TextRenderer renderer, DrawContext context, Text text, int x, int y, int color) {
        var matrices = context.getMatrices();
        matrices.push();
        matrices.translate(x, y, 0);
        matrices.scale(0.75f, 0.75f, 1);
        context.drawTextWithShadow(renderer, text, 0, 0, color);
        matrices.pop();
    }
}
