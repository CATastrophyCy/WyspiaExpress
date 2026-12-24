package org.cat.express.wyspiaexpress.mixin.generic;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.cat.express.wyspiaexpress.block.FrameParts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Breaking a frame looks and sounds like breaking the applied block. */
@Mixin(Block.class)
public abstract class FrameBreakMixin {
    @ModifyVariable(method = "spawnBreakParticles", at = @At("HEAD"), argsOnly = true)
    private BlockState wyspiaexpress$breakTexture(BlockState state, @Local(argsOnly = true) World world,
                                                  @Local(argsOnly = true) BlockPos pos) {
        return FrameParts.texture(world, pos, state);
    }
}
