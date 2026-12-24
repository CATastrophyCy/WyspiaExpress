package org.cat.express.wyspiaexpress.mixin.generic;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.doctor4t.wathe.game.mapeffect.HarpyExpressTrainMapEffect;
import dev.doctor4t.wathe.index.WatheItems;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.cat.express.wyspiaexpress.items.InvisibleArmor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(HarpyExpressTrainMapEffect.class)
public abstract class TrainStartItemsMixin {
    // Wathe's day, night and sundown trains all hand out the key and letter here.
    @WrapOperation(method = "initializeMapEffects", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/network/ServerPlayerEntity;giveItemStack(Lnet/minecraft/item/ItemStack;)Z"))
    private boolean wyspiaexpress$skipLetter(ServerPlayerEntity player, ItemStack stack, Operation<Boolean> original) {
        return !stack.isOf(WatheItems.LETTER) && original.call(player, stack);
    }

    @Inject(method = "initializeMapEffects", at = @At("TAIL"))
    private void wyspiaexpress$equipInvisibleArmor(ServerWorld world, List<ServerPlayerEntity> players, CallbackInfo ci) {
        players.forEach(InvisibleArmor::equip);
    }
}
