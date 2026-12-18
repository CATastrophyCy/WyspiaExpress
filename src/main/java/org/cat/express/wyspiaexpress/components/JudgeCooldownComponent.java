package org.cat.express.wyspiaexpress.components;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class JudgeCooldownComponent implements AutoSyncedComponent {
    public static final ComponentKey<JudgeCooldownComponent> KEY = ComponentRegistry.getOrCreate(
            Identifier.of(WyspiaExpress.MOD_ID, "judge_cooldowns"), JudgeCooldownComponent.class);

    private final World world;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public JudgeCooldownComponent(World world) {
        this.world = world;
    }

    public int getRemaining(UUID target) {
        return (int) Math.max(0, cooldowns.getOrDefault(target, 0L) - world.getTime());
    }

    public void startCooldown(UUID target, int ticks) {
        cooldowns.put(target, world.getTime() + ticks);
        KEY.sync(world);
    }

    public void reset() {
        if (cooldowns.isEmpty()) return;
        cooldowns.clear();
        KEY.sync(world);
    }

    @Override
    public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        cooldowns.forEach((target, expiry) -> {
            if (expiry > world.getTime()) tag.putLong(target.toString(), expiry);
        });
    }

    @Override
    public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        cooldowns.clear();
        for (String target : tag.getKeys()) cooldowns.put(UUID.fromString(target), tag.getLong(target));
    }
}
