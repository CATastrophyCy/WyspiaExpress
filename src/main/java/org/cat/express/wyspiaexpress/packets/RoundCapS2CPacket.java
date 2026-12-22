package org.cat.express.wyspiaexpress.packets;

import dev.doctor4t.wathe.game.GameConstants;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import org.cat.express.wyspiaexpress.WyspiaExpress;

public record RoundCapS2CPacket(int secondsLeft) implements CustomPayload {
    public static final Id<RoundCapS2CPacket> ID = new Id<>(Identifier.of(WyspiaExpress.MOD_ID, "round_cap"));
    public static final PacketCodec<RegistryByteBuf, RoundCapS2CPacket> CODEC =
            PacketCodec.tuple(PacketCodecs.INTEGER, RoundCapS2CPacket::secondsLeft, RoundCapS2CPacket::new);

    @Override public Id<? extends CustomPayload> getId() { return ID; }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(ID, CODEC);
    }

    public static RoundCapS2CPacket current() {
        int cap = WyspiaExpress.RULES_CONFIG.maxRoundMinute();
        if (cap < 0 || WyspiaExpress.ROUND_TICKS < 0) return new RoundCapS2CPacket(-1);
        long ticks = Math.max(0, GameConstants.getInTicks(cap, 0) - WyspiaExpress.ROUND_TICKS);
        return new RoundCapS2CPacket((int) ((ticks + 19) / 20));
    }
}
