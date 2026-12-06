package org.cat.express.wyspiaexpress.util;

import dev.doctor4t.ratatouille.client.lib.render.helpers.Easing;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import dev.doctor4t.wathe.game.GameConstants;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.cat.express.wyspiaexpress.components.PlayerBodyEntityComponent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;
import java.util.Optional;

public final class CorpseHitbox {
    private static final List<Box> BODY = List.of(
            pixels(-4.5, -8.5, -4.5, 4.5, 0.5, 4.5),
            pixels(-9.25, -0.25, -2.35, 9.25, 12.25, 2.35),
            pixels(-4.25, 11.75, -2.25, 4.25, 24.25, 2.25));
    private static final List<Box> SKELETON = List.of(
            pixels(-4.5, -8.5, -4.5, 4.5, 0.5, 4.5),
            pixels(-7.25, 0, -2, 7.25, 12, 2),
            pixels(-3, 12, -1, 3, 24, 1));

    private CorpseHitbox() {}

    private static Box pixels(double x1, double y1, double z1, double x2, double y2, double z2) {
        return new Box(x1 / 16, y1 / 16, z1 / 16, x2 / 16, y2 / 16, z2 / 16);
    }

    public static List<Shape> getShapes(PlayerBodyEntity body, float tickDelta) {
        float progress = Easing.BOUNCE_OUT.ease(Math.min(body.age + tickDelta, 20) / 20f, 0, 1, 1);
        float yaw = MathHelper.lerpAngleDegrees(tickDelta, body.prevBodyYaw, body.bodyYaw);
        float scale = body.getScale();
        var transform = new Matrix4f().scaling(scale)
                .rotateY((90 - yaw) * MathHelper.RADIANS_PER_DEGREE)
                .translate(1, progress * 0.15f, 0)
                .rotateZ(progress * MathHelper.HALF_PI)
                .rotateY(MathHelper.HALF_PI)
                .scale(-0.9375f, -0.9375f, 0.9375f)
                .translate(0, -1.501f, 0);

        if (body.age <= GameConstants.TIME_TO_DECOMPOSITION || PlayerBodyEntityComponent.KEY.get(body).isFrozen()) {
            return List.of(new Shape(transform, BODY));
        }
        float decay = Math.min((float) (body.age - GameConstants.TIME_TO_DECOMPOSITION) / GameConstants.DECOMPOSING_TIME, 1);
        var skeleton = new Shape(new Matrix4f(transform).scale(0.95f), SKELETON);
        if (decay == 1) return List.of(skeleton);
        return List.of(new Shape(transform.translateLocal(0, -decay * decay * decay, 0), BODY), skeleton);
    }

    public static Box getBounds(PlayerBodyEntity body) {
        Box bounds = null;
        var min = new Vector3f();
        var max = new Vector3f();
        for (Shape shape : getShapes(body, 1)) {
            for (Box box : shape.boxes) {
                shape.transform.transformAab((float) box.minX, (float) box.minY, (float) box.minZ,
                        (float) box.maxX, (float) box.maxY, (float) box.maxZ, min, max);
                var part = new Box(min.x, min.y, min.z, max.x, max.y, max.z);
                bounds = bounds == null ? part : bounds.union(part);
            }
        }
        return bounds.offset(body.getPos());
    }

    public static Optional<Vec3d> raycast(PlayerBodyEntity body, Vec3d start, Vec3d end) {
        Vec3d result = null;
        double closest = Double.POSITIVE_INFINITY;
        for (Shape shape : getShapes(body, 1)) {
            var inverse = new Matrix4f(shape.transform).invert();
            Vec3d localStart = transform(inverse, start.subtract(body.getPos()));
            Vec3d localEnd = transform(inverse, end.subtract(body.getPos()));
            for (Box box : shape.boxes) {
                if (box.contains(localStart)) return Optional.of(start);
                var hit = box.raycast(localStart, localEnd);
                if (hit.isEmpty()) continue;
                var point = transform(shape.transform, hit.get()).add(body.getPos());
                double distance = point.squaredDistanceTo(start);
                if (distance < closest) {
                    closest = distance;
                    result = point;
                }
            }
        }
        return Optional.ofNullable(result);
    }

    private static Vec3d transform(Matrix4f matrix, Vec3d point) {
        var vector = matrix.transformPosition(new Vector3f((float) point.x, (float) point.y, (float) point.z));
        return new Vec3d(vector.x, vector.y, vector.z);
    }

    public record Shape(Matrix4f transform, List<Box> boxes) {}
}
