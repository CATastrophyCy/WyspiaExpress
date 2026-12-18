package org.cat.express.wyspiaexpress.mixin.kinswathe;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import org.BsXinQin.kinswathe.KinsWatheRoles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = KinsWatheRoles.class, remap = false)
public abstract class StartingGoldMixin {
    @WrapWithCondition(method = "lambda$setDefaultEvents$1", require = 3,
            at = @At(value = "INVOKE", target = "Ldev/doctor4t/wathe/cca/PlayerShopComponent;addToBalance(I)V"))
    private static boolean skipStartingGold(PlayerShopComponent shop, int amount) {
        return false;
    }
}
