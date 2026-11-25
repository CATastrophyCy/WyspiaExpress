package org.cat.express.wyspiaexpress.components.roles;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.WyspiaExpressRoles;
import org.cat.express.wyspiaexpress.shop.ShopUtil;
import org.jetbrains.annotations.NotNull;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;

public class PlayerCultistComponent implements AutoSyncedComponent, ServerTickingComponent{
    public static final ComponentKey<PlayerCultistComponent> KEY = ComponentRegistry.getOrCreate(Identifier.of(WyspiaExpress.MOD_ID, "player_cultist_component"),
            PlayerCultistComponent.class);
    private final PlayerEntity player;
    private int conversionTick;
    public PlayerCultistComponent(@NotNull PlayerEntity player) {
        this.player = player;
    }
    @Override
    public void serverTick() {

        var config = WyspiaExpress.ROLES_CONFIG.roleConfig.cultLeaderConfig;
        var gameWorldComponent = GameWorldComponent.KEY.get(player.getWorld());
        if(gameWorldComponent.isRole(this.player, WyspiaExpressRoles.CULT_LEADER)
                && gameWorldComponent.isRunning()
                && GameFunctions.isPlayerAliveAndSurvival(this.player)
                && config.enableConversion()
        ) {
            ServerPlayerEntity player = (ServerPlayerEntity) this.player;

            Collection<ServerPlayerEntity> nearby =
                    PlayerLookup.around(player.getServerWorld(), player.getPos(), config.conversionRange());

            for (ServerPlayerEntity other : nearby) {
                PlayerCultistComponent otherPlayer = PlayerCultistComponent.KEY.get(other);
                if (other == player || !otherPlayer.canGainConversion(gameWorldComponent)) continue;
                if (otherPlayer.addConversion(1)) {
                    otherPlayer.forceSync();
                    player.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.7f, 1.0f);
                    ShopUtil.addCoin(player, config.conversionReward());
                } else {
                    otherPlayer.sync();
                }
            }
        }
    }
    public void onCultistKilled(GameWorldComponent game) {
        var config = WyspiaExpress.ROLES_CONFIG.roleConfig.cultLeaderConfig;

        if (!config.enableConversion() || !game.isRunning()
                || game.isRole(player, WyspiaExpressRoles.CULT_LEADER) || !canGainConversion(game)) return;
        int ticks = BigDecimal.valueOf(config.cultistDeathConversion())
                .multiply(BigDecimal.valueOf(conversionTime())).setScale(0, RoundingMode.CEILING).intValueExact();
        if(ticks <= 0 ) return;
        addConversion(ticks);
        forceSync();
    }

    private boolean canGainConversion(GameWorldComponent game) {
        return GameFunctions.isPlayerAliveAndSurvival(player) && !player.isInvisible()
                && !game.isRole(player, WyspiaExpressRoles.CULTIST) && !isConverted();
    }

    private boolean addConversion(int ticks) {
        conversionTick += Math.min(ticks, conversionTime() - conversionTick);
        return isConverted();
    }
    public int getConversionTick() {
        return this.conversionTick;
    }
    private static int conversionTime() {
        return Math.max(1, WyspiaExpress.ROLES_CONFIG.roleConfig.cultLeaderConfig.conversionTime());
    }
    public double getConversionProgress(){
        return (double) conversionTick / conversionTime();
    }
    public boolean isConverted(){
        return conversionTick >= conversionTime();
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
        this.conversionTick = 0;
        this.forceSync();
    }

    @Override
    public void writeToNbt(@NotNull NbtCompound tag, RegistryWrapper.@NotNull WrapperLookup registryLookup) {
        tag.putInt("tick", this.conversionTick);
    }
    @Override
    public void readFromNbt(@NotNull NbtCompound tag, RegistryWrapper.@NotNull WrapperLookup registryLookup) {
        this.conversionTick = tag.getInt("tick");
    }
}
