package org.cat.express.wyspiaexpress.client;

import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.client.gui.screen.ingame.LimitedInventoryScreen;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import org.cat.express.wyspiaexpress.client.block.FrameModel;
import net.minecraft.client.item.ModelPredicateProviderRegistry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.resource.ResourceType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.BsXinQin.kinswathe.KinsWatheItems;
import org.agmas.noellesroles.client.NoellesrolesClient;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.WyspiaExpressEntities;
import org.cat.express.wyspiaexpress.WyspiaExpressItems;
import org.cat.express.wyspiaexpress.WyspiaExpressRoles;
import org.cat.express.wyspiaexpress.client.guidebook.GuidebookDefinitions;
import org.cat.express.wyspiaexpress.client.guidebook.GuidebookSources;
import org.cat.express.wyspiaexpress.client.guidebook.WyspiaGuidebookScreen;
import org.cat.express.wyspiaexpress.client.items.ItemToolTip;
import org.cat.express.wyspiaexpress.client.items.ThrowablePreview;
import org.cat.express.wyspiaexpress.client.roles.NoTargetAbilityUtil;
import org.cat.express.wyspiaexpress.client.roles.TargetAbilityUtil;
import org.cat.express.wyspiaexpress.client.ui.InventoryAbilityPanel;
import org.cat.express.wyspiaexpress.client.ui.LiveSettingsScreen;
import org.cat.express.wyspiaexpress.client.ui.PlayerSettingsScreen;
import org.cat.express.wyspiaexpress.client.ui.ReadyTeleportScreen;
import org.cat.express.wyspiaexpress.client.ui.RoundCapHud;
import org.cat.express.wyspiaexpress.client.util.PlayerProfileUtil;
import org.cat.express.wyspiaexpress.client.ui.InventoryTrash;
import org.cat.express.wyspiaexpress.client.ui.SleepingHitbox;
import org.cat.express.wyspiaexpress.client.ui.FreshAirHighlights;
import org.cat.express.wyspiaexpress.client.ui.VentHighlights;
import org.cat.express.wyspiaexpress.components.roles.LoversComponent;
import org.cat.express.wyspiaexpress.mixin.generic.PlayerStaminaAccessor;
import org.cat.express.wyspiaexpress.packets.StaminaS2CPacket;
import org.cat.express.wyspiaexpress.packets.ReadyTeleportC2SPacket;
import org.cat.express.wyspiaexpress.packets.ResetAttackCooldownS2CPacket;
import org.cat.express.wyspiaexpress.packets.VersionCheckNetwork;
import org.cat.express.wyspiaexpress.util.VersionUtil;
import org.cat.express.wyspiaexpress.voicechat.LoversVoicePlugin;
import org.lwjgl.glfw.GLFW;

import java.util.concurrent.CompletableFuture;

public class WyspiaexpressClient implements ClientModInitializer {
    public static KeyBinding abilityBind;
    public static KeyBinding guidebookBind;
    public static PlayerBodyEntity TARGET_BODY = null;
    public static PlayerEntity TARGET_PLAYER = null;
    @Override
    public void onInitializeClient() {
        FrameModel.init();
        PlayerSettingsScreen.register();
        LiveSettingsScreen.register();
        PlayerProfileUtil.registerPronouns();
        InventoryTrash.register();
        registerGuidebook();
        registerInventoryFocus();
        ClientConfigSync.initialize();
        RoundCapHud.register();
        ClientPlayNetworking.registerGlobalReceiver(ReadyTeleportC2SPacket.Open.ID, (packet, context) ->
                context.client().setScreen(new ReadyTeleportScreen(packet.operator())));
        ClientPlayNetworking.registerGlobalReceiver(StaminaS2CPacket.ID, (packet, context) ->
                ((PlayerStaminaAccessor) context.player()).wyspiaexpress$setStamina(packet.ticks()));
        ClientPlayNetworking.registerGlobalReceiver(ResetAttackCooldownS2CPacket.ID, (packet, context) ->
                context.player().resetLastAttackedTicks());
        registerItemToolTips();
        ModelPredicateProviderRegistry.register(WyspiaExpressItems.LOVERS_PHONE,
                Identifier.of(WyspiaExpress.MOD_ID, "phone_active"), (stack, world, entity, seed) -> {
                    var player = MinecraftClient.getInstance().player;
                    if (player == null) return 0;
                    var group = LoversVoicePlugin.getClientGroup();
                    return group != null && LoversComponent.KEY.get(player.getWorld())
                            .isPhoneGroup(player.getUuid(), group.getId()) ? 1 : 0;
                });
        registerItemsBlood();
        registerAbilityKey();
        registerAbilityPacket();
        registerEntityRenderer();
        ThrowablePreview.register();
        SleepingHitbox.register();
        VentHighlights.register();
        FreshAirHighlights.register();
        ClientLoginNetworking.registerGlobalReceiver(
                VersionCheckNetwork.VERSION_QUERY_ID,
                (client, handler, buf, listenerAdder) -> {
                    String clientVersion = VersionUtil.getVersion();
                    PacketByteBuf reply = PacketByteBufs.create();
                    reply.writeString(clientVersion);
                    return CompletableFuture.completedFuture(reply);
                }
        );
        String forceCrawlVersion = VersionUtil.getForceCrawlVersion();
        if (!forceCrawlVersion.equals("UNKNOWN")) {
            ClientLoginNetworking.registerGlobalReceiver(
                    VersionCheckNetwork.VERSION_QUERY_FORCE_CRAWL_ID,
                    (client, handler, buf, listenerAdder) -> {
                        String clientVersion = VersionUtil.getForceCrawlVersion();
                        PacketByteBuf reply = PacketByteBufs.create();
                        reply.writeString(clientVersion);
                        return CompletableFuture.completedFuture(reply);
                    }
            );
        }
    }
    private static void registerInventoryFocus() {

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof LimitedInventoryScreen)) return;
            ScreenMouseEvents.beforeMouseClick(screen).register((current, x, y, button) -> {
                for (var child : current.children()) {
                    if (child instanceof InventoryAbilityPanel panel) panel.blurForClick(x, y);
                }
            });
        });
    }
    private static void registerGuidebook() {
        GuidebookSources.init();
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(GuidebookDefinitions.INSTANCE);
        guidebookBind = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.wyspiaexpress.guidebook",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F, "category.wathe.keybinds"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (guidebookBind.wasPressed()) {
                if (client.world != null && client.player != null && client.currentScreen == null) {
                    client.setScreen(new WyspiaGuidebookScreen());
                }
            }
        });
    }
    private static void registerEntityRenderer(){
            EntityRendererRegistry.register(WyspiaExpressEntities.GRENADE, FlyingItemEntityRenderer::new);
            EntityRendererRegistry.register(WyspiaExpressEntities.SMOKE_BOMB, FlyingItemEntityRenderer::new);
    }
    private static void registerItemToolTips(){
        ItemTooltipCallback.EVENT.register(((itemStack, tooltipContext, tooltipType, list) -> {
            ItemToolTip.addTooltip(WyspiaExpressItems.FAKE_REVOLVER, itemStack, list);
            ItemToolTip.addTooltip(WyspiaExpressItems.FUN_BOX, itemStack, list);
            ItemToolTip.addTooltip(WyspiaExpressItems.MEGAPHONE, itemStack, list);
            ItemToolTip.addTooltip(WyspiaExpressItems.OUTLAW_REVOLVER, itemStack, list);
            ItemToolTip.addTooltip(WyspiaExpressItems.VILLAIN_REVOLVER, itemStack, list);
            ItemToolTip.addTooltip(WyspiaExpressItems.RITUAL_DAGGER, itemStack, list);
            ItemToolTip.addTooltip(WyspiaExpressItems.TAPE, itemStack, list);
            ItemToolTip.addTooltip(WyspiaExpressItems.SENSE_DEAD, itemStack, list);
            ItemToolTip.addTooltip(WyspiaExpressItems.SMOKE_BOMB, itemStack, list);
            ItemToolTip.addWrenchCooldowns(itemStack, list);
        }));
        var finalTooltips = Identifier.of(WyspiaExpress.MOD_ID, "final_tooltips");
        ItemTooltipCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, finalTooltips);
        ItemTooltipCallback.EVENT.register(finalTooltips, (stack, context, type, lines) -> {
            ItemToolTip.updateCooldownTip(stack, lines);
            if (ItemToolTip.canSeePoisonedItem(stack)) {
                lines.add(Text.translatable("tip.wyspiaexpress.items.poisoned").formatted(Formatting.GREEN));
            }
            ItemToolTip.addHandVisibilityTip(stack, lines);
        });
    }
    private static void registerAbilityKey(){
        if (FabricLoader.getInstance().isModLoaded("noellesroles")) {
            if (abilityBind == null) ClientTickEvents.START_CLIENT_TICK.register(client -> {
                abilityBind = NoellesrolesClient.abilityBind;
            });
        } else if (!FabricLoader.getInstance().isModLoaded("noellesroles") && FabricLoader.getInstance().isModLoaded("starexpress")) {
            abilityBind = KeyBindingHelper.registerKeyBinding(new KeyBinding("key." + WyspiaExpress.MOD_ID + ".ability", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "category.wathe.keybinds"));
        } else {
            abilityBind = KeyBindingHelper.registerKeyBinding(new KeyBinding("key." + WyspiaExpress.MOD_ID + ".ability", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.wathe.keybinds"));
        }
    }
    private static void registerAbilityPacket(){
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (abilityBind == null) return;
            if (abilityBind.isPressed()) {
                GameWorldComponent gameWorld = GameWorldComponent.KEY.get(MinecraftClient.getInstance().player.getWorld());
                Role role = gameWorld.getRole(client.player);
                if(role == null) return;
                if(role == WyspiaExpressRoles.LICH){
                    TargetAbilityUtil.sendLichPacket(client);
                }
                if(role == WyspiaExpressRoles.CULT_LEADER){
                    TargetAbilityUtil.sendCultLeaderPacket(client);
                }
                if(NoTargetAbilityUtil.isValid(role)){
                    NoTargetAbilityUtil.sendPacket(client);
                }
            }
        });
    }
    private static void registerItemsBlood(){
        wathe_blood.Weapons.addWeapon(WyspiaExpressItems.OUTLAW_REVOLVER, 3.0F, 1.0F, 9, 12, new Vec3d(0.5F, 0.5F, 0.5F));
        wathe_blood.Weapons.addWeapon(WyspiaExpressItems.VILLAIN_REVOLVER, 3.0F, 1.0F, 9, 12, new Vec3d(0.5F, 0.5F, 0.5F));
        wathe_blood.Weapons.addWeapon(KinsWatheItems.HUNTING_KNIFE, 1.0F, 0.3, 7, 8, new Vec3d(0.3, 0.3, 0.3));
    }
}
