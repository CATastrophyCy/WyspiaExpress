package org.cat.express.wyspiaexpress.client.mixin.items;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.cat.express.wyspiaexpress.client.items.ItemToolTip;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DrawContext.class)
public abstract class PoisonedItemSlotMixin {
    @Unique private static final Identifier POISON_ICON = Identifier.ofVanilla("textures/mob_effect/poison.png");

    @Inject(method = "drawItemInSlot(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/item/ItemStack;IILjava/lang/String;)V",
            at = @At("TAIL"))
    private void wyspiaexpress$drawPoisonIcon(TextRenderer renderer, ItemStack stack, int x, int y, String count, CallbackInfo ci) {
        if (!ItemToolTip.canSeePoisonedItem(stack)) return;

        DrawContext context = (DrawContext) (Object) this;
        var matrices = context.getMatrices();
        matrices.push();
        matrices.translate(0, 0, 200);
        context.drawBorder(x - 1, y - 1, 18, 18, 0xFFFF5555);
        context.fill(x + 8, y, x + 16, y + 8, 0xE020261C);
        context.drawTexture(POISON_ICON, x + 8, y, 8, 8, 0, 0, 18, 18, 18, 18);
        matrices.pop();
    }
}
