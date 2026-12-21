package org.cat.express.wyspiaexpress.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.text.Text;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.items.TpReadyItem;
import org.cat.express.wyspiaexpress.packets.ReadyTeleportC2SPacket;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public final class ReadyTeleportScreen extends Screen {
    private static final double FULL_TURN = 2 * Math.PI;
    private static final int PAGE_SIZE = 8;
    private static final int CREAM = 0xFFF4E6D2;
    private final boolean operator;
    private final List<String> locations;
    private int page;
    private int centerX, centerY, radius, innerRadius;
    private ButtonWidget previous, next;

    public ReadyTeleportScreen(boolean operator) {
        super(Text.translatable("gui.wyspiaexpress.ready_teleport.title"));
        this.operator = operator;
        if (operator) {
            locations = List.copyOf(WyspiaExpress.SERVER_CONFIG.opTeleportLocations().keySet());
            return;
        }
        var names = new ArrayList<String>();
        names.add("");
        for (String name : WyspiaExpress.SERVER_CONFIG.teleportLocations().keySet()) {
            if (!TpReadyItem.isReadyAreaName(name)) names.add(name);
        }
        locations = List.copyOf(names);
    }

    @Override
    protected void init() {
        centerX = width / 2;
        centerY = height / 2;
        radius = Math.max(12, Math.min(116, Math.min(centerX - 10, centerY - (pageCount() > 1 ? 30 : 22))));
        innerRadius = radius / 3;
        if (pageCount() > 1) {
            int y = centerY + radius + 7;
            previous = addDrawableChild(ButtonWidget.builder(Text.literal("‹"), button -> changePage(-1))
                    .dimensions(centerX - 52, y, 22, 16).build());
            next = addDrawableChild(ButtonWidget.builder(Text.literal("›"), button -> changePage(1))
                    .dimensions(centerX + 30, y, 22, 16).build());
            changePage(0);
        }
    }

    @Override
    public void tick() {
        if (client.player == null || (operator ? !TpReadyItem.canUseOperator(client.player) : !TpReadyItem.canUse(client.world))) close();
    }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x90100C09);
        int selected = getSlice(mouseX, mouseY);
        int count = sliceCount();
        double step = FULL_TURN / count;
        double gap = Math.min(0.028, step / 12);
        var matrices = context.getMatrices();
        Matrix4f position = matrices.peek().getPositionMatrix();
        var buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        for (int slice = 0; slice < count; slice++) {
            double middle = -Math.PI / 2 + slice * step;
            double start = middle - step / 2 + gap;
            double end = middle + step / 2 - gap;
            drawArc(buffer, position, innerRadius, radius, start, end, slice == selected ? 0xF5A46531 : 0xF132251C);
            drawArc(buffer, position, radius - 2, radius, start, end, slice == selected ? 0xFFFFDA93 : 0xFFC69558);
            drawArc(buffer, position, innerRadius, innerRadius + 1, start, end, 0xFFA27448);
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        RenderSystem.disableBlend();

        context.drawCenteredTextWithShadow(textRenderer, title, centerX, centerY - radius - 16, CREAM);
        context.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.cancel"),
                centerX, centerY - textRenderer.fontHeight / 2, 0xFFC5AE98);
        for (int slice = 0; slice < count; slice++) {
            double angle = -Math.PI / 2 + slice * step;
            double textRadius = (innerRadius + radius) / 2.0;
            int x = centerX + (int) Math.round(Math.cos(angle) * textRadius);
            int y = centerY + (int) Math.round(Math.sin(angle) * textRadius);
            var label = getLabel(slice);
            var lines = textRenderer.wrapLines(label, labelWidth());
            if (lines.size() > 2) {
                String name = textRenderer.trimToWidth(label.getString(), labelWidth() - 8) + "…";
                context.drawCenteredTextWithShadow(textRenderer, name, x, y - textRenderer.fontHeight / 2, CREAM);
            } else {
                int textY = y - lines.size() * textRenderer.fontHeight / 2;
                for (var line : lines) {
                    context.drawTextWithShadow(textRenderer, line, x - textRenderer.getWidth(line) / 2, textY, CREAM);
                    textY += textRenderer.fontHeight;
                }
            }
        }
        if (pageCount() > 1) context.drawCenteredTextWithShadow(textRenderer, (page + 1) + "/" + pageCount(),
                centerX, centerY + radius + 11, CREAM);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int selected = getSlice(mouseX, mouseY);
        if (selected >= 0 && textRenderer.wrapLines(getLabel(selected), labelWidth()).size() > 2) {
            context.drawTooltip(textRenderer, getLabel(selected), mouseX, mouseY);
        }
    }

    private void drawArc(BufferBuilder buffer, Matrix4f position, int inner, int outer, double start, double end, int color) {
        int segments = Math.max(1, (int) Math.ceil((end - start) * 12));
        for (int segment = 0; segment < segments; segment++) {
            double a = start + (end - start) * segment / segments;
            double b = start + (end - start) * (segment + 1) / segments;
            vertex(buffer, position, outer, b, color);
            vertex(buffer, position, outer, a, color);
            vertex(buffer, position, inner, a, color);
            vertex(buffer, position, inner, b, color);
        }
    }

    private void vertex(BufferBuilder buffer, Matrix4f position, int distance, double angle, int color) {
        buffer.vertex(position, centerX + (float) Math.cos(angle) * distance,
                centerY + (float) Math.sin(angle) * distance, 0).color(color);
    }

    private int getSlice(double mouseX, double mouseY) {
        double x = mouseX - centerX;
        double y = mouseY - centerY;
        double distance = Math.hypot(x, y);
        if (distance < innerRadius || distance > radius) return -1;
        double step = FULL_TURN / sliceCount();
        double angle = (Math.atan2(y, x) + Math.PI / 2 + step / 2 + FULL_TURN) % FULL_TURN;
        return (int) (angle / step);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (button != 0) return false;
        int slice = getSlice(mouseX, mouseY);
        if (slice >= 0) {
            ClientPlayNetworking.send(new ReadyTeleportC2SPacket(locations.get(page * PAGE_SIZE + slice), operator));
            close();
            return true;
        }
        if (Math.hypot(mouseX - centerX, mouseY - centerY) < innerRadius) {
            close();
            return true;
        }
        return false;
    }

    private Text getLabel(int slice) {
        String location = locations.get(page * PAGE_SIZE + slice);
        return location.isEmpty() ? Text.translatable("gui.wyspiaexpress.ready_teleport.ready_area") : Text.literal(location);
    }

    private int pageCount() { return (locations.size() + PAGE_SIZE - 1) / PAGE_SIZE; }
    private int sliceCount() { return Math.min(PAGE_SIZE, locations.size() - page * PAGE_SIZE); }
    private int labelWidth() { return Math.max(18, radius - innerRadius - 4); }

    private void changePage(int change) {
        page = Math.clamp(page + change, 0, pageCount() - 1);
        previous.active = page > 0;
        next.active = page + 1 < pageCount();
    }
}
