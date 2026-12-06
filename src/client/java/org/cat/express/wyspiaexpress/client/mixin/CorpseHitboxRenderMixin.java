package org.cat.express.wyspiaexpress.client.mixin;

import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import org.cat.express.wyspiaexpress.util.CorpseHitbox;
import org.joml.Matrix3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public class CorpseHitboxRenderMixin {
    @Inject(method = "renderHitbox", at = @At("HEAD"), cancellable = true)
    private static void wyspiaexpress$drawCorpseHitbox(MatrixStack matrices, VertexConsumer vertices, Entity entity,
                                                       float tickDelta, float red, float green, float blue, CallbackInfo ci) {
        if (!(entity instanceof PlayerBodyEntity body)) return;
        for (var shape : CorpseHitbox.getShapes(body, tickDelta)) {
            matrices.push();
            matrices.multiplyPositionMatrix(shape.transform());
            matrices.peek().getNormalMatrix().mul(new Matrix3f(shape.transform()));
            for (var box : shape.boxes()) {
                WorldRenderer.drawBox(matrices, vertices, box, red, green, blue, 1);
            }
            matrices.pop();
        }
        ci.cancel();
    }
}
