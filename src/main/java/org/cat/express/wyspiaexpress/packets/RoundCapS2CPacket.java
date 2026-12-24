package org.cat.express.wyspiaexpress.packets;

import dev.doctor4t.wathe.cca.GameTimeComponent;
import dev.doctor4t.wathe.game.GameConstants;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.util.GameUtil;

public record RoundCapS2CPacket(int secondsLeft) implements CustomPayload {
    public static final Id<RoundCapS2CPacket> ID = new Id<>(Identifier.of(WyspiaExpress.MOD_ID, "round_cap"));
    public static final PacketCodec<RegistryByteBuf, RoundCapS2CPacket> CODEC =
            PacketCodec.tuple(PacketCodecs.INTEGER, RoundCapS2CPacket::secondsLeft, RoundCapS2CPacket::new);

    @Override public Id<? extends CustomPayload> getId() { return ID; }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(ID, CODEC);
    }

    public static RoundCapS2CPacket current(World world) {
        int cap = WyspiaExpress.RULES_CONFIG.maxRoundMinute();
        if (cap < 0 || WyspiaExpress.ROUND_TICKS < 0) return new RoundCapS2CPacket(-1);
        if (GameUtil.roundCapBlocksBonus(GameTimeComponent.KEY.get(world), GameConstants.TIME_ON_CIVILIAN_KILL)) {
            return new RoundCapS2CPacket(0);
        }
        long ticks = Math.max(0, GameConstants.getInTicks(cap, 0) - WyspiaExpress.ROUND_TICKS);
        return new RoundCapS2CPacket((int) ((ticks + 19) / 20));
    }
}
