package org.cat.express.wyspiaexpress.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.config.GameConfigs;
import org.cat.express.wyspiaexpress.items.TpReadyItem;

import java.io.IOException;

public final class LobbyTeleportCommand {
    private LobbyTeleportCommand() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher,
                                CommandRegistryAccess registryAccess,
                                CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(CommandManager.literal("lobbyTeleport")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.literal("add")
                        .then(CommandManager.argument("name", StringArgumentType.greedyString())
                                .executes(LobbyTeleportCommand::add))));
    }

    private static int add(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        var source = context.getSource();
        var player = source.getPlayerOrThrow();
        String name = StringArgumentType.getString(context, "name").strip();
        if (name.isEmpty()) {
            source.sendError(Text.translatable("commands.wyspiaexpress.lobby_teleport.blank_name"));
            return 0;
        }
        if (TpReadyItem.isReadyAreaName(name)) {
            source.sendError(Text.translatable("commands.wyspiaexpress.lobby_teleport.ready_area_reserved"));
            return 0;
        }

        String position = player.getX() + ", " + player.getY() + ", " + player.getZ() + ", "
                + player.getYaw() + ", " + player.getPitch() + ", " + player.getWorld().getRegistryKey().getValue();
        try {
            if (!GameConfigs.addTeleportLocation(name, position)) {
                source.sendError(Text.translatable("commands.wyspiaexpress.lobby_teleport.duplicate", name));
                return 0;
            }
        } catch (IOException | IllegalArgumentException e) {
            WyspiaExpress.LOGGER.warn("Could not save lobby teleport location {}", name, e);
            source.sendError(Text.translatable("commands.wyspiaexpress.lobby_teleport.save_failed"));
            return 0;
        }
        source.sendFeedback(() -> Text.translatable("commands.wyspiaexpress.lobby_teleport.saved", name), false);
        return 1;
    }
}
