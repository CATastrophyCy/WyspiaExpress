package org.cat.express.wyspiaexpress.mixin.generic;

import dev.doctor4t.ratatouille.client.lib.render.helpers.Easing;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Matrix4f;
import org.joml.Vector3f;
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

        // Match Wathe's corpse renderer, from the falling pose to the resting pose.
        float progress = Easing.BOUNCE_OUT.ease(Math.min(age, 20) / 20f, 0, 1, 1);
        float modelScale = 0.9375f;
        var transform = new Matrix4f().scaling(getScale())
                .rotateY((90 - bodyYaw) * MathHelper.RADIANS_PER_DEGREE)
                .translate(1, progress * 0.15f, 0)
                .rotateZ(progress * MathHelper.HALF_PI)
                .rotateY(MathHelper.HALF_PI)
                .scale(-modelScale, -modelScale, modelScale)
                .translate(0, -1.501f, 0);

        var min = new Vector3f();
        var max = new Vector3f();
        transform.transformAab(-8.25f / 16, -8.5f / 16, -4.5f / 16,
                8.25f / 16, 24.25f / 16, 4.5f / 16, min, max);
        return new Box(min.x, min.y, min.z, max.x, max.y, max.z).offset(getPos());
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
