package org.cat.express.wyspiaexpress.components;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.util.RoleUtil;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

import java.util.UUID;

public final class KillGoldComponent implements AutoSyncedComponent, ServerTickingComponent {
    public static final ComponentKey<KillGoldComponent> KEY = ComponentRegistry.getOrCreate(
            Identifier.of(WyspiaExpress.MOD_ID, "killer_gold"), KillGoldComponent.class);

    private final PlayerEntity player;
    private UUID roundId;
    private int reduction;
    private long nextRecovery;

    public KillGoldComponent(PlayerEntity player) {
        this.player = player;
    }

    public boolean isReduced() {
        return reduction > 0;
    }

    private boolean isNeutral() {
        return RoleUtil.isNeutral(GameWorldComponent.KEY.get(player.getWorld()).getRole(player));
    }

    public int baseReward() {
        var gold = WyspiaExpress.RULES_CONFIG.gold;
        return isNeutral() ? gold.neutralKillGold() : gold.killerKillGold();
    }

    public int recovery() {
        var gold = WyspiaExpress.RULES_CONFIG.gold;
        return isNeutral() ? gold.neutralKillGoldRecovery() : gold.killerKillGoldRecovery();
    }

    public int getReward() {
        int base = baseReward();
        return base - Math.min(reduction, maxReduction(base));
    }

    private int maxReduction(int base) {
        var gold = WyspiaExpress.RULES_CONFIG.gold;
        int minimum = isNeutral() ? gold.neutralKillGoldMinimum() : gold.killerKillGoldMinimum();
        return Math.max(0, base - minimum);
    }

    public int getRecoveryTicks() {
        return (int) Math.max(0, nextRecovery - player.getWorld().getTime());
    }

    public int recordKill() {
        serverTick();
        int reward = getReward();
        var gold = WyspiaExpress.RULES_CONFIG.gold;
        int decrease = isNeutral() ? gold.neutralKillGoldDecrease() : gold.killerKillGoldDecrease();
        int next = (int) Math.min(maxReduction(baseReward()), (long) reduction + decrease);
        if (next != reduction) {
            if (!isReduced()) {
                roundId = WorldComponent.KEY.get(player.getWorld()).roundId();
                nextRecovery = player.getWorld().getTime() + 200;
            }
            reduction = next;
            KEY.sync(player);
        }
        return reward;
    }

    @Override
    public void serverTick() {
        if (!isReduced()) return;
        if (!WorldComponent.KEY.get(player.getWorld()).roundId().equals(roundId)) {
            reduction = 0;
        } else {
            long now = player.getWorld().getTime();
            if (now < nextRecovery) return;
            int recovery = recovery();
            if (recovery == 0) return;
            long steps = 1 + (now - nextRecovery) / 200;
            reduction = (int) Math.max(0, reduction - steps * recovery);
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
        tag.putInt("Reduction", reduction);
        tag.putLong("NextRecovery", nextRecovery);
    }

    @Override
    public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        roundId = tag.containsUuid("RoundId") ? tag.getUuid("RoundId") : null;
        reduction = tag.getInt("Reduction");
        nextRecovery = tag.getLong("NextRecovery");
    }
}
