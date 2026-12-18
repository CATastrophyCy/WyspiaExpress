package org.cat.express.wyspiaexpress.client.mixin.roles.judge;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.doctor4t.wathe.client.gui.screen.ingame.LimitedInventoryScreen;
import org.BsXinQin.kinswathe.client.roles.judge.JudgePlayerWidget;
import org.cat.express.wyspiaexpress.components.JudgeCooldownComponent;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.UUID;

@Mixin(JudgePlayerWidget.class)
public class JudgePlayerWidgetMixin {
    @Shadow @Final public LimitedInventoryScreen screen;
    @Shadow @Final public UUID targetUUID;

    @ModifyExpressionValue(method = "renderWidget", at = @At(value = "FIELD",
            target = "Lorg/BsXinQin/kinswathe/component/AbilityPlayerComponent;cooldown:I",
            opcode = Opcodes.GETFIELD, remap = false))
    private int showTargetCooldown(int cooldown) {
        return targetCooldown(cooldown, targetUUID, screen);
    }

    @ModifyExpressionValue(method = "lambda$new$0", remap = false, at = @At(value = "FIELD",
            target = "Lorg/BsXinQin/kinswathe/component/AbilityPlayerComponent;cooldown:I", opcode = Opcodes.GETFIELD))
    private static int targetCooldown(int cooldown, UUID target, LimitedInventoryScreen screen) {
        return Math.max(cooldown, JudgeCooldownComponent.KEY.get(screen.player.getWorld()).getRemaining(target));
    }
}
