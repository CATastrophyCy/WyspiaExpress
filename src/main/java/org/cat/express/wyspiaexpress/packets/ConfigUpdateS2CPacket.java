package org.cat.express.wyspiaexpress.packets;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.config.ConfigBundle;

/** Replaces the configuration a client received at login. */
public record ConfigUpdateS2CPacket(String digest, byte[] compressed) implements CustomPayload {
    public static final Id<ConfigUpdateS2CPacket> ID = new Id<>(Identifier.of(WyspiaExpress.MOD_ID, "configuration_update"));
    public static final PacketCodec<RegistryByteBuf, ConfigUpdateS2CPacket> CODEC = PacketCodec.tuple(
            PacketCodecs.string(64), ConfigUpdateS2CPacket::digest,
            PacketCodecs.byteArray(ConfigBundle.MAX_COMPRESSED_BYTES), ConfigUpdateS2CPacket::compressed,
            ConfigUpdateS2CPacket::new);

    public ConfigUpdateS2CPacket(ConfigBundle bundle) { this(bundle.digest(), bundle.compressed()); }

    @Override public Id<? extends CustomPayload> getId() { return ID; }

    public static void register() { PayloadTypeRegistry.playS2C().register(ID, CODEC); }
}
