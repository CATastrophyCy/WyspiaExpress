package org.cat.express.wyspiaexpress.mixin.generic;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.block.LadderBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.block.FrameBlocks;
import org.cat.express.wyspiaexpress.block.FrameParts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(LivingEntity.class)
public abstract class VentLadderMixin {
    @ModifyExpressionValue(method = "isClimbing", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/block/BlockState;isIn(Lnet/minecraft/registry/tag/TagKey;)Z"))
    private boolean wyspiaexpress$panelLadder(boolean climbable) {
        return climbable || FrameParts.ladder((LivingEntity) (Object) this) != null;
    }

    @ModifyConstant(method = "applyMovementInput", constant = @Constant(doubleValue = 0.2))
    private double wyspiaexpress$ventClimb(double speed) {
        if (!((Object) this instanceof PlayerEntity player)) return speed;
        var state = player.getBlockStateAtPos();
        if (!(state.getBlock() instanceof LadderBlock)) state = FrameParts.ladder(player);
        if (state == null || !FrameBlocks.isVent(state)) return speed;
        // travel subtracts gravity after the ladder sets the upward velocity.
        double gravity = player.getFinalGravity();
        return gravity + (speed - gravity) * WyspiaExpress.RULES_CONFIG.ventLadderSpeedMultiplier();
    }
}
