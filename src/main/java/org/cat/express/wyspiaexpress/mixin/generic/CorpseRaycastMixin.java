package org.cat.express.wyspiaexpress.mixin.generic;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.cat.express.wyspiaexpress.util.CorpseHitbox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@Mixin(ProjectileUtil.class)
public class CorpseRaycastMixin {
    @WrapOperation(method = {
            "raycast",
            "getEntityCollision(Lnet/minecraft/world/World;Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/math/Box;Ljava/util/function/Predicate;F)Lnet/minecraft/util/hit/EntityHitResult;"
    }, at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/Box;raycast(Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/math/Vec3d;)Ljava/util/Optional;"), require = 2)
    private static Optional<Vec3d> wyspiaexpress$traceCorpse(Box box, Vec3d start, Vec3d end,
                                                           Operation<Optional<Vec3d>> original, @Local(ordinal = 2) Entity target) {
        return target instanceof PlayerBodyEntity body ? CorpseHitbox.raycast(body, start, end) : original.call(box, start, end);
    }

    @WrapOperation(method = "raycast",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/Box;contains(Lnet/minecraft/util/math/Vec3d;)Z"))
    private static boolean wyspiaexpress$insideCorpse(Box box, Vec3d point, Operation<Boolean> original,
                                                      @Local(ordinal = 2) Entity target) {
        return original.call(box, point)
                && (!(target instanceof PlayerBodyEntity body) || CorpseHitbox.raycast(body, point, point).isPresent());
    }
}
