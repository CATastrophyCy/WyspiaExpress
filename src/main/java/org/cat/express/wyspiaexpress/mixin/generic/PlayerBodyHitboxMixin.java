package org.cat.express.wyspiaexpress.mixin.generic;

import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.cat.express.wyspiaexpress.util.CorpseHitbox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(PlayerBodyEntity.class)
public abstract class PlayerBodyHitboxMixin extends LivingEntity {
    @Unique private boolean wyspiaexpress$moving;

    protected PlayerBodyHitboxMixin(EntityType<? extends LivingEntity> entityType, World world) {
        super(entityType, world);
    }

    @Override
    protected Box calculateBoundingBox() {
        if (wyspiaexpress$moving) return super.calculateBoundingBox();
        return CorpseHitbox.getBounds((PlayerBodyEntity) (Object) this);
    }

    @Override
    public void tick() {
        super.tick();
        setBoundingBox(calculateBoundingBox());
    }

    @Override
    public void move(MovementType type, Vec3d movement) {
        // Keep the original footprint when resolving movement against blocks.
        wyspiaexpress$moving = true;
        setBoundingBox(super.calculateBoundingBox());
        try {
            super.move(type, movement);
        } finally {
            wyspiaexpress$moving = false;
            setBoundingBox(calculateBoundingBox());
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void tickCramming() {
    }
}
