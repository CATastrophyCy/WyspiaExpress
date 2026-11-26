package org.cat.express.wyspiaexpress.components;

import com.mojang.authlib.GameProfile;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtOps;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.components.roles.PlayerCultistComponent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;

public class PlayerBodyEntityComponent implements AutoSyncedComponent {
    public static final ComponentKey<PlayerBodyEntityComponent> KEY = ComponentRegistry.getOrCreate(Identifier.of(WyspiaExpress.MOD_ID, "player_body"),
            PlayerBodyEntityComponent.class);
    private final PlayerBodyEntity playerBody;
    private boolean isReported = false;
    private boolean isConverted = false;
    private boolean frozen;
    @Nullable private ProfileComponent profile;
    public PlayerBodyEntityComponent(@NotNull PlayerBodyEntity playerBody) {
        this.playerBody = playerBody;
    }

    public void onCreate(PlayerEntity player) {
        playerBody.getAttributeInstance(EntityAttributes.GENERIC_SCALE).setBaseValue(player.getScale());
        if (PlayerCultistComponent.KEY.get(player).isConverted()) {
            setConverted(true);
        }
    }

    public void sync() {
        KEY.sync(this.playerBody);
    }

    public void reset() {
        isReported = false;
        this.sync();
    }
    public void setReported(boolean reported) {
        isReported = reported;
        this.sync();
    }
    public void setConverted(boolean converted) {
        isConverted = converted;
        this.sync();
    }
    public boolean isConverted() { return isConverted; }
    public boolean isReported() {
        return isReported;
    }

    public void setProfile(GameProfile profile) { this.profile = new ProfileComponent(profile); }

    @Nullable
    public ProfileComponent getProfile() { return profile; }

    public void setFrozen(boolean frozen) { this.frozen = frozen; }

    public boolean isFrozen() { return frozen; }

    @Override
    public void writeToNbt(@NotNull NbtCompound tag, RegistryWrapper.@NotNull WrapperLookup registryLookup) {
        tag.putBoolean("reported", this.isReported);
        tag.putBoolean("converted", this.isConverted);
        if (frozen) tag.putBoolean("frozen", true);
        if (profile != null) tag.put("profile", ProfileComponent.CODEC.encodeStart(NbtOps.INSTANCE, profile).getOrThrow());
    }
    @Override
    public void readFromNbt(@NotNull NbtCompound tag, RegistryWrapper.@NotNull WrapperLookup registryLookup) {
        this.isReported = tag.contains("reported") && tag.getBoolean("reported");
        this.isConverted = tag.contains("converted") && tag.getBoolean("converted");
        frozen = tag.getBoolean("frozen");
        var profileTag = tag.get("profile");
        profile = profileTag == null ? null : ProfileComponent.CODEC.parse(NbtOps.INSTANCE, profileTag).result().orElse(null);
    }
}
