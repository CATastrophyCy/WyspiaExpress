package org.cat.express.wyspiaexpress.client.mixin.ui;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.cat.express.wyspiaexpress.client.util.PlayerProfileUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerListHud.class)
public class PlayerListHudMixin {
    @ModifyReturnValue(method = "getPlayerName", at = @At("RETURN"))
    private Text wyspiaexpress$showPronouns(Text name, PlayerListEntry entry) {
        var player = MinecraftClient.getInstance().player;
        return player != null && player.isSpectator()
                ? PlayerProfileUtil.withPronouns(name, entry.getProfile().getId()) : name;
    }
}
