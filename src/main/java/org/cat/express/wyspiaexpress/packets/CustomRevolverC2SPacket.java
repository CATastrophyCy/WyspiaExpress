package org.cat.express.wyspiaexpress.packets;

import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.index.WatheSounds;
import dev.doctor4t.wathe.util.ShootMuzzleS2CPayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import org.BsXinQin.kinswathe.component.PlayerEffectComponent;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.WyspiaExpressItems;
import org.cat.express.wyspiaexpress.items.CustomRevolverItem;
import org.cat.express.wyspiaexpress.util.GameUtil;
import org.cat.express.wyspiaexpress.util.ItemUtil;
import org.jetbrains.annotations.NotNull;

public record CustomRevolverC2SPacket(int target) implements CustomPayload {

    public static final Identifier CUSTOM_REVOLVER_PAYLOAD_ID = Identifier.of(WyspiaExpress.MOD_ID, "outlaw_revolver");
    public static final Id<CustomRevolverC2SPacket> ID = new Id<>(CUSTOM_REVOLVER_PAYLOAD_ID);
    public static final PacketCodec<RegistryByteBuf, CustomRevolverC2SPacket> CODEC;
    public @NotNull Id<? extends @NotNull CustomPayload> getId() {return ID;}

    public void write(PacketByteBuf buf) {buf.writeInt(this.target);}

    public static CustomRevolverC2SPacket read(PacketByteBuf buf) {return new CustomRevolverC2SPacket(buf.readInt());}

    public int target() {return this.target;}

    static {
        CODEC = PacketCodec.of(CustomRevolverC2SPacket::write, CustomRevolverC2SPacket::read);
    }
    public static void register(){
        PayloadTypeRegistry.playC2S().register(ID, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ID, CustomRevolverC2SPacket::handle);
    }
    public static void handle(@NotNull CustomRevolverC2SPacket payload, @NotNull ServerPlayNetworking.Context context) {
        ServerPlayerEntity player = context.player();
        context.server().execute(() -> {

            Item revolver = player.getMainHandStack().getItem();
            if (!(revolver instanceof CustomRevolverItem) || player.getItemCooldownManager().isCoolingDown(revolver)) return;
            PlayerEffectComponent stunComponent = PlayerEffectComponent.KEY.get(player);
            if(stunComponent.stunTicks > 0) return ;
            player.getWorld().playSound(null, player.getX(), player.getEyeY(), player.getZ(), WatheSounds.ITEM_REVOLVER_CLICK, SoundCategory.PLAYERS, 0.5f, 1f + player.getRandom().nextFloat() * .1f - .05f);

            boolean hit = false;
            boolean killed = false;
            if (player.getServerWorld().getEntityById(payload.target()) instanceof PlayerEntity target
                    && GameUtil.weaponDistance(player, target) <= 15.0F) {
                hit = true;
                boolean wasAlive = GameFunctions.isPlayerAliveAndSurvival(target);
                GameFunctions.killPlayer(target, true, player, GameConstants.DeathReasons.GUN);
                killed = wasAlive && !GameFunctions.isPlayerAliveAndSurvival(target);
            }

            setCooldown(player, revolver, hit, killed);

            player.getWorld().playSound(null, player.getX(), player.getEyeY(), player.getZ(), WatheSounds.ITEM_REVOLVER_SHOOT, SoundCategory.PLAYERS, 5f, 1f + player.getRandom().nextFloat() * .1f - .05f);
            for (ServerPlayerEntity tracking : PlayerLookup.tracking(player))
                ServerPlayNetworking.send(tracking, new ShootMuzzleS2CPayload(player.getUuidAsString()));
            ServerPlayNetworking.send(player, new ShootMuzzleS2CPayload(player.getUuidAsString()));

        });
    }
    private static void setCooldown(ServerPlayerEntity player, Item revolver, boolean hit, boolean killed) {
        if (revolver == WyspiaExpressItems.VILLAIN_REVOLVER) {
            if (killed) {
                ItemUtil.setItemCooldown(player, revolver, null, WyspiaExpress.ITEMS_CONFIG.itemConfig.villainRevolverConfig.killCooldown());
            } else {
                ItemUtil.setItemCooldown(player, revolver, null);
            }
        } else {
            var config = WyspiaExpress.ITEMS_CONFIG.itemConfig.outlawRevolverConfig;
            ItemUtil.setItemCooldown(player, revolver, null, hit ? config.cooldown() : config.missCooldown());
        }
    }
}
