package org.cat.express.wyspiaexpress.mixin.generic;

import dev.doctor4t.wathe.block.SmallDoorBlock;
import dev.doctor4t.wathe.block_entity.SmallDoorBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.cat.express.wyspiaexpress.block.FrameEntrance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SmallDoorBlock.class)
public abstract class EntranceNeighborMixin {
    // An entrance's facing is its hinge, so a neighbour that faces the other way is not the other half of a double door.
    @Inject(method = "getNeighborDoorEntity", at = @At("HEAD"), cancellable = true)
    private static void wyspiaexpress$singleEntrance(BlockState state, World world, BlockPos pos,
                                                     CallbackInfoReturnable<SmallDoorBlockEntity> cir) {
        if (state.getBlock() instanceof FrameEntrance) cir.setReturnValue(null);
    }
}
