package org.cat.express.wyspiaexpress.mixin.kinswathe;

import dev.doctor4t.wathe.game.GameConstants;
import net.minecraft.entity.player.PlayerEntity;
import org.BsXinQin.kinswathe.packet.roles.JudgeC2SPacket;
import org.BsXinQin.kinswathe.roles.judge.JudgeAbility;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.components.JudgeCooldownComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = JudgeAbility.class, remap = false)
public class JudgeAbilityMixin {
    @Inject(method = "register", at = @At("HEAD"), cancellable = true)
    private static void checkTargetCooldown(JudgeC2SPacket packet, PlayerEntity player, CallbackInfo ci) {
        if (JudgeCooldownComponent.KEY.get(player.getWorld()).getRemaining(packet.target()) > 0) ci.cancel();
    }

    @Inject(method = "register", at = @At(value = "INVOKE",
            target = "Lorg/BsXinQin/kinswathe/component/AbilityPlayerComponent;setAbilityCooldown(I)V",
            ordinal = 0, shift = At.Shift.AFTER))
    private static void startTargetCooldown(JudgeC2SPacket packet, PlayerEntity player, CallbackInfo ci) {
        int seconds = WyspiaExpress.ROLES_CONFIG.roleConfig.kinsWatheRoles.judgeConfig.targetCooldown();
        if (seconds > 0) {
            JudgeCooldownComponent.KEY.get(player.getWorld()).startCooldown(packet.target(), GameConstants.getInTicks(0, seconds));
        }
    }
}
