package org.cat.express.wyspiaexpress.client.items;

import dev.doctor4t.ratatouille.util.TextUtils;
import dev.doctor4t.wathe.api.event.CanSeePoison;
import dev.doctor4t.wathe.client.util.WatheItemTooltips;
import dev.doctor4t.wathe.index.WatheDataComponentTypes;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Formatting;
import org.BsXinQin.kinswathe.KinsWatheItems;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.util.ItemUtil;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ItemToolTip {

    public static boolean canSeePoisonedItem(ItemStack stack) {
        var player = MinecraftClient.getInstance().player;
        return player != null && stack.contains(WatheDataComponentTypes.POISONER)
                && CanSeePoison.EVENT.invoker().visible(player);
    }

    public static void addWrenchCooldowns(ItemStack stack, List<Text> tooltip) {
        if (!stack.isOf(KinsWatheItems.WRENCH)) return;
        var config = WyspiaExpress.ITEMS_CONFIG.itemConfig.wrenchConfig;
        tooltip.add(Text.translatable("tip.wyspiaexpress.wrench.crowbar_cooldown", config.crowbarRepairCooldown()).formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("tip.wyspiaexpress.wrench.lockpick_cooldown", config.lockpickRepairCooldown()).formatted(Formatting.GRAY));
        if (config.lightRestoration()) {
            tooltip.add(Text.translatable("tip.wyspiaexpress.wrench.light_cooldown", config.lightRestorationCooldown()).formatted(Formatting.GRAY));
        }
    }

    public static void addHandVisibilityTip(ItemStack stack, List<Text> tooltip) {
        if (!ItemUtil.isHiddenInHand(stack)) return;
        var tip = Text.translatable("tip.wyspiaexpress.items.hidden_in_hand").formatted(Formatting.AQUA);
        tooltip.remove(tip);
        if (stack.isOf(KinsWatheItems.PHONE)) {
            var lore = stack.getOrDefault(DataComponentTypes.LORE, LoreComponent.DEFAULT).styledLines();
            int firstReveal = lore.size() > 1 ? tooltip.indexOf(lore.get(1)) : -1;
            if (firstReveal >= 0) {
                tooltip.add(firstReveal, tip);
                return;
            }
        }
        tooltip.add(tip);
    }

    public static void addTooltip(@NotNull Item item, @NotNull ItemStack itemStack, @NotNull List<Text> list) {
        if (itemStack.isOf(item)) {
            list.addAll(TextUtils.getTooltipForItem(item, Style.EMPTY.withColor(WatheItemTooltips.REGULAR_TOOLTIP_COLOR)));
        }
    }

    public static void updateCooldownTip(ItemStack stack, List<Text> tooltip) {
        tooltip.removeIf(line -> line.getContent() instanceof TranslatableTextContent text
                && (text.getKey().equals("tip.cooldown") || text.getKey().equals("tip.cooldown_temporary")));
        var player = MinecraftClient.getInstance().player;
        if (player == null || tooltip.isEmpty()) return;

        var cooldowns = player.getItemCooldownManager();
        var cooldown = cooldowns.entries.get(stack.getItem());
        if (cooldown == null) return;
        int remainingTicks = cooldown.endTick - cooldowns.tick;
        if (remainingTicks <= 0) return;

        int totalSeconds = Math.ceilDiv(remainingTicks, 20);
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        String countdown = (minutes > 0 ? minutes + "m" : "") + (seconds > 0 ? seconds + "s" : "");
        tooltip.add(1, Text.translatable("tip.cooldown", countdown).withColor(WatheItemTooltips.COOLDOWN_COLOR));
    }
}
