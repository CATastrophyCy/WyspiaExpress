package org.cat.express.wyspiaexpress.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.doctor4t.wathe.game.GameConstants.DeathReasons;
import dev.doctor4t.wathe.index.WatheEntities;
import net.minecraft.block.entity.SkullBlockEntity;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.coroner.BodyDeathReasonComponent;
import org.cat.express.wyspiaexpress.components.PlayerBodyEntityComponent;

import java.util.Map;

public final class SpawnCorpseCommand {
    private static final Map<String, Identifier> REASONS = Map.of(
            "unknown", DeathReasons.GENERIC,
            "knife", DeathReasons.KNIFE,
            "gun", DeathReasons.GUN,
            "bat", DeathReasons.BAT,
            "grenade", DeathReasons.GRENADE,
            "poison", DeathReasons.POISON,
            "fell_out_of_train", DeathReasons.FELL_OUT_OF_TRAIN);

    private SpawnCorpseCommand() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher,
                                CommandRegistryAccess registryAccess,
                                CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(CommandManager.literal("spawnCorpse")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.argument("player", StringArgumentType.word())
                        .suggests((context, builder) -> CommandSource.suggestMatching(context.getSource().getPlayerNames(), builder))
                        .executes(context -> execute(context, DeathReasons.GENERIC, 1, false))
                        .then(CommandManager.argument("reason", IdentifierArgumentType.identifier())
                                .suggests((context, builder) -> CommandSource.suggestMatching(REASONS.keySet(), builder))
                                .executes(context -> execute(context, getReason(context), 1, false))
                                .then(CommandManager.argument("scale", DoubleArgumentType.doubleArg(0.0625, 16.0))
                                        .executes(context -> execute(context, getReason(context),
                                                DoubleArgumentType.getDouble(context, "scale"), false))
                                        .then(CommandManager.argument("frozen", BoolArgumentType.bool())
                                                .executes(context -> execute(context, getReason(context),
                                                        DoubleArgumentType.getDouble(context, "scale"),
                                                        BoolArgumentType.getBool(context, "frozen"))))))));
    }

    private static Identifier getReason(CommandContext<ServerCommandSource> context) {
        Identifier id = IdentifierArgumentType.getIdentifier(context, "reason");
        return id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) ? REASONS.getOrDefault(id.getPath(), id) : id;
    }

    private static int execute(CommandContext<ServerCommandSource> context, Identifier reason, double scale, boolean frozen) {
        var source = context.getSource();
        String name = StringArgumentType.getString(context, "player");
        var player = source.getServer().getPlayerManager().getPlayer(name);
        if (player != null) return spawn(source, player.getGameProfile(), reason, scale, frozen);

        SkullBlockEntity.fetchProfileByName(name).whenCompleteAsync((profile, error) -> {
            if (error != null || profile.isEmpty()) {
                source.sendError(Text.translatable("commands.spawncorpse.profile_missing", name));
                return;
            }
            spawn(source, profile.get(), reason, scale, frozen);
        }, source.getServer());
        return 1;
    }

    private static int spawn(ServerCommandSource source, GameProfile profile, Identifier reason, double scale, boolean frozen) {
        var world = source.getWorld();
        var body = WatheEntities.PLAYER_BODY.create(world);
        if (body == null) return 0;

        body.setPlayerUuid(profile.getId());
        body.getAttributeInstance(EntityAttributes.GENERIC_SCALE).setBaseValue(scale);
        var pos = source.getPosition();
        float yaw = source.getRotation().y;
        body.refreshPositionAndAngles(pos.x, pos.y, pos.z, yaw, 0);
        body.setHeadYaw(yaw);
        var corpse = PlayerBodyEntityComponent.KEY.get(body);
        corpse.setProfile(profile);
        corpse.setFrozen(frozen);
        BodyDeathReasonComponent.KEY.get(body).deathReason = reason;
        org.BsXinQin.kinswathe.component.BodyDeathReasonComponent.KEY.get(body).deathReason = reason;
        if (!world.spawnEntity(body)) {
            source.sendError(Text.translatable("commands.spawncorpse.failed"));
            return 0;
        }
        source.sendFeedback(() -> Text.translatable("commands.spawncorpse.success", profile.getName(), reason.toString(), scale), true);
        return 1;
    }
}
