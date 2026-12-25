package org.cat.express.wyspiaexpress.packets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.config.GameConfigs;

import java.io.IOException;

/** Changed settings as a JSON object of config keys. An empty object opens the menu. */
public record LiveSettingsC2SPacket(String changes) implements CustomPayload {
    public static final int PERMISSION_LEVEL = 2;
    public static final Id<LiveSettingsC2SPacket> ID = new Id<>(Identifier.of(WyspiaExpress.MOD_ID, "save_live_settings"));
    public static final PacketCodec<RegistryByteBuf, LiveSettingsC2SPacket> CODEC =
            PacketCodec.tuple(PacketCodecs.STRING, LiveSettingsC2SPacket::changes, LiveSettingsC2SPacket::new);

    @Override public Id<? extends CustomPayload> getId() { return ID; }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(State.ID, State.CODEC);
        PayloadTypeRegistry.playC2S().register(ID, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ID, (packet, context) -> {
            var player = context.player();
            if (!player.hasPermissionLevel(PERMISSION_LEVEL)) return;
            JsonObject changes;
            try {
                changes = JsonParser.parseString(packet.changes).getAsJsonObject();
                if (changes.isEmpty()) {
                    open(player);
                    return;
                }
                GameConfigs.saveLiveSettings(changes);
            } catch (IOException | RuntimeException e) {
                WyspiaExpress.LOGGER.warn("Could not save live settings from {}", player.getName().getString(), e);
                String reason = String.valueOf(e.getMessage());
                // The source and key prefix is meant for the log.
                send(player, false, reason.substring(reason.indexOf("]: ") < 0 ? 0 : reason.indexOf("]: ") + 3));
                return;
            }
            WyspiaExpress.LOGGER.info("{} changed live settings: {}", player.getName().getString(), changes);
            send(player, false, "");
        });
    }

    public static void open(ServerPlayerEntity player) { send(player, true, ""); }

    private static void send(ServerPlayerEntity player, boolean open, String error) {
        ServerPlayNetworking.send(player, new State(GameConfigs.liveSettings().toString(), open,
                GameConfigs.hasPendingSettings(), error));
    }

    /** Saved values, which can be newer than the active ones while a round is running. */
    public record State(String values, boolean open, boolean pending, String error) implements CustomPayload {
        public static final Id<State> ID = new Id<>(Identifier.of(WyspiaExpress.MOD_ID, "live_settings"));
        public static final PacketCodec<RegistryByteBuf, State> CODEC = PacketCodec.tuple(
                PacketCodecs.STRING, State::values, PacketCodecs.BOOL, State::open,
                PacketCodecs.BOOL, State::pending, PacketCodecs.STRING, State::error, State::new);

        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }
}
