package org.cat.express.wyspiaexpress.mixin.stupidexpress;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import org.agmas.noellesroles.Noellesroles;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.util.RoleUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pro.fazeclan.river.stupid_express.role.amnesiac.RoleSelectionHandler;

@Mixin(RoleSelectionHandler.class)
public abstract class AmnesiacGoldMixin {

    @Inject(method = "lambda$init$0", remap = false, cancellable = true,
            at = @At(value = "FIELD", target = "Ldev/doctor4t/wathe/cca/PlayerShopComponent;KEY:Lorg/ladysnake/cca/api/v3/component/ComponentKey;"))
    private static void checkRole(CallbackInfoReturnable<ActionResult> cir, @Local(argsOnly = true) PlayerEntity player,
                                  @Local Role role) {
        if (role != null && role != WatheRoles.VIGILANTE && role != Noellesroles.BETTER_VIGILANTE
                && (WyspiaExpress.ROLES_CONFIG.roleConfig.stupidExpress.amnesiacConfig.canTakeNonCivilianRoles()
                || role.isInnocent() && !role.canUseKiller() && !RoleUtil.isNeutral(role))) return;
        player.sendMessage(Text.translatable("message.wyspiaexpress.amnesiac.cannot_take_role"), true);
        cir.setReturnValue(ActionResult.FAIL);
    }

    @WrapWithCondition(method = "lambda$init$0", remap = false,
            at = @At(value = "INVOKE", target = "Ldev/doctor4t/wathe/cca/PlayerShopComponent;setBalance(I)V"))
    private static boolean keepBalance(PlayerShopComponent shop, int amount) {
        return false;
    }
}
