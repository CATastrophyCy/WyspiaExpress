package org.cat.express.wyspiaexpress.config;

import com.google.gson.JsonObject;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.WyspiaExpressItems;
import org.cat.express.wyspiaexpress.WyspiaExpressRoles;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Supplier;
import java.util.function.BooleanSupplier;

/** Owns immutable snapshots. Server and client state are independent even in singleplayer. */
public final class GameConfigs {
    private static final Map<String, Object> MODE_SETTINGS = new LinkedHashMap<>();
    private static ConfigSchema schema;
    private static ConfigBundle defaults;
    private static volatile ServerState serverState;
    private static ConfigBundle pendingBundle;
    private static volatile ConfigBundle clientState;
    private static volatile String lastServerMode;
    private static BooleanSupplier clientThread = () -> false;
    private static Supplier<String> clientMode = () -> "shared";
    private GameConfigs() {}

    /** Register a new mode's typed settings from its common constructor, before config initialization. */
    public static <T extends ConfigView<?>> T registerModeSettings(net.minecraft.util.Identifier id, T view) {
        if (schema != null) throw new IllegalStateException("Register mode settings before GameConfigs.initialize()");
        if (MODE_SETTINGS.putIfAbsent(id.toString(), Objects.requireNonNull(view).model()) != null)
            throw new IllegalArgumentException("Duplicate mode settings: " + id);
        return view;
    }

    public static void initialize() {
        if (schema != null) throw new IllegalStateException("Wyspia configs already initialized");
        var roots = new LinkedHashMap<String, Object>();
        roots.put("general", WyspiaExpress.GENERAL_CONFIG.model());
        roots.put("server", WyspiaExpress.SERVER_CONFIG.model());
        roots.put("rules", WyspiaExpress.RULES_CONFIG.model());
        roots.put("tasks", WyspiaExpress.TASKS_CONFIG.model());
        roots.put("gamemodes", WyspiaExpress.GAMEMODES_CONFIG.model());
        roots.put("roles", WyspiaExpress.ROLES_CONFIG.model());
        roots.put("items", WyspiaExpress.ITEMS_CONFIG.model());
        roots.put("modifiers", WyspiaExpress.MODIFIERS_CONFIG.model());
        roots.put("mode", WyspiaExpress.MODE_CONFIG.model());
        schema = new ConfigSchema(roots);
        MODE_SETTINGS.forEach(schema::registerModeSettings);
        defaults = ConfigBundle.fromProfiles(Map.of("shared", schema.decodeComplete(schema.defaults(), "Java defaults")), schema);
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            var profiles = ConfigFiles.load(directory(), schema);
            pendingBundle = null;
            serverState = new ServerState(server, ConfigBundle.fromProfiles(profiles, schema));
            refreshDerivedValues();
            WyspiaExpress.LOGGER.info("Loaded Wyspia configuration: {} profiles, schema {}", profiles.size(), schema.fingerprint());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            var state = serverState;
            if (state != null && state.server == server) { serverState = null; lastServerMode = null; }
        });
        ServerTickEvents.START_SERVER_TICK.register(server -> {
            var state = serverState;
            if (state == null || state.server != server) return;
            var world = server.getOverworld();
            if (world == null) return;
            var game = GameWorldComponent.KEY.get(world);
            if (pendingBundle != null && !game.isRunning()) applyPendingSettings(server);
            String mode = game.getGameMode().identifier.toString();
            if (!mode.equals(lastServerMode)) { lastServerMode = mode; refreshDerivedValues(); }
        });
    }

    public static ConfigSchema schema() { return schema; }

    private static Path directory() { return FabricLoader.getInstance().getConfigDir().resolve("wyspiaexpress"); }

    private static ConfigBundle savedBundle() { return pendingBundle != null ? pendingBundle : serverBundle(); }

    public static boolean hasPendingSettings() { return pendingBundle != null; }

    /** Saved values of the Live settings menu by config key. */
    public static JsonObject liveSettings() {
        var values = savedBundle().profile("shared");
        var result = new JsonObject();
        for (var field : schema.liveFields()) result.add(field.key(), ConfigSchema.JSON.toJsonTree(values.get(field.key())));
        return result;
    }

    /** Validates and saves menu changes, then applies them as soon as no round is running. */
    public static void saveLiveSettings(JsonObject input) throws IOException {
        var changes = new TreeMap<String, Object>();
        input.entrySet().forEach(entry -> changes.put(entry.getKey(), schema.decodeLive(entry.getKey(), entry.getValue())));
        var current = savedBundle();
        var profiles = new TreeMap<String, Map<String, Object>>();
        for (String mode : current.modes()) {
            var inherited = new TreeMap<>(changes);
            if (!mode.equals("shared")) inherited.keySet().removeIf(key -> ConfigFiles.isOverridden(directory(), mode, key));
            profiles.put(mode, schema.withChanges(current.profile(mode), inherited, "live settings"));
        }
        var updated = ConfigBundle.fromProfiles(profiles, schema);
        ConfigFiles.saveSettings(directory(), changes);
        pendingBundle = updated;
        var server = serverState.server;
        if (!GameWorldComponent.KEY.get(server.getOverworld()).isRunning()) applyPendingSettings(server);
    }

    private static void applyPendingSettings(MinecraftServer server) {
        serverState = new ServerState(server, pendingBundle);
        pendingBundle = null;
        refreshDerivedValues();
        ConfigSync.sendUpdate(server);
    }

    public static boolean addTeleportLocation(String name, String position, boolean operator) throws IOException {
        return ConfigFiles.addTeleportLocation(
                directory().resolve("server.json5"), name, position, operator);
    }

    public static void initializeClientFiles() {
        ConfigFiles.prepareClient(directory(),
                schema, org.cat.express.wyspiaexpress.util.VersionUtil.getVersion());
    }


    public static void refreshDerivedValues() {
        // In singleplayer the native static table is shared. Let the server thread own it.
        var state = serverState;
        if (state == null || state.server.isOnThread()) {
            WyspiaExpressItems.registerItemsCooldown();
            WyspiaExpressRoles.registerRoleLimit();
            org.cat.express.wyspiaexpress.shop.ShopUtil.FUN_BOX_RARE_POOL.clear();
            org.cat.express.wyspiaexpress.shop.ShopUtil.FUN_BOX_NORMAL_POOL.clear();
        }
    }

    public static Object value(String key) {
        var state = serverState;
        Map<String, Object> values;
        if (state != null && (state.server.isOnThread() || !clientThread.getAsBoolean())) {
            String mode = lastServerMode == null ? "shared" : lastServerMode;
            if (state.server.isOnThread()) {
                var world = state.server.getOverworld();
                mode = world == null ? "shared" : GameWorldComponent.KEY.get(world).getGameMode().identifier.toString();
            }
            values = state.bundle.profile(mode);
        } else {
            var remote = clientState;
            values = remote == null ? defaults.profile("shared") : remote.profile(clientMode.get());
        }
        if (!values.containsKey(key)) throw new IllegalArgumentException("Unknown Wyspia configuration setting: " + key);
        return values.get(key);
    }

    public static ConfigBundle serverBundle() {
        var state = serverState;
        if (state == null) throw new IllegalStateException("Server configuration is not initialized");
        return state.bundle;
    }

    public static void installClient(ConfigBundle bundle) { clientState = Objects.requireNonNull(bundle); }
    public static boolean hasClientSnapshot() { return clientState != null; }
    public static void clearClient() { clientState = null; }
    public static void setClientThread(BooleanSupplier predicate) { clientThread = Objects.requireNonNull(predicate); }
    public static void setClientMode(Supplier<String> supplier) { clientMode = Objects.requireNonNull(supplier); }

    public static int killerDividend(GameWorldComponent game) {
        int value = WyspiaExpress.MODE_CONFIG.killerDividend();
        return value == -1 ? game.getKillerDividend() : value;
    }
    public static int vigilanteDividend(GameWorldComponent game) {
        int value = WyspiaExpress.MODE_CONFIG.vigilanteDividend();
        return value == -1 ? game.getVigilanteDividend() : value;
    }

    private record ServerState(MinecraftServer server, ConfigBundle bundle) {}
}
