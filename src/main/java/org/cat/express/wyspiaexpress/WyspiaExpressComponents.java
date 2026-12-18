package org.cat.express.wyspiaexpress;

import org.cat.express.wyspiaexpress.components.roles.LoversComponent;
import org.cat.express.wyspiaexpress.components.roles.HitmanComponent;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.BsXinQin.kinswathe.entities.CaptureDeviceEntity;
import org.cat.express.wyspiaexpress.components.*;
import org.cat.express.wyspiaexpress.components.roles.LichReviveComponent;
import org.cat.express.wyspiaexpress.components.roles.PlayerCultistComponent;
import org.jetbrains.annotations.NotNull;
import org.ladysnake.cca.api.v3.entity.EntityComponentFactoryRegistry;
import org.ladysnake.cca.api.v3.entity.EntityComponentInitializer;
import org.ladysnake.cca.api.v3.entity.RespawnCopyStrategy;
import org.ladysnake.cca.api.v3.world.WorldComponentFactoryRegistry;
import org.ladysnake.cca.api.v3.world.WorldComponentInitializer;

public class WyspiaExpressComponents implements EntityComponentInitializer, WorldComponentInitializer{
    @Override
    public void registerEntityComponentFactories(@NotNull EntityComponentFactoryRegistry registry) {
        registry.beginRegistration(PlayerEntity.class, PlayerShopComponent.KEY).respawnStrategy(RespawnCopyStrategy.ALWAYS_COPY).end(PlayerShopComponent::new);
        registry.beginRegistration(PlayerEntity.class, HitmanComponent.KEY).respawnStrategy(RespawnCopyStrategy.NEVER_COPY).end(HitmanComponent::new);
        registry.beginRegistration(PlayerEntity.class, PlayerConfigComponent.KEY).respawnStrategy(RespawnCopyStrategy.ALWAYS_COPY).end(PlayerConfigComponent::new);
        registry.beginRegistration(PlayerEntity.class, ItemCooldownComponent.KEY).respawnStrategy(RespawnCopyStrategy.NEVER_COPY).end(ItemCooldownComponent::new);
        registry.beginRegistration(PlayerEntity.class, PlayerTaskComponent.KEY).respawnStrategy(RespawnCopyStrategy.NEVER_COPY).end(PlayerTaskComponent::new);
        registry.beginRegistration(PlayerEntity.class, GuesserComponent.KEY).respawnStrategy(RespawnCopyStrategy.NEVER_COPY).end(GuesserComponent::new);
        registry.beginRegistration(PlayerEntity.class, AbilityCooldownComponent.KEY).respawnStrategy(RespawnCopyStrategy.NEVER_COPY).end(AbilityCooldownComponent::new);
        registry.beginRegistration(PlayerEntity.class, KillerGoldComponent.KEY).respawnStrategy(RespawnCopyStrategy.ALWAYS_COPY).end(KillerGoldComponent::new);
        registry.beginRegistration(PlayerEntity.class, PlayerDepressedComponent.KEY).respawnStrategy(RespawnCopyStrategy.NEVER_COPY).end(PlayerDepressedComponent::new);
        registry.beginRegistration(PlayerEntity.class, PlayerFreezeComponent.KEY).respawnStrategy(RespawnCopyStrategy.NEVER_COPY).end(PlayerFreezeComponent::new);
        registry.beginRegistration(PlayerEntity.class, PlayerRolePickingComponent.KEY).respawnStrategy(RespawnCopyStrategy.NEVER_COPY).end(PlayerRolePickingComponent::new);
        registry.beginRegistration(PlayerEntity.class, PlayerSenseDeadComponent.KEY).respawnStrategy(RespawnCopyStrategy.NEVER_COPY).end(PlayerSenseDeadComponent::new);
        registry.beginRegistration(PlayerEntity.class, PlayerHearDeadComponent.KEY).respawnStrategy(RespawnCopyStrategy.NEVER_COPY).end(PlayerHearDeadComponent::new);
        registry.beginRegistration(PlayerEntity.class, PlayerCultistComponent.KEY).respawnStrategy(RespawnCopyStrategy.NEVER_COPY).end(PlayerCultistComponent::new);
        registry.beginRegistration(PlayerEntity.class, PlayerMovementComponent.KEY).respawnStrategy(RespawnCopyStrategy.NEVER_COPY).end(PlayerMovementComponent::new);

        registry.beginRegistration(CaptureDeviceEntity.class, CaptureDeviceEntityComponent.KEY).respawnStrategy(RespawnCopyStrategy.NEVER_COPY).end(CaptureDeviceEntityComponent::new);
        registry.beginRegistration(PlayerBodyEntity.class, PlayerBodyEntityComponent.KEY).respawnStrategy(RespawnCopyStrategy.NEVER_COPY).end(PlayerBodyEntityComponent::new);
    }
    @Override
    public void registerWorldComponentFactories(@NotNull WorldComponentFactoryRegistry registry) {
        registry.register(JudgeCooldownComponent.KEY, JudgeCooldownComponent::new);
        registry.register(LoversComponent.KEY, LoversComponent::new);
        registry.register(LichReviveComponent.KEY, LichReviveComponent::new);
        registry.register(WorldComponent.KEY, WorldComponent::new);
        registry.register(RoleComponent.KEY, RoleComponent::new);
        registry.register(RoundResultComponent.KEY, RoundResultComponent::new);
    }
}
