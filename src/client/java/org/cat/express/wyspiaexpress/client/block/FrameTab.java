package org.cat.express.wyspiaexpress.client.block;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import org.cat.express.wyspiaexpress.block.FrameBlocks;
import org.cat.express.wyspiaexpress.block.FrameItem;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Splits the frame creative tab into titled sections. A header is a row of empty slots with a banner drawn over it. */
public final class FrameTab {
    private static final int COLUMNS = 9, VISIBLE_ROWS = 5, SLOT = 18, LEFT = 8, TOP = 17;
    private static int plainRow, ventRow;

    private FrameTab() {}

    public static List<ItemStack> withHeaders(Collection<ItemStack> stacks) {
        var plain = stacks.stream().filter(stack -> !isVent(stack)).toList();
        var vent = stacks.stream().filter(FrameTab::isVent).toList();
        var slots = new ArrayList<ItemStack>();
        plainRow = addSection(slots, plain);
        ventRow = addSection(slots, vent);
        return slots;
    }

    private static boolean isVent(ItemStack stack) {
        return stack.isOf(FrameBlocks.VENT_TOOL) || FrameItem.isVent(stack);
    }

    private static int addSection(List<ItemStack> slots, List<ItemStack> stacks) {
        while (slots.size() % COLUMNS != 0) slots.add(ItemStack.EMPTY);
        int row = slots.size() / COLUMNS;
        for (int i = 0; i < COLUMNS; i++) slots.add(ItemStack.EMPTY);
        slots.addAll(stacks);
        return row;
    }

    public static void drawHeaders(DrawContext context, TextRenderer text, int slots, float scroll) {
        int overflow = Math.max(0, (slots + COLUMNS - 1) / COLUMNS - VISIBLE_ROWS);
        int firstRow = (int) (scroll * overflow + 0.5);
        drawHeader(context, text, plainRow - firstRow, "plain", FrameBlocks.fullFrame.asItem().getDefaultStack(),
                0xff3c4a47, 0xff93a8a0, 0xff566661);
        drawHeader(context, text, ventRow - firstRow, "vent", FrameItem.ventStack(FrameBlocks.fullFrame),
                0xff3d2217, 0xffe59a6c, 0xff8a4a2e);
    }

    private static void drawHeader(DrawContext context, TextRenderer text, int row, String name, ItemStack icon,
                                   int outline, int edge, int fill) {
        if (row < 0 || row >= VISIBLE_ROWS) return;
        int left = LEFT, top = TOP + row * SLOT, right = left + COLUMNS * SLOT, bottom = top + SLOT;
        context.fill(left, top, right, bottom, outline);
        context.fill(left + 1, top + 1, right - 1, bottom - 1, edge);
        context.fill(left + 2, top + 2, right - 2, bottom - 2, fill);
        context.drawItem(icon, left + 1, top + 1);
        context.drawItem(icon, right - 17, top + 1);
        context.drawCenteredTextWithShadow(text, Text.translatable("itemGroup.wyspiaexpress.frames." + name),
                (left + right) / 2, top + 5, 0xffffffff);
    }
}
