package org.cat.express.wyspiaexpress.mixin.kinswathe;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import org.BsXinQin.kinswathe.KinsWatheConfig;
import org.cat.express.wyspiaexpress.shop.ShopUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GameFunctions.class, priority = 1100)
public abstract class KillGoldMixin {
    @Inject(method = "killPlayer(Lnet/minecraft/entity/player/PlayerEntity;ZLnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/util/Identifier;)V",
            at = @At("HEAD"), order = 1100)
    private static void removeKillGoldAdjustment(PlayerEntity victim, boolean spawnBody, PlayerEntity killer,
                                                 Identifier reason, CallbackInfo ci) {
        var config = KinsWatheConfig.HANDLER.instance();
        if (killer != null && config.EnableWatheModify && config.IncreaseMoneyWhenKill != 100
                && !GameWorldComponent.KEY.get(victim.getWorld()).isInnocent(killer)) {
            ShopUtil.addCoin(killer, 100 - config.IncreaseMoneyWhenKill);
        }
    }
}
