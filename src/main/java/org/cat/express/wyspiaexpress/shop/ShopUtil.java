package org.cat.express.wyspiaexpress.shop;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.index.WatheItems;
import dev.doctor4t.wathe.index.WatheSounds;
import dev.doctor4t.wathe.util.ShopEntry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import org.BsXinQin.kinswathe.KinsWatheItems;
import org.BsXinQin.kinswathe.component.AbilityPlayerComponent;
import org.BsXinQin.kinswathe.component.PlayerEffectComponent;
import org.BsXinQin.kinswathe.roles.technician.TechnicianComponent;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.morphling.MorphlingPlayerComponent;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.WyspiaExpressItems;
import org.cat.express.wyspiaexpress.components.AbilityCooldownComponent;
import org.cat.express.wyspiaexpress.components.GuesserComponent;
import org.cat.express.wyspiaexpress.components.PlayerSenseDeadComponent;
import org.cat.express.wyspiaexpress.config.ShopConfig;
import org.cat.express.wyspiaexpress.util.ItemUtil;
import org.jetbrains.annotations.NotNull;

import java.awt.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ShopUtil {
    public static final List<Item> FUN_BOX_RARE_POOL = new ArrayList<>();
    public static final List<Item> FUN_BOX_NORMAL_POOL = new ArrayList<>();

    public static void giveStartingGold(PlayerEntity player, GameWorldComponent game) {
        var gold = WyspiaExpress.RULES_CONFIG.gold;
        if (game.canUseKillerFeatures(player)) setCoin(player, gold.killerStartingGold());
        else if (game.isInnocent(player)) setCoin(player, gold.civilianStartingGold());
        else setCoin(player, gold.neutralStartingGold());
    }

    public static void addCoin(@NotNull PlayerEntity player, int amount) {
        PlayerShopComponent playerShopComponent = PlayerShopComponent.KEY.get(player);
        playerShopComponent.addToBalance(amount);
    }
    public static void setCoin(@NotNull PlayerEntity player, int amount) {
        PlayerShopComponent playerShopComponent = PlayerShopComponent.KEY.get(player);
        playerShopComponent.setBalance(amount);
    }
    public static void refreshAllCooldowns(@NotNull ServerPlayerEntity player) {
        var itemCooldowns = player.getItemCooldownManager();
        for (Item item : ItemUtil.configuredCooldowns().keySet()) {
            itemCooldowns.set(item, GameConstants.getInTicks(0,0));
        }
        itemCooldowns.remove(KinsWatheItems.WRENCH);

        AbilityCooldownComponent.KEY.get(player).reset();
        GuesserComponent.KEY.get(player).reset();
        AbilityPlayerComponent.KEY.get(player).reset(); // Kin's Wathe
        org.agmas.noellesroles.AbilityPlayerComponent.KEY.get(player).reset();
        var morph = MorphlingPlayerComponent.KEY.get(player);
        if (morph.getMorphTicks() < 0) morph.setMorphTicks(0);
        org.aussiebox.starexpress.cca.AbilityComponent.KEY.get(player).reset();
        var stupidExpress = pro.fazeclan.river.stupid_express.cca.AbilityCooldownComponent.KEY.get(player);
        stupidExpress.setCooldown(0);
        stupidExpress.sync();

    }

    public static boolean handlePurchase(@NotNull PlayerEntity player, int balance, @NotNull Item item, int price) {
        if (balance >= price && !player.getItemCooldownManager().isCoolingDown(item)) {
            giveItem(player, item);
            if (player instanceof ServerPlayerEntity serverPlayer) {
                serverPlayer.networkHandler.sendPacket(new PlaySoundS2CPacket(Registries.SOUND_EVENT.getEntry(WatheSounds.UI_SHOP_BUY), SoundCategory.PLAYERS, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(), 1.0F, 0.9F + player.getRandom().nextFloat() * 0.2F, serverPlayer.getRandom().nextLong()));
            }

            return true;
        } else {
            player.sendMessage(Text.translatable("shop.purchase_failed").withColor(11141120), true);
            if (player instanceof ServerPlayerEntity serverPlayer) {
                serverPlayer.networkHandler.sendPacket(new PlaySoundS2CPacket(Registries.SOUND_EVENT.getEntry(WatheSounds.UI_SHOP_BUY_FAIL), SoundCategory.PLAYERS, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(), 1.0F, 0.9F + player.getRandom().nextFloat() * 0.2F, serverPlayer.getRandom().nextLong()));
            }

            return false;
        }
    }

    private static void openFunBox(@NotNull PlayerEntity player){
        if(FUN_BOX_RARE_POOL.isEmpty() || FUN_BOX_NORMAL_POOL.isEmpty()){
            initFunBoxPool();
        }
        var random = player.getRandom();
        if(random.nextDouble() < WyspiaExpress.ROLES_CONFIG.roleConfig.gamblerConfig.missChance()) {
            addCoin(player, WyspiaExpress.ROLES_CONFIG.roleConfig.gamblerConfig.missCompensationCoin());
            return; // loss the gamble
        }
        if( random.nextDouble() < WyspiaExpress.ROLES_CONFIG.roleConfig.gamblerConfig.goodPoolChance()){
            PlayerInventory inv = player.getInventory();
            Set<Item> hotbarItems = new HashSet<>();
            // Collect unique items from hotbar (slots 0-8)
            for (int i = 0; i < PlayerInventory.getHotbarSize(); i++) {
                ItemStack stack = inv.getStack(i);
                if (!stack.isEmpty()) {
                    hotbarItems.add(stack.getItem());
                }
            }
            // don't give item that they already have
            List<Item> filtered = FUN_BOX_RARE_POOL.stream()
                    .filter(item -> !hotbarItems.contains(item))
                    .toList();
            if(!filtered.isEmpty()) {
                giveItem(player, filtered.get(random.nextInt(filtered.size())));
                return;
            }
        }
        // bad pool
        Item item = FUN_BOX_NORMAL_POOL.get(random.nextInt(FUN_BOX_NORMAL_POOL.size()));
        giveItem(player, item);
    }

    private static void initFunBoxPool(){
        if(FUN_BOX_RARE_POOL.isEmpty()) {
            List<EnumShopEntry> items = WyspiaExpress.ROLES_CONFIG.roleConfig.gamblerConfig.goodPool();
            for (EnumShopEntry entry : items) {
                Item item = ShopUtil.fromEnumShopEntry(entry);
                FUN_BOX_RARE_POOL.add(item);
            }
        }
        if(FUN_BOX_NORMAL_POOL.isEmpty()) {
            List<EnumShopEntry> items = WyspiaExpress.ROLES_CONFIG.roleConfig.gamblerConfig.badPool();
            for (EnumShopEntry entry : items) {
                Item item = ShopUtil.fromEnumShopEntry(entry);
                FUN_BOX_NORMAL_POOL.add(item);
            }
        }
    }
    public static void handlePotionRefresh(PlayerEntity player) {
        player.getItemCooldownManager().set(KinsWatheItems.ICON_POTION_EFFECT_REFRESH,
                GameConstants.ITEM_COOLDOWNS.get(KinsWatheItems.ICON_POTION_EFFECT_REFRESH));
        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(player.getWorld());
        for(ServerPlayerEntity serverPlayer : player.getServer().getPlayerManager().getPlayerList()) {
            if (serverPlayer != null && gameWorld.canUseKillerFeatures(serverPlayer)) {
                PlayerEffectComponent playerEffect = PlayerEffectComponent.KEY.get(serverPlayer);
                serverPlayer.sendMessage(Text.translatable("tip.kinswathe.hacker.potion_effect_refresh").withColor(Color.YELLOW.getRGB()), true);
                serverPlayer.playSoundToPlayer(SoundEvents.ENTITY_ALLAY_ITEM_GIVEN, SoundCategory.PLAYERS, 1.0F, 1.0F);

                for(StatusEffectInstance effect : serverPlayer.getStatusEffects()) {
                    var types =  effect.getEffectType();
                    if (! types.equals(StatusEffects.INVISIBILITY) && ! types.equals(StatusEffects.NIGHT_VISION)) {
                        serverPlayer.removeStatusEffect(effect.getEffectType());
                    }
                }
                playerEffect.reset();
            }
        }
    }
    public static void refreshWeaponCooldown(@NotNull PlayerEntity player) {
        player.getItemCooldownManager().set(KinsWatheItems.ICON_WEAPON_COOLDOWN_REFRESH, GameConstants.ITEM_COOLDOWNS.get(KinsWatheItems.ICON_WEAPON_COOLDOWN_REFRESH));
        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(player.getWorld());

        for(ServerPlayerEntity serverPlayer : player.getServer().getPlayerManager().getPlayerList()) {
            if (serverPlayer != null && gameWorld.canUseKillerFeatures(serverPlayer)) {
                var itemCooldown = serverPlayer.getItemCooldownManager();
                serverPlayer.sendMessage(Text.translatable("tip.kinswathe.hacker.weapon_cooldown_refresh").withColor(Color.RED.getRGB()), true);
                serverPlayer.playSoundToPlayer(SoundEvents.BLOCK_GRINDSTONE_USE, SoundCategory.PLAYERS, 1.0F, 1.0F);
                itemCooldown.set(KinsWatheItems.BLOWGUN, GameConstants.getInTicks(0, 0));
                itemCooldown.set(KinsWatheItems.HUNTING_KNIFE, GameConstants.getInTicks(0, 0));
                itemCooldown.set(KinsWatheItems.POISON_INJECTOR, GameConstants.getInTicks(0, 0));
                itemCooldown.set(WatheItems.KNIFE, GameConstants.getInTicks(0, 0));
                itemCooldown.set(WatheItems.REVOLVER, GameConstants.getInTicks(0, 0));
                itemCooldown.set(WyspiaExpressItems.VILLAIN_REVOLVER, GameConstants.getInTicks(0, 0));
                itemCooldown.set(WatheItems.GRENADE, GameConstants.getInTicks(0, 0));
                itemCooldown.set(WyspiaExpressItems.OUTLAW_REVOLVER, GameConstants.getInTicks(0, 0));
                itemCooldown.set(WyspiaExpressItems.FAKE_REVOLVER, GameConstants.getInTicks(0, 0));
                itemCooldown.set(WyspiaExpressItems.TAPE, GameConstants.getInTicks(0, 0));
            }
        }

    }

    public static void refreshAbilityCooldown(@NotNull PlayerEntity player) {
        player.getItemCooldownManager().set(KinsWatheItems.ICON_ABILITY_COOLDOWN_REFRESH, GameConstants.ITEM_COOLDOWNS.get(KinsWatheItems.ICON_ABILITY_COOLDOWN_REFRESH));
        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(player.getWorld());

        for(ServerPlayerEntity serverPlayer : player.getServer().getPlayerManager().getPlayerList()) {
            if (serverPlayer != null && gameWorld.canUseKillerFeatures(serverPlayer)) {
                AbilityPlayerComponent kinswatheAbility = AbilityPlayerComponent.KEY.get(serverPlayer);
                AbilityCooldownComponent abilityCooldown = AbilityCooldownComponent.KEY.get(serverPlayer);
                serverPlayer.sendMessage(Text.translatable("tip.kinswathe.hacker.ability_cooldown_refresh").withColor(Color.GREEN.getRGB()), true);
                serverPlayer.playSoundToPlayer(SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, SoundCategory.PLAYERS, 1.0F, 1.0F);
                serverPlayer.getItemCooldownManager().set(WatheItems.PSYCHO_MODE, 0);
                kinswatheAbility.setAbilityCooldown(0);
                abilityCooldown.setAbilityCooldown(0);
            }
        }

    }
    public static ShopEntry fromShopEntryConfig(ShopConfig.ShopEntryConfig entry) {
        return new ShopEntry(fromEnumShopEntry(entry.item).getDefaultStack(), entry.price, entry.type);
    }
    private static void giveItem(@NotNull PlayerEntity player, Item item){
        if(item.equals(WatheItems.NOTE)){
            player.giveItemStack(new ItemStack(WatheItems.NOTE, 2));
        } else if (item == WatheItems.BLACKOUT) {
            PlayerShopComponent.useBlackout(player);
        } else if (item == WatheItems.PSYCHO_MODE) {
            PlayerShopComponent.usePsychoMode(player);
        } else if (item == KinsWatheItems.ICON_WEAPON_COOLDOWN_REFRESH) {
            refreshWeaponCooldown(player);
        } else if (item == KinsWatheItems.ICON_ABILITY_COOLDOWN_REFRESH) {
            refreshAbilityCooldown(player);
        } else if (item == KinsWatheItems.ICON_POTION_EFFECT_REFRESH) {
            handlePotionRefresh(player);
        } else if (item == KinsWatheItems.ICON_POWER_RESTORATION) {
            TechnicianComponent.stopBlackout(player);
        } else if (item == WyspiaExpressItems.FUN_BOX) {
            openFunBox(player);
        } else if (item == WyspiaExpressItems.SENSE_DEAD) {
            PlayerSenseDeadComponent senseDeadComponent = PlayerSenseDeadComponent.KEY.get(player);
            senseDeadComponent.addDuration(GameConstants.getInTicks(0,WyspiaExpress.ITEMS_CONFIG.itemConfig.senseDeadConfig.duration()));
            ItemUtil.setItemCooldown(player, item, null);
        } else {
            player.giveItemStack(item.getDefaultStack());
        }
    }
    // Return the corresponding ItemStack via getDefaultStack, which creates a new instance
    public static Item fromEnumShopEntry(EnumShopEntry entry ){
        Item item = null;
        switch(entry){
            // Base Wathe items
            case KNIFE:
                item = WatheItems.KNIFE;
                break;
            case REVOLVER:
                item = WatheItems.REVOLVER;
                break;
            case GRENADE:
                item = WatheItems.GRENADE;
                break;
            case PSYCHO_MODE:
                item = WatheItems.PSYCHO_MODE;
                break;
            case POISON_VIAL:
                item = WatheItems.POISON_VIAL;
                break;
            case SCORPION:
                item = WatheItems.SCORPION;
                break;
            case FIRECRACKER:
                item = WatheItems.FIRECRACKER;
                break;
            case LOCKPICK:
                item = WatheItems.LOCKPICK;
                break;
            case CROWBAR:
                item = WatheItems.CROWBAR;
                break;
            case BODY_BAG:
                item = WatheItems.BODY_BAG;
                break;
            case BLACKOUT:
                item = WatheItems.BLACKOUT;
                break;
            case NOTE:
                item = WatheItems.NOTE;
                break;
            case TAPE:
                item =  WyspiaExpressItems.TAPE;
                break;
            // Noelle's Roles
            case FAKE_KNIFE:
                item =  ModItems.FAKE_KNIFE;
                break;
            case DELUSION_VIAL:
                item =  ModItems.DELUSION_VIAL;
                break;
            case DEFENSE_VIAL:
                item =  ModItems.DEFENSE_VIAL;
                break;
            case ROLE_MINE:
                item = ModItems.ROLE_MINE;
                break;
            case MASTER_KEY:
                item = ModItems.MASTER_KEY;
                break;
            case FAKE_REVOLVER:
                item = WyspiaExpressItems.FAKE_REVOLVER;
                break;
            // Kin's Wathe
            case PAN:
                item = KinsWatheItems.PAN;
                break;
            case COOKED_PORKCHOP:
                item = Items.COOKED_PORKCHOP;
                break;
            case COOKED_CHIKEN:
                item = Items.COOKED_CHICKEN;
                break;
            case COOKED_BEEF:
                item = Items.COOKED_BEEF;
                break;
            case PILL:
                item = KinsWatheItems.PILL;
                break;
            case MEDICAL_KIT:
                item = KinsWatheItems.MEDICAL_KIT;
                break;
            case ACID_BARREL:
                item = KinsWatheItems.SULFURIC_ACID_BARREL;
                break;
            case HUNTING_KNIFE:
                item = KinsWatheItems.HUNTING_KNIFE;
                break;
            case KNOCKOUT_DRUG:
                item = KinsWatheItems.KNOCKOUT_DRUG;
                break;
            case DREAM_IMPRINT:
                item = KinsWatheItems.DREAM_IMPRINT;
                break;
            case BLOWGUN:
                item = KinsWatheItems.BLOWGUN;
                break;
            case POISON_INJECTOR:
                item = KinsWatheItems.POISON_INJECTOR;
                break;
            case WRENCH:
                item = KinsWatheItems.WRENCH;
                break;
            case CAPTURE_DEVICE:
                item = KinsWatheItems.CAPTURE_DEVICE;
                break;
            case ICON_POWER_RESTORATION:
                item = KinsWatheItems.ICON_POWER_RESTORATION;
                break;
            case ICON_WEAPON_COOLDOWN_REFRESH:
                item = KinsWatheItems.ICON_WEAPON_COOLDOWN_REFRESH;
                break;
            case ICON_ABILITY_COOLDOWN_REFRESH:
                item = KinsWatheItems.ICON_ABILITY_COOLDOWN_REFRESH;
                break;
            case ICON_POTION_EFFECT_REFRESH:
                item = KinsWatheItems.ICON_POTION_EFFECT_REFRESH;
                break;
            // customs
            case FUN_BOX:
                item = WyspiaExpressItems.FUN_BOX;
                break;
            case MEGAPHONE:
                item = WyspiaExpressItems.MEGAPHONE;
                break;
            case OUTLAW_REVOLVER:
                item = WyspiaExpressItems.OUTLAW_REVOLVER;
                break;
            case VILLAIN_REVOLVER:
                item = WyspiaExpressItems.VILLAIN_REVOLVER;
                break;
            case RITUAL_DAGGER:
                item = WyspiaExpressItems.RITUAL_DAGGER;
                break;
            case SENSE_DEAD:
                item = WyspiaExpressItems.SENSE_DEAD;
                break;
            case SMOKE_BOMB:
                item = WyspiaExpressItems.SMOKE_BOMB;
                break;
            default:
        }
        return item;
    }
}
