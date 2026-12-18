package org.cat.express.wyspiaexpress.components;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

import java.util.UUID;

public final class KillerGoldComponent implements AutoSyncedComponent, ServerTickingComponent {
    public static final ComponentKey<KillerGoldComponent> KEY = ComponentRegistry.getOrCreate(
            Identifier.of(WyspiaExpress.MOD_ID, "killer_gold"), KillerGoldComponent.class);

    private final PlayerEntity player;
    private UUID roundId;
    private int percent = 100;
    private long nextRecovery;

    public KillerGoldComponent(PlayerEntity player) {
        this.player = player;
    }

    public boolean isReduced() {
        return percent < 100;
    }

    public int getReward() {
        return (int) Math.round(WyspiaExpress.RULES_CONFIG.gold.killerKillGold() * (double) percent / 100);
    }

    public int getRecoveryTicks() {
        return (int) Math.max(0, nextRecovery - player.getWorld().getTime());
    }

    public int recordKill() {
        serverTick();
        int reward = getReward();
        var gold = WyspiaExpress.RULES_CONFIG.gold;
        int reduced = Math.max(gold.killerKillGoldMinimum(), percent - gold.killerKillGoldDecrease());
        if (reduced != percent) {
            if (!isReduced()) {
                roundId = WorldComponent.KEY.get(player.getWorld()).roundId();
                nextRecovery = player.getWorld().getTime() + 200;
            }
            percent = reduced;
            KEY.sync(player);
        }
        return reward;
    }

    @Override
    public void serverTick() {
        if (!isReduced()) return;
        if (!WorldComponent.KEY.get(player.getWorld()).roundId().equals(roundId)) {
            percent = 100;
        } else {
            long now = player.getWorld().getTime();
            int recovery = WyspiaExpress.RULES_CONFIG.gold.killerKillGoldRecovery();
            if (now < nextRecovery || recovery == 0) return;
            long steps = 1 + (now - nextRecovery) / 200;
            percent = (int) Math.min(100, percent + steps * recovery);
            nextRecovery += steps * 200;
        }
        KEY.sync(player);
    }

    @Override
    public boolean shouldSyncWith(ServerPlayerEntity recipient) {
        return recipient == player;
    }

    @Override
    public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        if (!isReduced()) return;
        tag.putUuid("RoundId", roundId);
        tag.putInt("Percent", percent);
        tag.putLong("NextRecovery", nextRecovery);
    }

    @Override
    public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        roundId = tag.containsUuid("RoundId") ? tag.getUuid("RoundId") : null;
        percent = roundId == null ? 100 : tag.getInt("Percent");
        nextRecovery = tag.getLong("NextRecovery");
    }
}
