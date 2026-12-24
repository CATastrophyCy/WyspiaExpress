package org.cat.express.wyspiaexpress.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.cat.express.wyspiaexpress.block.FrameBlocks;
import org.cat.express.wyspiaexpress.block.FrameParts;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class FrameBreakingMixin {
    @Shadow @Final private MinecraftClient client;

    // The server removes a single piece too. Without this the whole block would vanish until it answers.
    @WrapOperation(method = "breakBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/World;setBlockState(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;I)Z"))
    private boolean wyspiaexpress$breakPiece(World world, BlockPos pos, BlockState next, int flags, Operation<Boolean> original) {
        var left = FrameBlocks.Corner.withoutPiece(world.getBlockState(pos), pos, client.player);
        return original.call(world, pos, left == null ? next : left, flags);
    }

    @WrapOperation(method = "updateBlockBreakingProgress", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/block/BlockState;getSoundGroup()Lnet/minecraft/sound/BlockSoundGroup;"))
    private BlockSoundGroup wyspiaexpress$hitSound(BlockState state, Operation<BlockSoundGroup> original,
                                                   @Local(argsOnly = true) BlockPos pos) {
        return original.call(FrameParts.texture(client.world, pos, state));
    }
}
