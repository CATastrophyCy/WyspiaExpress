package org.cat.express.wyspiaexpress.game.gamemode;

import dev.doctor4t.wathe.api.GameMode;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import org.cat.express.wyspiaexpress.RoleDraftStatisticsManager;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.config.GameConfigs;

import java.util.List;

public final class WyspiaExpressModdedAlternate extends WyspiaExpressModdedGameMode {
    public WyspiaExpressModdedAlternate(Identifier identifier) { super(identifier); }

    static double neutralChance(double target, int killerRounds, int neutralRounds) {
        if (target == 0 || target == 1) return target;
        double missingRounds = target * (killerRounds + neutralRounds) - neutralRounds;
        return Math.clamp(target + missingRounds * 0.25, target / 2, (1 + target) / 2);
    }

    public void selectRound(ServerWorld world, GameWorldComponent gameWorld, int participantCount) {
        var stats = RoleDraftStatisticsManager.getInstance();
        double chance = neutralChance(WyspiaExpress.GAMEMODES_CONFIG.neutralModeChance(),
                stats.roundsPlayed(WyspiaExpress.KILLER_MODDED_GAMEMODE),
                stats.roundsPlayed(WyspiaExpress.TRUE_NEUTRAL_MODDED_GAMEMODE));
        int minimum = Math.max(WyspiaExpress.TRUE_NEUTRAL_MODDED_GAMEMODE.minPlayerCount,
                WyspiaExpress.GAMEMODES_CONFIG.minimumPlayersForNeutralMode());
        boolean neutral = participantCount >= minimum && world.getRandom().nextDouble() < chance;
        gameWorld.setGameMode(neutral ? WyspiaExpress.TRUE_NEUTRAL_MODDED_GAMEMODE
                : WyspiaExpress.KILLER_MODDED_GAMEMODE);
        GameConfigs.refreshDerivedValues();
    }

    @Override
    public void initializeGame(ServerWorld world, GameWorldComponent gameWorld, List<ServerPlayerEntity> players) {
        selectRound(world, gameWorld, players.size());
        gameWorld.getGameMode().initializeGame(world, gameWorld, players);
    }

    public static GameMode automaticStartMode(GameMode selected) {
        return selected == WyspiaExpress.KILLER_MODDED_GAMEMODE
                || selected == WyspiaExpress.TRUE_NEUTRAL_MODDED_GAMEMODE
                || selected == WyspiaExpress.SAME_ROLE_GAMEMODE
                ? WyspiaExpress.ALTERNATE_GAMEMODE : selected;
    }
}
