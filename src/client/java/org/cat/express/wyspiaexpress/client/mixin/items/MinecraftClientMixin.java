package org.cat.express.wyspiaexpress.client.mixin.items;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.cat.express.wyspiaexpress.WyspiaExpressItems;
import org.cat.express.wyspiaexpress.items.CustomRevolverItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {

    @WrapWithCondition(
            method = "doItemUse",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/item/HeldItemRenderer;resetEquipProgress(Lnet/minecraft/util/Hand;)V"
            )
    )
    private boolean wyspiaexpress$cancelRevolverUpdateAnimation(HeldItemRenderer instance, Hand hand) {
        ItemStack stackInHand = MinecraftClient.getInstance().player.getStackInHand(hand);
        boolean isRevolver = stackInHand.getItem() instanceof CustomRevolverItem ||
                stackInHand.isOf(WyspiaExpressItems.FAKE_REVOLVER);
        return !isRevolver;
    }
}
