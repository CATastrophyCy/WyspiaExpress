package org.cat.express.wyspiaexpress;

import dev.doctor4t.wathe.api.event.AllowPlayerPunching;
import dev.doctor4t.wathe.api.event.ShouldDropOnDeath;
import dev.doctor4t.wathe.index.WatheItems;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.BsXinQin.kinswathe.KinsWatheItems;
import org.agmas.noellesroles.ModItems;
import org.cat.express.wyspiaexpress.config.ItemsConfig;
import org.cat.express.wyspiaexpress.config.ItemsConfig.ItemBasicConfig;
import org.cat.express.wyspiaexpress.config.ItemConfig;
import org.cat.express.wyspiaexpress.items.*;
import org.cat.express.wyspiaexpress.shop.ShopUtil;
import org.cat.express.wyspiaexpress.util.ItemUtil;

import java.util.HashMap;
import java.util.List;

public class WyspiaExpressItems {

    public static final HashMap<Item, ItemBasicConfig> ITEMS_BASIC_CONFIG = new HashMap<>();

    public static void init(){
        registerItemConfig();

        registerItems();
        registerEvents();
    }

    public static final Item LOVERS_PHONE = registerItem(new LoversPhoneItem(new Item.Settings().maxCount(1)), "lovers_phone");
    public static final Item FAKE_REVOLVER = registerItem(new FakeRevolverItem(new Item.Settings().maxCount(1)), "fake_revolver");
    public static final Item FUN_BOX = registerItem( new Item(new Item.Settings()), "fun_box");
    public static final Item SENSE_DEAD = registerItem( new Item(new Item.Settings()), "sense_dead");
    public static final Item TP_OP = registerItem(new TpReadyItem(new Item.Settings().maxCount(1)), "tp_op");
    public static final Item TP_READY = registerItem(new TpReadyItem(new Item.Settings().maxCount(1)), "tp_ready");
    public static final Item MEGAPHONE = registerItem(new MegaphoneItem(new Item.Settings().maxCount(4)), "megaphone");
    public static final Item OUTLAW_REVOLVER = registerItem(new OutlawRevolverItem(new Item.Settings().maxCount(1)), "outlaw_revolver");
    public static final Item VILLAIN_REVOLVER = registerItem(new VillainRevolverItem(new Item.Settings().maxCount(1)), "villain_revolver");
    public static final Item RITUAL_DAGGER = registerItem(new RitualDaggerItem(new Item.Settings().maxCount(1)), "ritual_dagger");
    public static final Item TAPE = registerItem(new TapeItem(new Item.Settings().maxCount(4)), "tape");
    public static final Item SMOKE_BOMB = registerItem(new SmokeBombItem(new Item.Settings().maxCount(1)), "smoke_bomb");
    public static final Item COOLDOWN_REFRESHER = registerItem(new Item(new Item.Settings().maxCount(1)) {
        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (user instanceof ServerPlayerEntity player) ShopUtil.refreshAllCooldowns(player);
            return TypedActionResult.success(stack, world.isClient());
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            tooltip.add(Text.translatable("item.wyspiaexpress.cooldown_refresher.tooltip"));
        }
    }, "cooldown_refresher");
    public static void registerItemConfig(){
        // custom items
        ITEMS_BASIC_CONFIG.put(LOVERS_PHONE, WyspiaExpress.ITEMS_CONFIG.itemConfig.loversPhoneConfig.basic);
        ITEMS_BASIC_CONFIG.put(FAKE_REVOLVER, WyspiaExpress.ITEMS_CONFIG.itemConfig.fakeRevolverConfig.basic);
        ITEMS_BASIC_CONFIG.put(MEGAPHONE, WyspiaExpress.ITEMS_CONFIG.itemConfig.megaphoneConfig.basic);
        ITEMS_BASIC_CONFIG.put(OUTLAW_REVOLVER, WyspiaExpress.ITEMS_CONFIG.itemConfig.outlawRevolverConfig.basic);
        ITEMS_BASIC_CONFIG.put(VILLAIN_REVOLVER, WyspiaExpress.ITEMS_CONFIG.itemConfig.villainRevolverConfig.basic);
        ITEMS_BASIC_CONFIG.put(TAPE, WyspiaExpress.ITEMS_CONFIG.itemConfig.tapeConfig.basic);
        ITEMS_BASIC_CONFIG.put(RITUAL_DAGGER, WyspiaExpress.ITEMS_CONFIG.itemConfig.ritualDaggerConfig.basic);
        ITEMS_BASIC_CONFIG.put(SMOKE_BOMB, WyspiaExpress.ITEMS_CONFIG.itemConfig.smokeBombConfig.basic);
        // wathe
        ITEMS_BASIC_CONFIG.put(WatheItems.REVOLVER, WyspiaExpress.ITEMS_CONFIG.itemConfig.revolverConfig.basic);
        ITEMS_BASIC_CONFIG.put(WatheItems.KNIFE, WyspiaExpress.ITEMS_CONFIG.itemConfig.knifeConfig.basic);
        ITEMS_BASIC_CONFIG.put(WatheItems.LOCKPICK, WyspiaExpress.ITEMS_CONFIG.itemConfig.lockPickConfig.basic);
        ITEMS_BASIC_CONFIG.put(WatheItems.BODY_BAG, WyspiaExpress.ITEMS_CONFIG.itemConfig.bodyBagConfig.basic);
        ITEMS_BASIC_CONFIG.put(WatheItems.GRENADE, WyspiaExpress.ITEMS_CONFIG.itemConfig.grenadeConfig.basic);
        ITEMS_BASIC_CONFIG.put(WatheItems.DERRINGER, WyspiaExpress.ITEMS_CONFIG.itemConfig.derringerConfig.basic);

        // noelles roles
        ITEMS_BASIC_CONFIG.put(ModItems.FAKE_KNIFE, WyspiaExpress.ITEMS_CONFIG.itemConfig.fakeKnifeConfig.basic);

        // kin's wathe
        ITEMS_BASIC_CONFIG.put(KinsWatheItems.PHONE, WyspiaExpress.ITEMS_CONFIG.itemConfig.phoneConfig.basic);
        ITEMS_BASIC_CONFIG.put(KinsWatheItems.HUNTING_KNIFE, WyspiaExpress.ITEMS_CONFIG.itemConfig.huntingKnifeConfig.basic);
        ITEMS_BASIC_CONFIG.put(KinsWatheItems.POISON_INJECTOR, WyspiaExpress.ITEMS_CONFIG.itemConfig.poisonInjectorConfig.basic);
        ITEMS_BASIC_CONFIG.put(KinsWatheItems.BLOWGUN, WyspiaExpress.ITEMS_CONFIG.itemConfig.blowgunConfig.basic);
        ITEMS_BASIC_CONFIG.put(KinsWatheItems.KNOCKOUT_DRUG, WyspiaExpress.ITEMS_CONFIG.itemConfig.knockoutDrugConfig.basic);
        ITEMS_BASIC_CONFIG.put(KinsWatheItems.CAPTURE_DEVICE, WyspiaExpress.ITEMS_CONFIG.itemConfig.captureDeviceConfig.basic);
        ITEMS_BASIC_CONFIG.put(KinsWatheItems.PAN, WyspiaExpress.ITEMS_CONFIG.itemConfig.panConfig.basic);
        ITEMS_BASIC_CONFIG.put(KinsWatheItems.PILL, WyspiaExpress.ITEMS_CONFIG.itemConfig.pillConfig.basic);
        ITEMS_BASIC_CONFIG.put(KinsWatheItems.SULFURIC_ACID_BARREL, WyspiaExpress.ITEMS_CONFIG.itemConfig.acidBarrelConfig.basic);
        ITEMS_BASIC_CONFIG.put(KinsWatheItems.MEDICAL_KIT, WyspiaExpress.ITEMS_CONFIG.itemConfig.medicalKitConfig.basic);
        ITEMS_BASIC_CONFIG.put(KinsWatheItems.WRENCH, WyspiaExpress.ITEMS_CONFIG.itemConfig.wrenchConfig.basic);

    }

    public static void registerItems(){
        registerItemsCooldown();
        // registerItemGroups
        registerItemGroup(LOVERS_PHONE, WatheItems.EQUIPMENT_GROUP);
        registerItemGroup(FAKE_REVOLVER, WatheItems.EQUIPMENT_GROUP);
        registerItemGroup(MEGAPHONE, WatheItems.EQUIPMENT_GROUP);
        registerItemGroup(OUTLAW_REVOLVER, WatheItems.EQUIPMENT_GROUP);
        registerItemGroup(VILLAIN_REVOLVER, WatheItems.EQUIPMENT_GROUP);
        registerItemGroup(RITUAL_DAGGER, WatheItems.EQUIPMENT_GROUP);
        registerItemGroup(TAPE, WatheItems.EQUIPMENT_GROUP);
        registerItemGroup(SMOKE_BOMB, WatheItems.EQUIPMENT_GROUP);
        registerItemGroup(COOLDOWN_REFRESHER, WatheItems.EQUIPMENT_GROUP);
    }
    public static Item registerItem(Item item, String id) {
        Identifier itemID = Identifier.of(WyspiaExpress.MOD_ID, id);

        return Registry.register(Registries.ITEM, itemID, item);
    }

    public static void registerItemGroup(Item item, RegistryKey<ItemGroup> itemGroup){
        ItemGroupEvents.modifyEntriesEvent(itemGroup).register( entries -> {
            entries.add(item);
        });
    }
    public static void registerEvents(){
        registerPunchEvent();
        registerDropEvent();
    }
    public static void registerPunchEvent(){
        AllowPlayerPunching.EVENT.register(((playerEntity, playerEntity1) -> {
            Item item = playerEntity.getMainHandStack().getItem();
            var config = ITEMS_BASIC_CONFIG.get(item);
            return config != null && config.canPunchPlayers();
        }));
    }
    public static void registerDropEvent(){
        ShouldDropOnDeath.EVENT.register(((itemStack, identifier) -> {
            var config = ITEMS_BASIC_CONFIG.get(itemStack.getItem());
            return config != null && config.dropOnDeath();
        }));
    }

    public static void registerItemsCooldown() {
        ItemUtil.refreshConfiguredCooldowns();
    }
}
