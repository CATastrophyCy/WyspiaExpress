package org.cat.express.wyspiaexpress.mixin.stupidexpress;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pro.fazeclan.river.stupid_express.role.avaricious.AvariciousGoldHandler;

@Mixin(AvariciousGoldHandler.class)
public abstract class AvariciousGoldMixin {

    @WrapWithCondition(method = "lambda$onGameStart$0", remap = false,
            at = @At(value = "INVOKE", target = "Ldev/doctor4t/wathe/cca/PlayerShopComponent;setBalance(I)V"))
    private static boolean keepBalance(PlayerShopComponent shop, int amount) {
        return false;
    }
}
