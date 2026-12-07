package org.cat.express.wyspiaexpress.packets;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.WyspiaExpressItems;
import org.cat.express.wyspiaexpress.config.ServerConfigModel.TeleportLocation;
import org.cat.express.wyspiaexpress.items.TpReadyItem;
import org.cat.express.wyspiaexpress.util.GameUtil;

import java.util.Set;

public record ReadyTeleportC2SPacket(String location) implements CustomPayload {
    public static final Id<ReadyTeleportC2SPacket> ID = new Id<>(Identifier.of(WyspiaExpress.MOD_ID, "ready_teleport"));
    public static final PacketCodec<RegistryByteBuf, ReadyTeleportC2SPacket> CODEC =
            PacketCodec.tuple(PacketCodecs.STRING, ReadyTeleportC2SPacket::location, ReadyTeleportC2SPacket::new);

    @Override public Id<? extends CustomPayload> getId() { return ID; }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(Open.ID, PacketCodec.unit(Open.INSTANCE));
        PayloadTypeRegistry.playC2S().register(ID, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ID, (packet, context) -> {
            var player = context.player();
            if (!TpReadyItem.canUse(player.getWorld()) || (!player.getMainHandStack().isOf(WyspiaExpressItems.TP_READY)
                    && !player.getOffHandStack().isOf(WyspiaExpressItems.TP_READY))) return;
            if (packet.location().isEmpty() || TpReadyItem.isReadyAreaName(packet.location())) {
                GameUtil.teleportToReadyArea(player);
                return;
            }
            String coords = WyspiaExpress.SERVER_CONFIG.teleportLocations().get(packet.location());
            if (coords == null) return;
            var target = TeleportLocation.parse(coords);
            var world = target.dimension() == null ? player.getServerWorld()
                    : context.server().getWorld(RegistryKey.of(RegistryKeys.WORLD, target.dimension()));
            if (world == null) {
                player.sendMessage(Text.translatable("message.wyspiaexpress.ready_teleport.unavailable"), true);
                return;
            }
            player.teleport(world, target.x(), target.y(), target.z(), Set.of(),
                    target.yaw() == null ? player.getYaw() : target.yaw(),
                    target.pitch() == null ? player.getPitch() : target.pitch());
        });
    }

    public enum Open implements CustomPayload {
        INSTANCE;

        public static final Id<Open> ID = new Id<>(Identifier.of(WyspiaExpress.MOD_ID, "open_ready_teleport"));

        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }
}
