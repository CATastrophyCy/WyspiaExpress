package org.cat.express.wyspiaexpress.client.mixin;


import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import dev.doctor4t.wathe.client.WatheClient;
import dev.doctor4t.wathe.client.render.entity.PlayerBodyEntityRenderer;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.LightType;
import org.cat.express.wyspiaexpress.components.PlayerBodyEntityComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerBodyEntityRenderer.class)
public abstract class PlayerBodyRendererMixin {

    @Inject(method = "getTexture(Ldev/doctor4t/wathe/entity/PlayerBodyEntity;)Lnet/minecraft/util/Identifier;",
            at = @At("HEAD"), cancellable = true)
    private void wyspiaexpress$useStoredSkin(PlayerBodyEntity body, CallbackInfoReturnable<Identifier> cir) {
        var profile = PlayerBodyEntityComponent.KEY.get(body).getProfile();
        if (profile != null && !WatheClient.PLAYER_ENTRIES_CACHE.containsKey(body.getPlayerUuid())) {
            cir.setReturnValue(MinecraftClient.getInstance().getSkinProvider().getSkinTextures(profile.gameProfile()).texture());
        }
    }

    @ModifyVariable(method = "render(Ldev/doctor4t/wathe/entity/PlayerBodyEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("HEAD"), argsOnly = true)
    private int wyspiaexpress$lightFromOutsideWall(int light, PlayerBodyEntity body, float yaw, float tickDelta,
                                                  MatrixStack matrices, VertexConsumerProvider vertices, int originalLight) {
        var world = body.getWorld();
        var pos = BlockPos.ofFloored(body.getClientCameraPosVec(tickDelta));
        if (!world.getBlockState(pos).isOpaqueFullCube(world, pos)) return light;

        int block = LightmapTextureManager.getBlockLightCoordinates(light);
        int sky = LightmapTextureManager.getSkyLightCoordinates(light);
        for (Direction direction : Direction.values()) {
            var adjacent = pos.offset(direction);
            if (world.getBlockState(adjacent).isOpaqueFullCube(world, adjacent)) continue;
            block = Math.max(block, world.getLightLevel(LightType.BLOCK, adjacent));
            sky = Math.max(sky, world.getLightLevel(LightType.SKY, adjacent));
        }
        return LightmapTextureManager.pack(block, sky);
    }

    @WrapOperation(method = "render(Ldev/doctor4t/wathe/entity/PlayerBodyEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(value = "FIELD", target = "Ldev/doctor4t/wathe/entity/PlayerBodyEntity;age:I", ordinal = 0))
    private int wyspiaexpress$freezeDecomposition(PlayerBodyEntity body, Operation<Integer> original) {
        return PlayerBodyEntityComponent.KEY.get(body).isFrozen() ? 0 : original.call(body);
    }

    @WrapOperation(method = "render(Ldev/doctor4t/wathe/entity/PlayerBodyEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", at = @At(value = "INVOKE", target = "Ldev/doctor4t/wathe/cca/PlayerMoodComponent;isLowerThanDepressed()Z"))
    private boolean wyspiaexpress$nullCheckMoodComponent(PlayerMoodComponent instance, Operation<Boolean> original) {
        if (instance == null) return false;
        return original.call(instance);
    }
}
