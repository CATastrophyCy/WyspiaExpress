package org.cat.express.wyspiaexpress.mixin.kinswathe;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.index.WatheDataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.world.World;
import org.BsXinQin.kinswathe.KinsWatheRoles;
import org.agmas.noellesroles.Noellesroles;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(PlayerEntity.class)
public class RobotFoodPoisonMixin {
    @Inject(method = "eatFood", at = @At("HEAD"))
    private void notifyRobot(World world, ItemStack stack, FoodComponent food, CallbackInfoReturnable<ItemStack> cir) {
        if (world.isClient || !WyspiaExpress.ROLES_CONFIG.roleConfig.kinsWatheRoles.robotConfig.poisonImmunityMessage()) return;
        String poisoner = stack.get(WatheDataComponentTypes.POISONER);
        if (poisoner == null) return;
        PlayerEntity player = (PlayerEntity) (Object) this;
        GameWorldComponent game = GameWorldComponent.KEY.get(world);
        // A Bartender's defense vial is stored as poison too.
        if (!game.isRole(player, KinsWatheRoles.ROBOT) || !GameFunctions.isPlayerAliveAndSurvival(player)
                || game.isRole(UUID.fromString(poisoner), Noellesroles.BARTENDER)) return;
        player.sendMessage(Text.translatable("message.wyspiaexpress.robot.poison_immune")
                .withColor(KinsWatheRoles.ROBOT.color()), true);
    }
}
