package org.cat.express.wyspiaexpress.client.mixin.ui;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(HandledScreen.class)
public interface HandledScreenAccessor {
    @Accessor("x") int wyspiaexpress$getX();
    @Accessor("y") int wyspiaexpress$getY();
    @Accessor("backgroundHeight") int wyspiaexpress$getBackgroundHeight();
}
