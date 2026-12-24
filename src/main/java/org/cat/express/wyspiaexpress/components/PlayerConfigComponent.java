package org.cat.express.wyspiaexpress.components;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;

public final class PlayerConfigComponent implements AutoSyncedComponent {
    public static final ComponentKey<PlayerConfigComponent> KEY = ComponentRegistry.getOrCreate(
            Identifier.of(WyspiaExpress.MOD_ID, "player_config"), PlayerConfigComponent.class);

    public enum Option {
        AVOID_KILLER, AVOID_NEUTRAL, AUTO_JOIN, SPECTATOR_INFO, PRONOUN_LABELS, HIGHLIGHT_VENTS, HIGHLIGHT_FRESH_AIR;

        public boolean isAdmin() { return this == HIGHLIGHT_VENTS || this == HIGHLIGHT_FRESH_AIR; }
    }

    public enum Pronouns implements StringIdentifiable {
        SHE_HER("she-her", "♀", 0xF4A9CA),
        HE_HIM("he-him", "♂", 0x88C7FF),
        THEY_THEM("they-them", "🜬", 0xCDB8F5),
        ASK("ask", "?", 0xF2CE80),
        ANY("any", "∞", 0x9FE0C0),
        NONE("none", "", 0);

        private static final EnumCodec<Pronouns> CODEC = StringIdentifiable.createCodec(Pronouns::values);
        private final String id;
        private final Text badge;

        Pronouns(String id, String symbol, int color) {
            this.id = id;
            this.badge = Text.literal(symbol).styled(style -> style.withColor(color).withItalic(false)
                    .withFont(Identifier.of(WyspiaExpress.MOD_ID, "pronoun_symbols")));
        }

        public Text label() {
            return Text.translatable("gui.wyspiaexpress.player_config.pronouns." + id);
        }

        public Text withBadge(Text name, boolean showLabel) {
            if (this == NONE) return name;
            var result = name.copy().append(" ").append(badge);
            return showLabel ? result.append(" ").append(label()) : result;
        }

        @Override public String asString() { return id; }

        public static Pronouns fromId(String id) { return CODEC.byId(id.replace('_', '-'), NONE); }
    }

    private final PlayerEntity player;
    private boolean avoidKiller;
    private boolean avoidNeutral;
    private boolean autoJoin;
    private boolean spectatorInfo = true;
    private boolean pronounLabels;
    private boolean highlightVents;
    private boolean highlightFreshAir;
    private Pronouns pronouns = Pronouns.NONE;

    public PlayerConfigComponent(PlayerEntity player) { this.player = player; }

    public boolean avoidKiller() { return avoidKiller; }
    public boolean avoidNeutral() { return avoidNeutral; }
    public boolean autoJoin() { return autoJoin; }
    public boolean spectatorInfo() { return spectatorInfo; }
    public Pronouns pronouns() { return pronouns; }
    public void setPronouns(Pronouns pronouns) {
        this.pronouns = pronouns;
        sync();
    }

    public boolean isEnabled(Option option) {
        return switch (option) {
            case AVOID_KILLER -> avoidKiller;
            case AVOID_NEUTRAL -> avoidNeutral;
            case AUTO_JOIN -> autoJoin;
            case SPECTATOR_INFO -> spectatorInfo;
            case PRONOUN_LABELS -> pronounLabels;
            case HIGHLIGHT_VENTS -> highlightVents;
            case HIGHLIGHT_FRESH_AIR -> highlightFreshAir;
        };
    }

    public static boolean canEdit(PlayerEntity player, Option option) {
        if (option.isAdmin()) return player.hasPermissionLevel(1);
        return option == Option.SPECTATOR_INFO || option == Option.PRONOUN_LABELS || player.isSpectator()
                || !GameWorldComponent.KEY.get(player.getWorld()).isRunning();
    }

    public void set(Option option, boolean enabled) {
        switch (option) {
            case AVOID_KILLER -> avoidKiller = enabled;
            case AVOID_NEUTRAL -> avoidNeutral = enabled;
            case AUTO_JOIN -> autoJoin = enabled;
            case SPECTATOR_INFO -> spectatorInfo = enabled;
            case PRONOUN_LABELS -> pronounLabels = enabled;
            case HIGHLIGHT_VENTS -> highlightVents = enabled;
            case HIGHLIGHT_FRESH_AIR -> highlightFreshAir = enabled;
        }
        sync();
    }

    public void sync() { KEY.sync(player); }

    @Override
    public boolean shouldSyncWith(ServerPlayerEntity recipient) {
        return recipient == player;
    }

    @Override
    public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        tag.putBoolean("avoidKiller", avoidKiller);
        tag.putBoolean("avoidNeutral", avoidNeutral);
        tag.putBoolean("autoJoin", autoJoin);
        tag.putBoolean("spectatorInfo", spectatorInfo);
        tag.putBoolean("pronounLabels", pronounLabels);
        tag.putBoolean("highlightVents", highlightVents);
        tag.putBoolean("highlightFreshAir", highlightFreshAir);
        tag.putString("pronouns", pronouns.asString());
    }

    @Override
    public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        avoidKiller = tag.getBoolean("avoidKiller");
        avoidNeutral = tag.getBoolean("avoidNeutral");
        autoJoin = tag.getBoolean("autoJoin");
        spectatorInfo = !tag.contains("spectatorInfo") || tag.getBoolean("spectatorInfo");
        pronounLabels = tag.getBoolean("pronounLabels");
        highlightVents = tag.getBoolean("highlightVents");
        highlightFreshAir = tag.getBoolean("highlightFreshAir");
        pronouns = Pronouns.fromId(tag.getString("pronouns"));
    }
}
