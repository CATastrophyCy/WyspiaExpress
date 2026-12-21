package org.cat.express.wyspiaexpress.client.util;

import com.mojang.authlib.GameProfile;
import dev.doctor4t.wathe.client.WatheClient;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.agmas.noellesroles.ConfigWorldComponent;
import org.agmas.noellesroles.client.NoellesrolesClient;
import org.agmas.noellesroles.morphling.MorphlingPlayerComponent;
import org.cat.express.wyspiaexpress.components.PlayerConfigComponent;
import org.cat.express.wyspiaexpress.components.PlayerConfigComponent.Pronouns;
import org.cat.express.wyspiaexpress.components.RoundResultComponent;
import org.cat.express.wyspiaexpress.packets.PronounsS2CPacket;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PlayerProfileUtil {
    private static Map<UUID, GameProfile> roster = Map.of();
    private static final Map<UUID, PlayerListEntry> skins = new HashMap<>();
    private static final Map<UUID, Pronouns> pronouns = new HashMap<>();

    private PlayerProfileUtil() {}

    public static void registerPronouns() {
        ClientPlayNetworking.registerGlobalReceiver(PronounsS2CPacket.ID, (packet, context) ->
                packet.players().forEach((id, preset) -> {
                    if (preset == Pronouns.NONE) pronouns.remove(id);
                    else pronouns.put(id, preset);
                }));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> pronouns.clear());
    }

    public static Pronouns getPronouns(UUID player) {
        var self = MinecraftClient.getInstance().player;
        if (self != null && self.getUuid().equals(player)) return PlayerConfigComponent.KEY.get(self).pronouns();
        return pronouns.getOrDefault(player, Pronouns.NONE);
    }

    public static Text withPronouns(Text name, UUID player) {
        Pronouns preset = getPronouns(player);
        if (preset == Pronouns.NONE || name.getStyle().isObfuscated() || name.getString().isBlank()) return name;
        var viewer = MinecraftClient.getInstance().player;
        return preset.withBadge(name, viewer != null
                && PlayerConfigComponent.KEY.get(viewer).isEnabled(PlayerConfigComponent.Option.PRONOUN_LABELS));
    }

    public static SkinTextures skin(GameProfile profile) {
        var current = RoundResultComponent.KEY.get(MinecraftClient.getInstance().world).profiles();
        if (roster != current) { roster = current; skins.clear(); }
        return skins.computeIfAbsent(profile.getId(), id -> new PlayerListEntry(profile, false)).getSkinTextures();
    }

    public static GameProfile morph(PlayerEntity player) {
        // Keep Noelle's existing depressed-player hallucinations ahead of Morphling disguises.
        if (WatheClient.moodComponent != null && WatheClient.moodComponent.isLowerThanDepressed()
                && ConfigWorldComponent.KEY.get(player.getWorld()).insaneSeesMorphs
                && NoellesrolesClient.SHUFFLED_PLAYER_ENTRIES_CACHE != null
                && NoellesrolesClient.SHUFFLED_PLAYER_ENTRIES_CACHE.containsKey(player.getUuid())) return null;
        var morph = MorphlingPlayerComponent.KEY.get(player);
        return morph.getMorphTicks() > 0 ? RoundResultComponent.KEY.get(player.getWorld()).profile(morph.disguise) : null;
    }
}
