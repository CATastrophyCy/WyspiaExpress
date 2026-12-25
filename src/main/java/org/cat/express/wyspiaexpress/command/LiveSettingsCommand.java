package org.cat.express.wyspiaexpress.command;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import org.cat.express.wyspiaexpress.packets.LiveSettingsC2SPacket;

public final class LiveSettingsCommand {
    private LiveSettingsCommand() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher,
                                CommandRegistryAccess registryAccess,
                                CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(CommandManager.literal("liveSettings")
                .requires(source -> source.hasPermissionLevel(LiveSettingsC2SPacket.PERMISSION_LEVEL))
                .executes(context -> {
                    LiveSettingsC2SPacket.open(context.getSource().getPlayerOrThrow());
                    return 1;
                }));
    }
}
