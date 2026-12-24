package org.cat.express.wyspiaexpress.mixin.generic;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import org.cat.express.wyspiaexpress.block.FrameParts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Footsteps on a frame look and sound like the applied block. */
@Mixin(Entity.class)
public abstract class FrameParticleMixin {
    @ModifyExpressionValue(method = "spawnSprintingParticles", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/block/BlockState;"))
    private BlockState wyspiaexpress$footsteps(BlockState state, @Local BlockPos pos) {
        return FrameParts.texture(((Entity) (Object) this).getWorld(), pos, state);
    }

    @ModifyVariable(method = "playStepSound", at = @At("HEAD"), argsOnly = true)
    private BlockState wyspiaexpress$stepSound(BlockState state, @Local(argsOnly = true) BlockPos pos) {
        return FrameParts.texture(((Entity) (Object) this).getWorld(), pos, state);
    }
}
