package org.cat.express.wyspiaexpress.components.roles;

import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import dev.doctor4t.wathe.cca.PlayerPoisonComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.Noellesroles;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.WyspiaExpressRoles;
import org.cat.express.wyspiaexpress.components.AbilityCooldownComponent;
import org.cat.express.wyspiaexpress.components.PlayerShopComponent;
import org.cat.express.wyspiaexpress.config.ShopConfig;
import org.cat.express.wyspiaexpress.shop.ShopUtil;
import org.cat.express.wyspiaexpress.util.GameUtil;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

import java.util.EnumSet;
import java.util.Objects;
import java.util.UUID;

public final class HitmanComponent implements AutoSyncedComponent, ServerTickingComponent {
    public static final ComponentKey<HitmanComponent> KEY = ComponentRegistry.getOrCreate(
            Identifier.of(WyspiaExpress.MOD_ID, "hitman"), HitmanComponent.class);
    public enum TargetStatus { PROTECTED, IN_LOVE, POISONED, DELUDED }

    private final PlayerEntity player;
    private UUID target;
    private String targetName = "";
    private boolean firstTarget;
    private boolean stage2;
    private boolean hasRerollTarget;
    private PlayerMoodComponent.Task targetTask;
    private EnumSet<TargetStatus> targetStatuses = EnumSet.noneOf(TargetStatus.class);

    public HitmanComponent(PlayerEntity player) { this.player = player; }
    public boolean isStage2() { return stage2; }
    public boolean hasRerollTarget() { return hasRerollTarget; }
    public PlayerMoodComponent.Task getTargetTask() { return targetTask; }
    public boolean hasTargetStatus(TargetStatus status) { return targetStatuses.contains(status); }
    public boolean isTarget(PlayerEntity other) { return other.getUuid().equals(target); }
    public UUID target() { return target; }
    public Text targetName() { return target == null ? Text.translatable("hud.wyspiaexpress.hitman.no_target") : Text.literal(targetName); }

    public void onAssign() {
        stage2 = false;
        firstTarget = true;
        selectTarget(false);
        KEY.sync(player);
    }

    public void reset() {
        if (target == null && !stage2 && !firstTarget) return;
        clearTarget();
        hasRerollTarget = false;
        firstTarget = false;
        stage2 = false;
        KEY.sync(player);
    }

    private void clearTarget() {
        target = null;
        targetName = "";
        targetTask = null;
        targetStatuses.clear();
    }

    public void rerollTarget(AbilityCooldownComponent ability) {
        var config = WyspiaExpress.ROLES_CONFIG.roleConfig.hitmanConfig;
        if (!config.enableTargetReroll()) return;
        int cost = config.targetRerollCost();
        if (dev.doctor4t.wathe.cca.PlayerShopComponent.KEY.get(player).balance < cost) {
            player.sendMessage(Text.translatable("tip.wyspiaexpress.ability.not_enough_money", cost), true);
            return;
        }
        if (!selectTarget(true)) {
            player.sendMessage(Text.translatable("message.wyspiaexpress.hitman.no_reroll_target"), true);
            return;
        }
        ShopUtil.addCoin(player, -cost);
        ability.setAbilityCooldown(config.targetRerollCooldown());
        KEY.sync(player);
    }

    private boolean selectTarget(boolean reroll) {
        var game = GameWorldComponent.KEY.get(player.getWorld());
        var candidates = player.getWorld().getPlayers().stream()
                .filter(other -> canTarget(game, other) && (!reroll || !isTarget(other))).toList();
        if (firstTarget) {
            var preferred = candidates.stream().filter(other -> {
                var role = game.getRole(other);
                return role != WatheRoles.VIGILANTE && role != Noellesroles.BETTER_VIGILANTE;
            }).toList();
            if (!preferred.isEmpty()) candidates = preferred;
        }
        var civilians = candidates.stream().filter(game::isInnocent).toList();
        var pool = civilians.isEmpty() ? candidates : civilians;
        if (pool.isEmpty()) {
            boolean hadRerollTarget = hasRerollTarget;
            if (!reroll) clearTarget();
            hasRerollTarget = false;
            if (reroll && hadRerollTarget) KEY.sync(player, this, recipient -> recipient == player);
            return false;
        }
        PlayerEntity chosen = pool.get(player.getRandom().nextInt(pool.size()));
        firstTarget = false;
        target = chosen.getUuid();
        targetName = chosen.getGameProfile().getName();
        targetTask = getTask(chosen);
        targetStatuses = getStatuses(chosen, game);
        updateRerollTarget(game);
        return true;
    }

    private boolean canTarget(GameWorldComponent game, PlayerEntity other) {
        return other != player && GameFunctions.isPlayerAliveAndSurvival(other) && game.getRole(other) != null;
    }

    private boolean updateRerollTarget(GameWorldComponent game) {
        boolean available = WyspiaExpress.ROLES_CONFIG.roleConfig.hitmanConfig.enableTargetReroll()
                && player.getWorld().getPlayers().stream().anyMatch(other -> canTarget(game, other) && !isTarget(other));
        if (hasRerollTarget == available) return false;
        hasRerollTarget = available;
        return true;
    }

    private static PlayerMoodComponent.Task getTask(PlayerEntity player) {
        return PlayerMoodComponent.KEY.get(player).tasks.keySet().stream().findFirst().orElse(null);
    }

    private static EnumSet<TargetStatus> getStatuses(PlayerEntity target, GameWorldComponent game) {
        var statuses = EnumSet.noneOf(TargetStatus.class);
        if (GameUtil.hasProtection(target) || LoversComponent.KEY.get(target.getWorld()).getLives(target.getUuid()) > 1) statuses.add(TargetStatus.PROTECTED);
        if (LoversComponent.isLover(game.getRole(target))) statuses.add(TargetStatus.IN_LOVE);
        var poison = PlayerPoisonComponent.KEY.get(target);
        if (poison.poisonTicks > 0) {
            statuses.add(GameUtil.isDeluded(poison) ? TargetStatus.DELUDED : TargetStatus.POISONED);
        }
        return statuses;
    }

    private void onDeath(PlayerEntity victim, PlayerEntity killer, Identifier deathReason) {
        boolean targetDied = isTarget(victim);
        if (killer == player) {
            if (targetDied) {
                boolean advancing = !stage2;
                stage2 = true;
                ShopUtil.addCoin(player, WyspiaExpress.ROLES_CONFIG.roleConfig.hitmanConfig.targetReward());
                player.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.8f, 1.1f);
                if (advancing) {
                    var config = WyspiaExpress.ROLES_CONFIG.roleConfig.hitmanConfig;
                    PlayerShopComponent.KEY.get(player).setShop(config.basic.enableShop()
                            ? ShopConfig.fromStrings(config.stage2ShopEntries()) : java.util.List.of());
                    player.sendMessage(Text.translatable("message.wyspiaexpress.hitman.stage2"), false);
                }
            } else if (!stage2 && !Noellesroles.VOODOO_MAGIC_DEATH_REASON.equals(deathReason)) {
                player.sendMessage(Text.translatable("message.wyspiaexpress.hitman.wrong_kill"), false);
                GameFunctions.killPlayer(player, true, null, deathReason);
                return;
            }
        }
        if (targetDied) {
            selectTarget(false);
            KEY.sync(player);
        }
    }

    public static void onPlayerDeath(PlayerEntity victim, PlayerEntity killer, Identifier deathReason) {
        var game = GameWorldComponent.KEY.get(victim.getWorld());
        if (!game.isRunning()) return;
        for (PlayerEntity hitman : victim.getWorld().getPlayers()) {
            if (game.isRole(hitman, WyspiaExpressRoles.HITMAN) && GameFunctions.isPlayerAliveAndSurvival(hitman))
                KEY.get(hitman).onDeath(victim, killer, deathReason);
        }
    }

    @Override public void serverTick() {
        var game = GameWorldComponent.KEY.get(player.getWorld());
        if (player.getWorld().getTime() % 20 != 0 || !game.isRunning()
                || !game.isRole(player, WyspiaExpressRoles.HITMAN) || !GameFunctions.isPlayerAliveAndSurvival(player)) return;
        // Also catches targets that disconnected while this Hitman was offline.
        PlayerEntity current = target == null ? null : player.getWorld().getPlayerByUuid(target);
        if (GameFunctions.isPlayerEliminated(current)) {
            UUID previous = target;
            boolean previousAvailability = hasRerollTarget;
            selectTarget(false);
            if (!Objects.equals(previous, target)) KEY.sync(player);
            else if (previousAvailability != hasRerollTarget) KEY.sync(player, this, recipient -> recipient == player);
            return;
        }

        var task = getTask(current);
        var statuses = getStatuses(current, game);
        boolean taskChanged = task != targetTask;
        boolean availabilityChanged = updateRerollTarget(game);
        if (!taskChanged && !availabilityChanged && statuses.equals(targetStatuses)) return;
        targetTask = task;
        targetStatuses = statuses;
        if (taskChanged) KEY.sync(player);
        else KEY.sync(player, this, recipient -> recipient == player);
    }

    @Override public void writeSyncPacket(RegistryByteBuf buf, ServerPlayerEntity recipient) {
        NbtCompound tag = new NbtCompound();
        writeToNbt(tag, buf.getRegistryManager());
        if (recipient == player) tag.putBoolean("hasRerollTarget", hasRerollTarget);
        else tag.remove("targetStatuses");
        buf.writeNbt(tag);
    }

    @Override public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        if (target != null) tag.putUuid("target", target);
        tag.putString("targetName", targetName);
        if (firstTarget) tag.putBoolean("awaitingFirstTarget", true);
        tag.putBoolean("stage2", stage2);
        if (targetTask != null) tag.putString("targetTask", targetTask.name());
        if (!targetStatuses.isEmpty()) {
            NbtCompound statuses = new NbtCompound();
            for (TargetStatus status : targetStatuses) statuses.putBoolean(status.name(), true);
            tag.put("targetStatuses", statuses);
        }
    }

    @Override public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        target = tag.containsUuid("target") ? tag.getUuid("target") : null;
        targetName = tag.getString("targetName");
        firstTarget = tag.getBoolean("awaitingFirstTarget");
        stage2 = tag.getBoolean("stage2");
        hasRerollTarget = tag.getBoolean("hasRerollTarget");
        targetTask = tag.contains("targetTask") ? PlayerMoodComponent.Task.valueOf(tag.getString("targetTask")) : null;
        targetStatuses.clear();
        var statuses = tag.getCompound("targetStatuses");
        for (TargetStatus status : TargetStatus.values()) {
            if (statuses.getBoolean(status.name())) targetStatuses.add(status);
        }
    }
}
