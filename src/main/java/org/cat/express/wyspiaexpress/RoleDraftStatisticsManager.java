package org.cat.express.wyspiaexpress;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.api.GameMode;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.WatheRoles;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.WorldSavePath;
import pro.fazeclan.river.stupid_express.constants.SERoles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Selection history for the new modes; legacy/HML reporting and weights remain independent. */
public final class RoleDraftStatisticsManager {
    public enum Pool { KILLER, TRUE_NEUTRAL, KILLER_ALIGNED_NEUTRAL, VIGILANTE }

    public record History(double expectedAssignments, long assignments) {
        public History {
            if (!Double.isFinite(expectedAssignments) || expectedAssignments < 0 || assignments < 0) {
                throw new IllegalArgumentException("Invalid role draft history");
            }
        }

        public double credit() { return expectedAssignments - assignments; }

        private History plus(History other) {
            return new History(expectedAssignments + other.expectedAssignments, assignments + other.assignments);
        }
    }

    private static final History EMPTY = new History(0, 0);
    private static RoleDraftStatisticsManager instance;
    private final Path file;
    private Stats stats = new Stats();

    private static class Stats {
        Map<String, Integer> rounds = new HashMap<>();
        Map<UUID, EnumMap<Pool, History>> players = new HashMap<>();
    }

    private RoleDraftStatisticsManager(MinecraftServer server) {
        file = server.getSavePath(WorldSavePath.ROOT).resolve("wyspia_player_stats")
                .resolve("player_role_draft_stats.json");
    }

    public static void init(MinecraftServer server) {
        instance = new RoleDraftStatisticsManager(server);
        instance.load();
    }

    public static RoleDraftStatisticsManager getInstance() { return instance; }

    public static void shutdown() {
        if (instance != null) instance.save();
        instance = null;
    }

    public History getHistory(UUID playerId, Pool pool) {
        var player = stats.players.get(playerId);
        return player == null ? EMPTY : player.getOrDefault(pool, EMPTY);
    }

    public double computeWeight(UUID playerId, Pool pool) {
        History history = getHistory(playerId, pool);
        if (WyspiaExpress.GAMEMODES_CONFIG.shareKillerNeutralWeights()
                && (pool == Pool.KILLER || pool == Pool.TRUE_NEUTRAL)) {
            history = getHistory(playerId, Pool.KILLER).plus(getHistory(playerId, Pool.TRUE_NEUTRAL));
        }
        return WyspiaExpress.GAMEMODES_CONFIG.baseWeight() + Math.max(history.credit(), 0);
    }

    public void record(UUID playerId, Pool pool, double expectedShare, boolean assigned) {
        var player = stats.players.computeIfAbsent(playerId, ignored -> new EnumMap<>(Pool.class));
        History previous = player.getOrDefault(pool, EMPTY);
        player.put(pool, new History(previous.expectedAssignments + expectedShare,
                previous.assignments + (assigned ? 1 : 0)));
    }

    public int roundsPlayed(GameMode mode) {
        return stats.rounds.getOrDefault(mode.identifier.toString(), 0);
    }

    public void recordGameMode(GameMode mode) {
        stats.rounds.merge(mode.identifier.toString(), 1, Integer::sum);
        save();
    }

    public void recordRound(List<ServerPlayerEntity> participants, GameWorldComponent gameWorld,
                            Map<Pool, List<ServerPlayerEntity>> draftCandidates) {
        var assignments = new EnumMap<Pool, Set<ServerPlayerEntity>>(Pool.class);
        for (ServerPlayerEntity player : participants) {
            Pool pool = assignedPool(gameWorld.getRole(player));
            if (pool != null) assignments.computeIfAbsent(pool, ignored -> new HashSet<>()).add(player);
        }
        for (var draft : draftCandidates.entrySet()) {
            Pool pool = draft.getKey();
            List<ServerPlayerEntity> candidates = draft.getValue();
            Set<ServerPlayerEntity> recipients = assignments.getOrDefault(pool, Set.of());
            long filledSlots = candidates.stream().filter(recipients::contains).count();
            if (filledSlots > 0) {
                // Candidates include opt-outs. Only slots filled by the draw contribute credit.
                double expectedShare = filledSlots / (double) candidates.size();
                for (ServerPlayerEntity player : candidates) {
                    record(player.getUuid(), pool, expectedShare, recipients.contains(player));
                }
            }
            for (ServerPlayerEntity player : recipients) {
                if (!candidates.contains(player)) record(player.getUuid(), pool, 0, true);
            }
        }
    }

    private static Pool assignedPool(Role role) {
        // Lover 2 will count as a civilian
        if (role == null || role == SERoles.AMNESIAC || role == WyspiaExpressRoles.LOVER_2) return null;
        if (WyspiaExpressRoles.KILLER_SIDED_NEUTRALS.contains(role)) return Pool.KILLER_ALIGNED_NEUTRAL;
        if (role.canUseKiller()) return Pool.KILLER;
        if (role == WatheRoles.VIGILANTE) return Pool.VIGILANTE;
        if (WyspiaExpressRoles.TRUE_NEUTRALS.contains(role)) return Pool.TRUE_NEUTRAL;
        return null;
    }

    public void reset() {
        stats = new Stats();
        save();
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            try (var writer = Files.newBufferedWriter(file)) {
                new GsonBuilder().setPrettyPrinting().create().toJson(stats, writer);
            }
        } catch (IOException error) {
            WyspiaExpress.LOGGER.error("Failed to save role draft history", error);
        }
    }

    private void load() {
        if (!Files.exists(file)) return;
        try (var reader = Files.newBufferedReader(file)) {
            Gson gson = new Gson();
            JsonObject data = gson.fromJson(reader, JsonObject.class);
            if (data == null) return;
            if (!data.has("players")) {
                JsonObject players = data;
                data = new JsonObject();
                data.add("players", players);
            }
            stats = gson.fromJson(data, Stats.class);
        } catch (IOException | RuntimeException error) {
            WyspiaExpress.LOGGER.error("Failed to load role draft history", error);
        }
    }
}
