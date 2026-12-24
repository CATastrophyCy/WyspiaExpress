package org.cat.express.wyspiaexpress.client.mixin.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import org.cat.express.wyspiaexpress.block.FrameBlocks;
import org.cat.express.wyspiaexpress.client.block.FrameTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;

@Mixin(CreativeInventoryScreen.class)
public abstract class CreativeFrameSectionsMixin {
    @Shadow private static ItemGroup selectedTab;
    @Shadow private float scrollPosition;

    @ModifyArg(method = {"setSelectedTab", "refreshSelectedTab"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/collection/DefaultedList;addAll(Ljava/util/Collection;)Z"))
    private Collection<ItemStack> wyspiaexpress$addHeaders(Collection<ItemStack> stacks) {
        return stacks == FrameBlocks.tab.getDisplayStacks() ? FrameTab.withHeaders(stacks) : stacks;
    }

    @Inject(method = "drawForeground", at = @At("TAIL"))
    private void wyspiaexpress$drawHeaders(DrawContext context, int mouseX, int mouseY, CallbackInfo ci) {
        if (selectedTab != FrameBlocks.tab) return;
        int slots = ((CreativeInventoryScreen) (Object) this).getScreenHandler().itemList.size();
        FrameTab.drawHeaders(context, MinecraftClient.getInstance().textRenderer, slots, scrollPosition);
    }
}
