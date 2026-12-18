package org.cat.express.wyspiaexpress.components;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.jetbrains.annotations.NotNull;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

import static dev.doctor4t.wathe.Wathe.isSkyVisibleAdjacent;

public class PlayerFreezeComponent implements AutoSyncedComponent, ServerTickingComponent {
    public static final ComponentKey<PlayerFreezeComponent> KEY = ComponentRegistry.getOrCreate(Identifier.of(WyspiaExpress.MOD_ID, "player_freeze_component"),
            PlayerFreezeComponent.class);
    private int freezeTick = 0;
    private final PlayerEntity player;
    public PlayerFreezeComponent(@NotNull PlayerEntity player) {
        this.player = player;
    }
    @Override
    public void serverTick() {
        if(WyspiaExpress.RULES_CONFIG.freeze() ) {
            GameWorldComponent gameWorld = GameWorldComponent.KEY.get(this.player.getWorld());
            if (isSkyVisibleAdjacent(this.player) && GameFunctions.isPlayerAliveAndSurvival(this.player) && gameWorld.isRunning() ) {
                freezeTick += 2;
                this.sync();
                if (freezeTick >= 2 * GameConstants.getInTicks(0, WyspiaExpress.RULES_CONFIG.freezeTimer())) {
                    GameFunctions.killPlayer(this.player,true,null, Identifier.of(WyspiaExpress.MOD_ID, "player_freeze"));
                    forceSync();
                }
            } else if (freezeTick > 0) {
                freezeTick--;
                if(freezeTick == 0) forceSync();
                else sync();
            }
        }
    }
    public int getFreezeTick() {
        return freezeTick;
    }
    public void sync() {
        // sync only takes effect every second or if its 0
        if(WyspiaExpress.TICK % 20 == 0) {
            KEY.sync(this.player);
        }
    }
    public void forceSync() {
        KEY.sync(this.player);
    }
    public void reset() {
        this.freezeTick = 0;
        this.forceSync();
    }

    @Override
    public boolean shouldSyncWith(ServerPlayerEntity recipient) {
        return recipient == player || GameFunctions.isPlayerSpectatingOrCreative(recipient);
    }

    @Override
    public void writeToNbt(@NotNull NbtCompound tag, RegistryWrapper.@NotNull WrapperLookup registryLookup) {
        tag.putInt("tick", this.freezeTick);
    }
    @Override
    public void readFromNbt(@NotNull NbtCompound tag, RegistryWrapper.@NotNull WrapperLookup registryLookup) {
        this.freezeTick = tag.contains("tick") ? tag.getInt("tick") : 0;
    }
}
