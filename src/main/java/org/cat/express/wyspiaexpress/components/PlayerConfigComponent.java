package org.cat.express.wyspiaexpress.components;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;

import java.util.Locale;

public final class PlayerConfigComponent implements AutoSyncedComponent {
    public static final ComponentKey<PlayerConfigComponent> KEY = ComponentRegistry.getOrCreate(
            Identifier.of(WyspiaExpress.MOD_ID, "player_config"), PlayerConfigComponent.class);

    public enum Option { AVOID_KILLER, AVOID_NEUTRAL, AUTO_JOIN, SPECTATOR_INFO }

    public enum Pronouns implements StringIdentifiable {
        HE_HIM(Symbol.MALE), SHE_HER(Symbol.FEMALE), THEY_THEM(Symbol.NEUTRAL),
        HE_THEY(Symbol.MALE, Symbol.NEUTRAL), SHE_THEY(Symbol.FEMALE, Symbol.NEUTRAL), HIDDEN();

        private static final EnumCodec<Pronouns> CODEC = StringIdentifiable.createCodec(Pronouns::values);
        private final Text badge;

        Pronouns(Symbol... symbols) {
            var badge = Text.empty();
            for (Symbol symbol : symbols) badge.append(symbol.text);
            this.badge = badge;
        }

        public Text withBadge(Text label) {
            return this == HIDDEN ? label : label.copy().append(" ").append(badge);
        }

        @Override public String asString() { return name().toLowerCase(Locale.ROOT); }

        public static Pronouns fromId(String id) { return CODEC.byId(id, HIDDEN); }

        private enum Symbol {
            MALE("♂", 0x88C7FF), FEMALE("♀", 0xF4A9CA), NEUTRAL("⚲", 0xCDB8F5);

            private final Text text;

            Symbol(String glyph, int color) {
                text = Text.literal(glyph).styled(style -> style.withColor(color).withItalic(false));
            }
        }
    }

    private final PlayerEntity player;
    private boolean avoidKiller;
    private boolean avoidNeutral;
    private boolean autoJoin;
    private boolean spectatorInfo = true;
    private Pronouns pronouns = Pronouns.HIDDEN;

    public PlayerConfigComponent(PlayerEntity player) { this.player = player; }

    public boolean avoidKiller() { return avoidKiller; }
    public boolean avoidNeutral() { return avoidNeutral; }
    public boolean autoJoin() { return autoJoin; }
    public boolean spectatorInfo() { return spectatorInfo; }
    public Pronouns pronouns() { return pronouns; }
    public void setPronouns(Pronouns pronouns) { this.pronouns = pronouns; }

    public boolean isEnabled(Option option) {
        return switch (option) {
            case AVOID_KILLER -> avoidKiller;
            case AVOID_NEUTRAL -> avoidNeutral;
            case AUTO_JOIN -> autoJoin;
            case SPECTATOR_INFO -> spectatorInfo;
        };
    }

    public static boolean canEdit(PlayerEntity player, Option option) {
        return option == Option.SPECTATOR_INFO || player.isSpectator()
                || !GameWorldComponent.KEY.get(player.getWorld()).isRunning();
    }

    public void set(Option option, boolean enabled) {
        switch (option) {
            case AVOID_KILLER -> avoidKiller = enabled;
            case AVOID_NEUTRAL -> avoidNeutral = enabled;
            case AUTO_JOIN -> autoJoin = enabled;
            case SPECTATOR_INFO -> spectatorInfo = enabled;
        }
        sync();
    }

    public void sync() { KEY.sync(player); }

    @Override
    public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        tag.putBoolean("avoidKiller", avoidKiller);
        tag.putBoolean("avoidNeutral", avoidNeutral);
        tag.putBoolean("autoJoin", autoJoin);
        tag.putBoolean("spectatorInfo", spectatorInfo);
        tag.putString("pronouns", pronouns.asString());
    }

    @Override
    public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        avoidKiller = tag.getBoolean("avoidKiller");
        avoidNeutral = tag.getBoolean("avoidNeutral");
        autoJoin = tag.getBoolean("autoJoin");
        spectatorInfo = !tag.contains("spectatorInfo") || tag.getBoolean("spectatorInfo");
        pronouns = Pronouns.fromId(tag.getString("pronouns"));
    }
}
