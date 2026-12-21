package org.cat.express.wyspiaexpress.mixin.generic;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.ChunkSerializer;
import net.minecraft.world.chunk.ProtoChunk;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.storage.StorageKey;
import org.cat.express.wyspiaexpress.block.FrameParts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkSerializer.class)
public abstract class VentFrameUpgradeMixin {
    @Inject(method = "deserialize", at = @At("HEAD"))
    private static void wyspiaexpress$upgradeFrames(ServerWorld world, PointOfInterestStorage poi, StorageKey key,
                                                    ChunkPos pos, NbtCompound chunk, CallbackInfoReturnable<ProtoChunk> cir) {
        for (var entry : chunk.getList("block_entities", NbtElement.COMPOUND_TYPE)) {
            if (!((NbtCompound) entry).getString("id").startsWith("wyspiaexpress:frame")) continue;
            for (var section : chunk.getList("sections", NbtElement.COMPOUND_TYPE)) {
                var states = ((NbtCompound) section).getCompound("block_states");
                for (var state : states.getList("palette", NbtElement.COMPOUND_TYPE)) {
                    FrameParts.upgradeVent((NbtCompound) state);
                }
            }
            return;
        }
    }
}
