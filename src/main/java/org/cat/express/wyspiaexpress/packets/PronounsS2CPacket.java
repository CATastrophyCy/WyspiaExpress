package org.cat.express.wyspiaexpress.packets;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.components.PlayerConfigComponent;
import org.cat.express.wyspiaexpress.components.PlayerConfigComponent.Pronouns;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public record PronounsS2CPacket(Map<UUID, Pronouns> players) implements CustomPayload {
    public static final Id<PronounsS2CPacket> ID = new Id<>(Identifier.of(WyspiaExpress.MOD_ID, "pronouns"));
    private static final PacketCodec<RegistryByteBuf, Pronouns> PRESET = PacketCodec.of(
            (value, buf) -> buf.writeEnumConstant(value), buf -> buf.readEnumConstant(Pronouns.class));
    public static final PacketCodec<RegistryByteBuf, PronounsS2CPacket> CODEC = PacketCodec.tuple(
            PacketCodecs.map(HashMap::new, Uuids.PACKET_CODEC, PRESET), PronounsS2CPacket::players, PronounsS2CPacket::new);

    @Override public Id<? extends CustomPayload> getId() { return ID; }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(ID, CODEC);
        PayloadTypeRegistry.playC2S().register(Select.ID, Select.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Select.ID, (packet, context) -> {
            var player = context.player();
            var config = PlayerConfigComponent.KEY.get(player);
            if (config.pronouns() == packet.pronouns()) return;
            config.setPronouns(packet.pronouns());
            var update = new PronounsS2CPacket(Map.of(player.getUuid(), packet.pronouns()));
            for (var viewer : context.server().getPlayerManager().getPlayerList()) {
                ServerPlayNetworking.send(viewer, update);
            }
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            var joining = handler.getPlayer();
            var players = new HashMap<UUID, Pronouns>();
            var update = new PronounsS2CPacket(Map.of(joining.getUuid(), PlayerConfigComponent.KEY.get(joining).pronouns()));
            for (var player : server.getPlayerManager().getPlayerList()) {
                Pronouns pronouns = PlayerConfigComponent.KEY.get(player).pronouns();
                if (pronouns != Pronouns.HIDDEN) players.put(player.getUuid(), pronouns);
                if (player != joining) ServerPlayNetworking.send(player, update);
            }
            ServerPlayNetworking.send(joining, new PronounsS2CPacket(players));
        });
    }

    public record Select(Pronouns pronouns) implements CustomPayload {
        public static final Id<Select> ID = new Id<>(Identifier.of(WyspiaExpress.MOD_ID, "select_pronouns"));
        public static final PacketCodec<RegistryByteBuf, Select> CODEC = PacketCodec.tuple(PRESET, Select::pronouns, Select::new);

        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }
}
