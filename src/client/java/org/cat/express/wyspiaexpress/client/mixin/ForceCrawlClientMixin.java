package org.cat.express.wyspiaexpress.client.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import org.cat.express.wyspiaexpress.util.GameUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.fexl.forcecrawl.ForceCrawlClient", remap = false)
public abstract class ForceCrawlClientMixin {
    @Shadow public static KeyBinding crawlKey;
    @Unique private boolean waitForCrawlRelease;

    @Inject(method = "handleCrawlKey", at = @At("HEAD"), cancellable = true)
    private void blockCrawlKey(MinecraftClient client, CallbackInfo ci) {
        if (client.player == null || (!waitForCrawlRelease && !GameUtil.isCrawlBlocked(client.player))) return;
        while (crawlKey.wasPressed()) {}
        waitForCrawlRelease = crawlKey.isPressed();
        ci.cancel();
    }
}
