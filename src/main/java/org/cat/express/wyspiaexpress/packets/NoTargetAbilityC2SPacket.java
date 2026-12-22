package org.cat.express.wyspiaexpress.packets;

import org.cat.express.wyspiaexpress.components.roles.LoversComponent;
import org.cat.express.wyspiaexpress.components.roles.HitmanComponent;
import org.agmas.noellesroles.Noellesroles;
import org.agmas.noellesroles.morphling.MorphlingPlayerComponent;
import de.maxhenkel.voicechat.api.Group;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.compat.TrainVoicePlugin;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.index.WatheItems;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import org.BsXinQin.kinswathe.KinsWathe;
import org.BsXinQin.kinswathe.component.PlayerEffectComponent;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.WyspiaExpressItems;
import org.cat.express.wyspiaexpress.WyspiaExpressRoles;
import org.cat.express.wyspiaexpress.WyspiaExpressSounds;
import org.cat.express.wyspiaexpress.components.AbilityCooldownComponent;
import org.cat.express.wyspiaexpress.components.PlayerHearDeadComponent;
import org.cat.express.wyspiaexpress.shop.ShopUtil;
import org.cat.express.wyspiaexpress.voicechat.SpectatorVoiceService;
import org.jetbrains.annotations.NotNull;

public record NoTargetAbilityC2SPacket() implements CustomPayload {

    public static boolean TOGGLE = false; // only for spectator voiechat

    public static final Identifier ABILITY_PAYLOAD_ID = Identifier.of(KinsWathe.MOD_ID, "ability_no_target");
    public static final Id<NoTargetAbilityC2SPacket> ID = new Id<>(ABILITY_PAYLOAD_ID);
    public static final PacketCodec<RegistryByteBuf, NoTargetAbilityC2SPacket> CODEC;
    static {CODEC = PacketCodec.of(NoTargetAbilityC2SPacket::write, NoTargetAbilityC2SPacket::read);}
    public void write(PacketByteBuf buf) {}
    public static NoTargetAbilityC2SPacket read(PacketByteBuf buf) {
        return new NoTargetAbilityC2SPacket();
    }
    public @NotNull Id<? extends @NotNull CustomPayload> getId() {return ID;}
    public static void register(){
        PayloadTypeRegistry.playC2S().register(ID, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ID, NoTargetAbilityC2SPacket::handle);
    }
    public static void handle(@NotNull NoTargetAbilityC2SPacket payload, @NotNull ServerPlayNetworking.Context context) {
        ServerPlayerEntity player = context.player();
        context.server().execute(() -> {
            GameWorldComponent gameWorldComponent = GameWorldComponent.KEY.get(player.getWorld());
            if (gameWorldComponent.isRole(player, Noellesroles.MORPHLING)) {
                MorphlingPlayerComponent morph = MorphlingPlayerComponent.KEY.get(player);
                if (gameWorldComponent.isRunning() && GameFunctions.isPlayerAliveAndSurvival(player)
                        && morph.getMorphTicks() > 0) {
                    morph.stopMorph();
                    morph.sync();
                }
                return;
            }
            AbilityCooldownComponent abilityPlayerComponent = AbilityCooldownComponent.KEY.get(player);
            if (GameFunctions.isPlayerAliveAndSurvival(player) && !abilityPlayerComponent.isCooldown()){
                if (gameWorldComponent.isRole(player, WyspiaExpressRoles.HITMAN))
                    HitmanComponent.KEY.get(player).rerollTarget(abilityPlayerComponent);

                if (LoversComponent.isLover(gameWorldComponent.getRole(player)))
                    LoversComponent.KEY.get(player.getWorld()).teleport(player);

                if(gameWorldComponent.isRole(player, WyspiaExpressRoles.OUTLAW))
                    handleOutlaw(player, gameWorldComponent, abilityPlayerComponent);
                if(gameWorldComponent.isRole(player, WyspiaExpressRoles.EDDIE_WAFFLES))
                    handleEddieWaffles(player, gameWorldComponent, abilityPlayerComponent);
            }
        });
    }
    public static void handleOutlaw(@NotNull ServerPlayerEntity player, GameWorldComponent gameWorldComponent, AbilityCooldownComponent abilityPlayerComponent) {
        PlayerShopComponent playerShop = PlayerShopComponent.KEY.get(player);
        if (playerShop.balance < WyspiaExpress.ROLES_CONFIG.roleConfig.outlawConfig.cost()) return;
        ShopUtil.addCoin(player, -WyspiaExpress.ROLES_CONFIG.roleConfig.outlawConfig.cost());
        PlayerEffectComponent.KEY.get(player).setStunTicks(WyspiaExpress.ROLES_CONFIG.roleConfig.outlawConfig.selfStunDuration());
        player.getItemCooldownManager().set(WyspiaExpressItems.OUTLAW_REVOLVER, 0);
        player.getItemCooldownManager().set(WyspiaExpressItems.FAKE_REVOLVER, 0);
        player.getItemCooldownManager().set(WatheItems.REVOLVER, 0);
        player.getItemCooldownManager().set(WyspiaExpressItems.VILLAIN_REVOLVER, 0);
        player.getItemCooldownManager().set(WatheItems.DERRINGER, 0);
        if( WyspiaExpress.ROLES_CONFIG.roleConfig.outlawConfig.enableAbilitySound()) {
            player.getWorld().playSound(player, player.getX(), player.getY(), player.getZ(), WyspiaExpressSounds.ITEM_ABILITY_OUTLAW, SoundCategory.PLAYERS,
                    WyspiaExpress.ROLES_CONFIG.roleConfig.outlawConfig.volume(), 1.0F);
        }
        player.playSoundToPlayer(WyspiaExpressSounds.ITEM_ABILITY_OUTLAW, SoundCategory.PLAYERS, WyspiaExpress.ROLES_CONFIG.roleConfig.outlawConfig.volume(), 1.0f);
        abilityPlayerComponent.setAbilityCooldown(WyspiaExpress.ROLES_CONFIG.roleConfig.outlawConfig.cooldown());

    }
    public static void handleEddieWaffles(@NotNull ServerPlayerEntity player, GameWorldComponent gameWorldComponent, AbilityCooldownComponent abilityPlayerComponent){

        if(WyspiaExpress.ROLES_CONFIG.roleConfig.eddieWafflesConfig.useSpectatorVoicechat()){

            abilityPlayerComponent.setAbilityCooldown(WyspiaExpress.ROLES_CONFIG.roleConfig.eddieWafflesConfig.cooldown());
            VoicechatServerApi api = TrainVoicePlugin.SERVER_API;
            if(api == null) return;
            VoicechatConnection connection = api.getConnectionOf(player.getUuid());
            if (connection == null) return;
            if(TOGGLE) {
                TOGGLE = false;
                connection.setGroup(null);
            }
            else{
                TOGGLE = true;
                Group targetGroup = SpectatorVoiceService.getOrCreateGroup(5);
                if (targetGroup == null) return;
                connection.setGroup(targetGroup);
            }
        }
        else {
            PlayerHearDeadComponent component = PlayerHearDeadComponent.KEY.get(player);
            component.toggle();
            abilityPlayerComponent.setAbilityCooldown(WyspiaExpress.ROLES_CONFIG.roleConfig.eddieWafflesConfig.cooldown());
        }
    }
}
