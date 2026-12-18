package org.cat.express.wyspiaexpress.mixin.generic;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.cca.PlayerPsychoComponent;
import dev.doctor4t.wathe.index.WatheItems;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.BsXinQin.kinswathe.KinsWatheItems;
import org.agmas.harpymodloader.component.WorldModifierComponent;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.WyspiaExpressBlocks;
import org.cat.express.wyspiaexpress.WyspiaExpressRoles;
import org.cat.express.wyspiaexpress.components.PsychoModeState;
import org.cat.express.wyspiaexpress.util.GameUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Apply after Kin's Hunter sprint (2500) and before stun (5000).
@Mixin(value = PlayerEntity.class, priority = 3000)
public abstract class PlayerSpeedMixin extends LivingEntity {

    protected PlayerSpeedMixin(EntityType<? extends LivingEntity> entityType, World world) {
        super(entityType, world);
    }
    @Inject(method = "tickMovement", at = @At("TAIL"))
    private void wyspiaexpress$psychoStamina(CallbackInfo ci) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        if (PlayerPsychoComponent.KEY.get(player).getPsychoTicks() > 0) {
            GameUtil.refillStamina(player);
        }
    }

    @ModifyReturnValue(method = "getMovementSpeed", at = @At("RETURN"))
    public float wyspiaexpress$overrideMovementSpeed(float original) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (self.isSprinting() && self.getActiveItem().isOf(KinsWatheItems.HUNTING_KNIFE)) {
            original = (float) WyspiaExpress.ITEMS_CONFIG.itemConfig.huntingKnifeConfig.sprintSpeed();
        }
        float multiplier = 1.0f;
        if(GameUtil.isUnderSmokeEffect(self) && GameFunctions.isPlayerAliveAndSurvival(self))
            multiplier -= (float) WyspiaExpress.ITEMS_CONFIG.itemConfig.smokeBombConfig.slowness();
        if (isCrawling(self)) {
            multiplier *= getCrawlingSpeedMultiplier(self);
        }
        if (isOnGround() && (WyspiaExpressBlocks.isVent(getWorld().getBlockState(getSteppingPos()))
                || getWorld().getBlockState(getBlockPos()).isOf(WyspiaExpressBlocks.VENT_ANTHRACITE_STEEL_PANEL))) {
            multiplier *= (float) WyspiaExpress.RULES_CONFIG.ventSpeedMultiplier();
        }
        multiplier *= PsychoModeState.get(self).movementMultiplier();
        return original * multiplier;
    }

    @ModifyReturnValue(method = "getAttackCooldownProgressPerTick", at = @At("RETURN"))
    private float wyspiaexpress$psychoBatDelay(float original) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        return self.getMainHandStack().isOf(WatheItems.BAT)
                ? original + PsychoModeState.get(self).batDelayTicks() : original;
    }
    @Unique
    private float getCrawlingSpeedMultiplier(PlayerEntity player) {
        WorldModifierComponent wmc = WorldModifierComponent.KEY.get(player.getWorld());
        float multiplier = (float) WyspiaExpress.RULES_CONFIG.crawlSpeedMultiplier();
        if(wmc.isModifier(player, WyspiaExpressRoles.VENT_CRAWLER)){
            multiplier *= (float) WyspiaExpress.MODIFIERS_CONFIG.ventCrawlerConfig.crawlSpeedModifier();
        }
        return multiplier;
    }
    @Unique
    private boolean isCrawling(PlayerEntity player) {
        if (player.isCrawling()) {
            return true;
        }
        if (player.getPose().name().contains("CRAWL") || player.getPose().name().contains("PRON")) {
            return true;
        }
        float currentHeight = player.getDimensions(player.getPose()).height();
        return currentHeight < 1.0F && !player.isSwimming() && !player.isFallFlying();
    }
}
