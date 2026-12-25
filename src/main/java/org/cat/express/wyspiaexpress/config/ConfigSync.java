package org.cat.express.wyspiaexpress.config;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerLoginNetworkHandler;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.packets.ConfigUpdateS2CPacket;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/** Login cannot finish until the client acknowledges the validated, exact server snapshot. */
public final class ConfigSync {
    public static final Identifier CHANNEL = Identifier.of(WyspiaExpress.MOD_ID, "configuration");
    /** Settings can change while someone is logging in, so remember what each of them was sent. */
    private static final Map<ServerLoginNetworkHandler, String> SENT = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile boolean changedSinceStart;
    private ConfigSync() {}

    public static void initializeServer() {
        ServerLoginConnectionEvents.QUERY_START.register((handler, server, sender, synchronizer) -> {
            var bundle = GameConfigs.serverBundle();
            SENT.put(handler, bundle.digest());
            var buffer = PacketByteBufs.create();
            buffer.writeVarInt(ConfigBundle.PROTOCOL);
            buffer.writeString(bundle.digest(), 64);
            buffer.writeByteArray(bundle.compressed());
            sender.sendPacket(CHANNEL, buffer);
        });
        ServerLoginNetworking.registerGlobalReceiver(CHANNEL, (server, handler, understood, buffer, synchronizer, sender) -> {
            try {
                if (!understood) throw new IllegalArgumentException("Your client does not support WyspiaExpress configuration synchronization. Install the matching build.");
                if (buffer.readVarInt() != ConfigBundle.PROTOCOL) throw new IllegalArgumentException("Configuration protocol mismatch.");
                if (!buffer.readBoolean()) throw new IllegalArgumentException("Client rejected server settings: " + buffer.readString(256));
                String digest = buffer.readString(64);
                if (buffer.isReadable() || !digest.equals(SENT.remove(handler))) throw new IllegalArgumentException("Client did not acknowledge the exact server configuration.");
            } catch (RuntimeException e) {
                WyspiaExpress.LOGGER.warn("Rejected configuration handshake: {}", e.getMessage());
                handler.disconnect(Text.literal("WyspiaExpress configuration synchronization failed: " + e.getMessage()));
            }
        });
        ServerLifecycleEvents.SERVER_STARTING.register(server -> changedSinceStart = false);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (changedSinceStart) sender.sendPacket(new ConfigUpdateS2CPacket(GameConfigs.serverBundle()));
        });
    }

    static void sendUpdate(MinecraftServer server) {
        changedSinceStart = true;
        var packet = new ConfigUpdateS2CPacket(GameConfigs.serverBundle());
        for (var player : server.getPlayerManager().getPlayerList()) ServerPlayNetworking.send(player, packet);
    }
}
