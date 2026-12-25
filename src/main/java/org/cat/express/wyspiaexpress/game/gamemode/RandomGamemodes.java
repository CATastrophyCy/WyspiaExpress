package org.cat.express.wyspiaexpress.game.gamemode;

import dev.doctor4t.wathe.api.GameMode;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.minecraft.server.world.ServerWorld;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.config.GameConfigs;
import org.cat.express.wyspiaexpress.config.GamemodesConfig;

import java.util.List;

/** Special gamemodes that can replace a Modded or Alternate round. Add new ones to MODES. */
public final class RandomGamemodes {
    private record Entry(WyspiaExpressModdedGameMode mode, GamemodesConfig.RandomModeConfig config) {}

    private static final List<Entry> MODES = List.of(
            new Entry(WyspiaExpress.SAME_ROLE_GAMEMODE, WyspiaExpress.GAMEMODES_CONFIG.sameRoleMode)
    );

    private RandomGamemodes() {}

    /** Settings are read on every call, so config changes apply to the next round. */
    public static void selectRound(ServerWorld world, GameWorldComponent gameWorld, int participantCount) {
        GameMode launcher = gameWorld.getGameMode();
        if (launcher != WyspiaExpress.MODDED_GAMEMODE && launcher != WyspiaExpress.ALTERNATE_GAMEMODE) return;
        // One roll for all modes, so each chance is that mode's share of all rounds.
        double roll = world.getRandom().nextDouble();
        for (Entry entry : MODES) {
            if (!entry.config.enableGamemode() || participantCount < entry.config.minimumPlayers()) continue;
            roll -= entry.config.chance();
            if (roll >= 0) continue;
            entry.mode.returnTo(launcher);
            gameWorld.setGameMode(entry.mode);
            GameConfigs.refreshDerivedValues();
            return;
        }
    }
}
