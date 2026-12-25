package org.cat.express.wyspiaexpress.game.gamemode;

import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.ScoreboardRoleSelectorComponent;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import org.agmas.harpymodloader.config.HarpyModLoaderConfig;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.WyspiaExpressRoles;
import org.cat.express.wyspiaexpress.components.roles.LoversComponent;
import org.cat.express.wyspiaexpress.util.RoleUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Everyone is a Hitman, or everyone is paired up as Lovers. Does not count towards role weights.
 * Players should not notice it: the start announcement and guidebook look like an ordinary round.
 */
public final class WyspiaExpressSameRoleGameMode extends WyspiaExpressModdedGameMode {
    public WyspiaExpressSameRoleGameMode(Identifier identifier) { super(identifier); }

    @Override
    public void initializeGame(ServerWorld world, GameWorldComponent gameWorld, List<ServerPlayerEntity> players) {
        RoundBuilder round = new RoundBuilder(world, gameWorld, players).prepareRound();
        var nativeRoles = ScoreboardRoleSelectorComponent.KEY.get(world.getScoreboard());
        nativeRoles.forcedKillers.clear();
        nativeRoles.forcedVigilantes.clear();

        boolean hitmanEnabled = isEnabled(WyspiaExpressRoles.HITMAN);
        // A role disabled in HarpyModLoader leaves the round to the other one.
        boolean everyoneHitman = hitmanEnabled == isEnabled(WyspiaExpressRoles.LOVER_1)
                ? world.getRandom().nextBoolean() : hitmanEnabled;
        if (everyoneHitman) {
            for (ServerPlayerEntity player : players) gameWorld.addRole(player, WyspiaExpressRoles.HITMAN);
        } else assignLovers(world, gameWorld, players);

        // Show the killer count of the round this one replaced.
        round.completeAssignments(round.killerQuota(launcher == WyspiaExpress.MODDED_GAMEMODE
                ? WyspiaExpress.MODDED_GAMEMODE : WyspiaExpress.KILLER_MODDED_GAMEMODE));
    }

    private static boolean isEnabled(Role role) {
        return !HarpyModLoaderConfig.HANDLER.instance().disabled.contains(RoleUtil.getRoleId(role));
    }

    private static void assignLovers(ServerWorld world, GameWorldComponent gameWorld, List<ServerPlayerEntity> players) {
        LoversComponent lovers = LoversComponent.KEY.get(world);
        List<ServerPlayerEntity> shuffled = new ArrayList<>(players);
        Collections.shuffle(shuffled);
        // With an odd player count, the one left without a partner hunts the couples.
        if (shuffled.size() % 2 != 0) gameWorld.addRole(shuffled.removeLast(), WyspiaExpressRoles.HITMAN);
        for (int i = 0; i < shuffled.size(); i += 2) {
            ServerPlayerEntity first = shuffled.get(i);
            ServerPlayerEntity second = shuffled.get(i + 1);
            lovers.pair(first.getUuid(), second.getUuid());
            gameWorld.addRole(first, WyspiaExpressRoles.LOVER_1);
            gameWorld.addRole(second, WyspiaExpressRoles.LOVER_2);
        }
    }
}
