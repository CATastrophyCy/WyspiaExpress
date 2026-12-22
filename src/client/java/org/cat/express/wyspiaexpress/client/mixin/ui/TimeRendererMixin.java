package org.cat.express.wyspiaexpress.client.mixin.ui;

import dev.doctor4t.wathe.client.gui.TimeRenderer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import org.cat.express.wyspiaexpress.client.ui.RoundCapHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TimeRenderer.class)
public abstract class TimeRendererMixin {
    @Inject(method = "renderHud", at = @At(value = "INVOKE",
            target = "Ldev/doctor4t/wathe/client/gui/TimeRenderer$TimeNumberRenderer;render(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/client/gui/DrawContext;IIIF)V",
            shift = At.Shift.AFTER))
    private static void wyspiaexpress$renderRoundCap(TextRenderer renderer, ClientPlayerEntity player,
                                                    DrawContext context, float delta, CallbackInfo ci) {
        RoundCapHud.render(renderer, context);
    }
}
