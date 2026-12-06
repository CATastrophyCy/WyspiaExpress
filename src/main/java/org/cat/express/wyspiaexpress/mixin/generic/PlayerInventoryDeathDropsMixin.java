package org.cat.express.wyspiaexpress.mixin.generic;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import org.cat.express.wyspiaexpress.util.ItemUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(PlayerInventory.class)
public abstract class PlayerInventoryDeathDropsMixin {
    @Shadow @Final public PlayerEntity player;

    @ModifyArg(method = "dropAll",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;dropItem(Lnet/minecraft/item/ItemStack;ZZ)Lnet/minecraft/entity/ItemEntity;"),
            index = 0)
    private ItemStack wyspiaexpress$changeDeathDrop(ItemStack stack) {
        return player.isDead() ? ItemUtil.getDeathDrop(stack) : stack;
    }
}
