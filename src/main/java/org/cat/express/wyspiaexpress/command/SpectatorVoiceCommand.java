package org.cat.express.wyspiaexpress.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.components.roles.LoversComponent;
import org.cat.express.wyspiaexpress.voicechat.SpectatorVoiceService;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.IntStream;

public final class SpectatorVoiceCommand {
    private SpectatorVoiceCommand() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher,
                                CommandRegistryAccess registryAccess,
                                CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(CommandManager.literal("sv")
                .then(CommandManager.literal("join")
                        .then(CommandManager.argument("index", IntegerArgumentType.integer(0))
                                .suggests(SpectatorVoiceCommand::suggestIndexes)
                                .executes(SpectatorVoiceCommand::join))
                        .then(CommandManager.literal("hacker")
                                .requires(source -> source.hasPermissionLevel(2))
                                .executes(context -> joinSpecial(context, HACKER)))
                        .then(CommandManager.literal("lovers")
                                .requires(source -> source.hasPermissionLevel(2))
                                .executes(context -> joinSpecial(context, ONLY_LOVERS))
                                .then(CommandManager.argument("lover", EntityArgumentType.player())
                                        .suggests(SpectatorVoiceCommand::suggestLovers)
                                        .executes(context -> joinSpecial(context, loversOf(context))))))
                .then(CommandManager.literal("leave")
                        .executes(SpectatorVoiceCommand::leave))
                .then(CommandManager.literal("drag")
                        .requires(source -> source.hasPermissionLevel(2))
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(context -> drag(context, null))
                                .then(CommandManager.argument("index", IntegerArgumentType.integer(0))
                                        .suggests(SpectatorVoiceCommand::suggestIndexes)
                                        .executes(context -> drag(context,
                                                IntegerArgumentType.getInteger(context, "index"))))
                                .then(CommandManager.literal("hacker")
                                        .executes(context -> dragSpecial(context, HACKER)))
                                .then(CommandManager.literal("lovers")
                                        .executes(context -> dragSpecial(context, ONLY_LOVERS))
                                        .then(CommandManager.argument("lover", EntityArgumentType.player())
                                                .suggests(SpectatorVoiceCommand::suggestLovers)
                                                .executes(context -> dragSpecial(context, loversOf(context))))))));
    }

    /** A role's private voice chat: how to enter it and how to name it in feedback. */
    private record SpecialChat(Function<ServerPlayerEntity, SpectatorVoiceService.Result> join, Text name) {}

    private static final SpecialChat HACKER = new SpecialChat(SpectatorVoiceService::joinHacker,
            Text.literal("the Hacker voice chat"));
    private static final SpecialChat ONLY_LOVERS = new SpecialChat(
            player -> SpectatorVoiceService.joinLovers(player, null), Text.literal("the Lovers voice chat"));

    private static SpecialChat loversOf(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity lover = EntityArgumentType.getPlayer(context, "lover");
        return new SpecialChat(player -> SpectatorVoiceService.joinLovers(player, lover.getUuid()),
                Text.literal("the Lovers voice chat of ").append(lover.getDisplayName()));
    }

    private static CompletableFuture<Suggestions> suggestIndexes(CommandContext<ServerCommandSource> context,
                                                                 SuggestionsBuilder builder) {
        return CommandSource.suggestMatching(IntStream.rangeClosed(0, WyspiaExpress.SERVER_CONFIG.extraSpectatorsVoicechat())
                .mapToObj(Integer::toString), builder);
    }

    /** Names the current Lovers, except to operators who are playing: it would reveal the roles. */
    private static CompletableFuture<Suggestions> suggestLovers(CommandContext<ServerCommandSource> context,
                                                                SuggestionsBuilder builder) {
        ServerCommandSource source = context.getSource();
        if (source.getPlayer() != null && !GameFunctions.isPlayerSpectatingOrCreative(source.getPlayer())) {
            return builder.buildFuture();
        }
        return CommandSource.suggestMatching(LoversComponent.KEY.get(source.getWorld()).getPhoneCouples().stream()
                .flatMap(List::stream)
                .map(source.getServer().getPlayerManager()::getPlayer)
                .filter(Objects::nonNull)
                .map(lover -> lover.getGameProfile().getName()), builder);
    }

    // Special chats give no operator broadcast: operators who are playing would learn about the roles.
    private static int joinSpecial(CommandContext<ServerCommandSource> context, SpecialChat chat) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        if (!GameFunctions.isPlayerSpectatingOrCreative(player)) {
            context.getSource().sendError(Text.literal("Command reserved for spectators!"));
            return 0;
        }
        if (!reportResult(context.getSource(), chat.join().apply(player), player)) return 0;
        context.getSource().sendFeedback(() -> Text.literal("Joined ").append(chat.name()).append("."), false);
        return 1;
    }

    private static int dragSpecial(CommandContext<ServerCommandSource> context, SpecialChat chat) throws CommandSyntaxException {
        ServerPlayerEntity player = EntityArgumentType.getPlayer(context, "player");
        if (!reportResult(context.getSource(), chat.join().apply(player), player)) return 0;
        context.getSource().sendFeedback(() -> Text.literal("Moved ").append(player.getDisplayName())
                .append(" to ").append(chat.name()).append("."), false);
        return 1;
    }

    private static int join(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        if (!GameFunctions.isPlayerSpectatingOrCreative(player)) {
            context.getSource().sendError(Text.literal("Command reserved for spectators!"));
            return 0;
        }
        int index = IntegerArgumentType.getInteger(context, "index");
        if (!reportResult(context.getSource(), SpectatorVoiceService.join(player.getUuid(), index), player)) return 0;
        context.getSource().sendFeedback(() -> Text.literal("Joined spectator voice group " + index + "."), true);
        return 1;
    }

    private static int leave(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        if (!reportResult(context.getSource(), SpectatorVoiceService.leave(player.getUuid()), player)) return 0;
        context.getSource().sendFeedback(() -> Text.literal("Left spectator voice chat."), false);
        return 1;
    }

    private static int drag(CommandContext<ServerCommandSource> context, Integer index) throws CommandSyntaxException {
        ServerPlayerEntity player = EntityArgumentType.getPlayer(context, "player");
        SpectatorVoiceService.Result result = index == null ? SpectatorVoiceService.leave(player.getUuid())
                : SpectatorVoiceService.join(player.getUuid(), index);
        if (!reportResult(context.getSource(), result, player)) return 0;
        context.getSource().sendFeedback(() -> index == null
                ? Text.literal("Removed ").append(player.getDisplayName()).append(" from spectator voice chat.")
                : Text.literal("Moved ").append(player.getDisplayName()).append(" to spectator voice group " + index + "."), true);
        return 1;
    }

    private static boolean reportResult(ServerCommandSource source, SpectatorVoiceService.Result result,
                                        ServerPlayerEntity player) {
        if (result == SpectatorVoiceService.Result.SUCCESS) return true;
        source.sendError(switch (result) {
            case UNAVAILABLE -> Text.literal("Simple Voice Chat is not available right now.");
            case NOT_CONNECTED -> Text.literal("").append(player.getDisplayName()).append(" is not connected to voice chat.");
            case INVALID_INDEX -> Text.literal("Spectator voice group index must be between 0 and "
                    + WyspiaExpress.SERVER_CONFIG.extraSpectatorsVoicechat() + ".");
            case GROUP_UNAVAILABLE -> Text.literal("Could not create or resolve the spectator voice group.");
            case NO_HACKER -> Text.literal("There is no Hacker voice chat right now.");
            case NO_LOVERS -> Text.literal("There is no such Lovers voice chat right now.");
            case SEVERAL_LOVERS -> Text.literal("There are several Lovers couples. Add the name of one of the Lovers.");
            case SUCCESS -> throw new IllegalStateException("Successful voice operation has no error");
        });
        return false;
    }
}
