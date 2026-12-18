package org.cat.express.wyspiaexpress.mixin.generic;

import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import net.minecraft.entity.player.PlayerEntity;
import org.BsXinQin.kinswathe.KinsWatheConfig;
import org.BsXinQin.kinswathe.KinsWatheRoles;
import org.agmas.noellesroles.Noellesroles;
import org.cat.express.wyspiaexpress.WyspiaExpressRoles;
import org.cat.express.wyspiaexpress.shop.ShopUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PlayerMoodComponent.class, priority = 1500)
public abstract class TaskIncomeMixin {
    @Shadow @Final private PlayerEntity player;

    @Shadow public abstract float getMood();

    @Inject(method = "setMood", at = @At("HEAD"), order = 1100)
    private void removeAddonTaskGold(float mood, CallbackInfo ci) {
        if (mood <= getMood()) return;
        Role role = GameWorldComponent.KEY.get(player.getWorld()).getRole(player);
        if (!WyspiaExpressRoles.ROLES_BASIC_CONFIG.containsKey(role)) return;

        boolean noelle = role.getMoodType() == Role.MoodType.REAL && role != Noellesroles.MIMIC;
        boolean kin = role == KinsWatheRoles.LICENSED_VILLAIN
                || role == KinsWatheRoles.HACKER && KinsWatheConfig.HANDLER.instance().HackerHasShop;
        if (noelle || kin) ShopUtil.addCoin(player, -50);
    }
}
