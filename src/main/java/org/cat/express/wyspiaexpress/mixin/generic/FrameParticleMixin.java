package org.cat.express.wyspiaexpress.mixin.generic;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import org.cat.express.wyspiaexpress.block.FrameBlocks;
import org.cat.express.wyspiaexpress.block.FrameEntity;
import org.cat.express.wyspiaexpress.block.FrameParts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
public abstract class FrameParticleMixin {
    @ModifyExpressionValue(method = "spawnSprintingParticles", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/block/BlockState;"))
    private BlockState wyspiaexpress$footsteps(BlockState state, @Local BlockPos pos) {
        if (!FrameBlocks.isFrame(state.getBlock())) return state;
        var world = ((Entity) (Object) this).getWorld();
        return world.getBlockEntityRenderData(FrameEntity.base(state, pos)) instanceof FrameParts frame
                && !frame.material().isAir() ? frame.material() : state;
    }
}
